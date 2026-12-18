package com.civicpulse.welfare.service;

import com.civicpulse.entity.Citizen;
import com.civicpulse.repository.CitizenRepository;
import com.civicpulse.welfare.WelfareTypes.SchemeStatus;
import com.civicpulse.welfare.dto.WelfareDtos.EligibilityResponse;
import com.civicpulse.welfare.entity.WelfareScheme;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class EligibilityService {
    private final CitizenRepository citizens;

    public EligibilityService(CitizenRepository citizens) { this.citizens = citizens; }

    public EligibilityResponse check(WelfareScheme scheme, String citizenId, BigDecimal declaredIncome) {
        List<String> failures = new ArrayList<>();
        LocalDate today = LocalDate.now();
        if (scheme.getStatus() != SchemeStatus.ACTIVE) failures.add("Scheme is not active.");
        if (today.isBefore(scheme.getStartDate()) || today.isAfter(scheme.getEndDate())) {
            failures.add("Scheme is outside its active date range.");
        }

        Optional<Citizen> citizenResult = citizens.findById(citizenId);
        if (citizenResult.isEmpty()) {
            failures.add("Citizen does not exist.");
            return new EligibilityResponse(false, List.copyOf(failures), null, scheme.getId(), citizenId);
        }

        Citizen citizen = citizenResult.get();
        Integer age = null;
        if (citizen.getDateOfBirth() == null) {
            failures.add("Citizen date of birth is missing.");
        } else {
            age = Period.between(citizen.getDateOfBirth(), today).getYears();
            if (age < scheme.getMinAge()) failures.add("Citizen is below the minimum age.");
            if (age > scheme.getMaxAge()) failures.add("Citizen is above the maximum age.");
        }

        if (declaredIncome == null || declaredIncome.compareTo(scheme.getMaxAnnualIncome()) > 0) {
            failures.add("Declared annual income exceeds the scheme limit.");
        }
        if (citizen.getWardNumber() == null || !scheme.getAllowedWards().contains(citizen.getWardNumber())) {
            failures.add("Citizen ward is not allowed for this scheme.");
        }
        return new EligibilityResponse(failures.isEmpty(), List.copyOf(failures), age, scheme.getId(), citizenId);
    }
}

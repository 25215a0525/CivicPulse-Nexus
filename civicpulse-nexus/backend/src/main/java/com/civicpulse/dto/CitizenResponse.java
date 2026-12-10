package com.civicpulse.dto;

import com.civicpulse.entity.Citizen;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CitizenResponse(String id, String fullName, LocalDate dateOfBirth, String gender, String phoneNumber,
                              String email, String address, Integer wardNumber, boolean sample, LocalDateTime createdAt) {
    public static CitizenResponse from(Citizen citizen) {
        return new CitizenResponse(citizen.getId(), citizen.getFullName(), citizen.getDateOfBirth(), citizen.getGender(),
            citizen.getPhoneNumber(), citizen.getEmail(), citizen.getAddress(), citizen.getWardNumber(), citizen.isSample(), citizen.getCreatedAt());
    }
}

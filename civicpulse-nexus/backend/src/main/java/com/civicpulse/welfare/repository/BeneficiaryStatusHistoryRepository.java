package com.civicpulse.welfare.repository;

import com.civicpulse.welfare.entity.BeneficiaryStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BeneficiaryStatusHistoryRepository extends JpaRepository<BeneficiaryStatusHistory, Long> {
    List<BeneficiaryStatusHistory> findByBeneficiary_IdOrderByCreatedAtAsc(Long beneficiaryId);
}

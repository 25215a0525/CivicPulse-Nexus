package com.civicpulse.welfare.repository;

import com.civicpulse.welfare.WelfareTypes.DisbursementStatus;
import com.civicpulse.welfare.entity.Disbursement;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DisbursementRepository extends JpaRepository<Disbursement, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Disbursement d where d.id = :id")
    Optional<Disbursement> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        select coalesce(sum(d.amount), 0) from Disbursement d
        where d.scheme.id = :schemeId and d.status in :statuses
        """)
    BigDecimal sumAmountsBySchemeAndStatuses(@Param("schemeId") Long schemeId,
                                             @Param("statuses") List<DisbursementStatus> statuses);

    boolean existsByBeneficiary_IdAndPaymentPeriodAndStatusIn(
        Long beneficiaryId, String paymentPeriod, List<DisbursementStatus> statuses);

    List<Disbursement> findAllByOrderByCreatedAtDesc();
    List<Disbursement> findByStatusOrderByCreatedAtAsc(DisbursementStatus status);
}

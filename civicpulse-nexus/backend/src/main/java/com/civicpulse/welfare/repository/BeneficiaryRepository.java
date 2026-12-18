package com.civicpulse.welfare.repository;

import com.civicpulse.welfare.WelfareTypes.BeneficiaryStatus;
import com.civicpulse.welfare.entity.Beneficiary;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    boolean existsByScheme_IdAndCitizen_Id(Long schemeId, String citizenId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Beneficiary b where b.id = :id")
    Optional<Beneficiary> findByIdForUpdate(@Param("id") Long id);
    long countByScheme_Id(Long schemeId);
    long countByScheme_IdAndStatus(Long schemeId, BeneficiaryStatus status);
    Optional<Beneficiary> findByIdAndScheme_Id(Long id, Long schemeId);
    Page<Beneficiary> findByScheme_IdAndStatus(Long schemeId, BeneficiaryStatus status, Pageable pageable);
    Page<Beneficiary> findByScheme_Id(Long schemeId, Pageable pageable);
    Page<Beneficiary> findByStatus(BeneficiaryStatus status, Pageable pageable);

    @Query("""
        select b from Beneficiary b
        where (:schemeId is null or b.scheme.id = :schemeId)
          and (:status is null or b.status = :status)
          and (lower(b.citizenName) like lower(concat('%', :query, '%'))
               or lower(b.citizen.id) like lower(concat('%', :query, '%')))
        """)
    Page<Beneficiary> search(@Param("schemeId") Long schemeId,
                             @Param("status") BeneficiaryStatus status,
                             @Param("query") String query, Pageable pageable);
}

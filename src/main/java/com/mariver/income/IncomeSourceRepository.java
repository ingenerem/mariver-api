package com.mariver.income;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IncomeSourceRepository extends JpaRepository<IncomeSource, Long> {

    List<IncomeSource> findByUserIdAndActiveTrue(UUID userId);

    Optional<IncomeSource> findByIdAndUserId(Long id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT s
    FROM IncomeSource s
    WHERE s.id = :id
      AND s.userId = :userId
    """)
    Optional<IncomeSource> findByIdForUpdate(
            @Param("id") Long id,
            @Param("userId") UUID userId
    );


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT s
    FROM IncomeSource s
    WHERE s.userId = :userId
      AND s.active = true
    ORDER BY s.id
    """)
    List<IncomeSource> findActiveSourcesForUpdate(
            @Param("userId") UUID userId
    );


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT ir
    FROM IncomeRecord ir
    WHERE ir.id = :recordId
      AND ir.incomeSource.userId = :userId
    """)
    Optional<IncomeRecord> findByIdAndUserIdForUpdate(
            @Param("recordId") Long recordId,
            @Param("email") UUID userId
    );
}

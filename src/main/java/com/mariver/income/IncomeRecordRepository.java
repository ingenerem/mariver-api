package com.mariver.income;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IncomeRecordRepository extends JpaRepository<IncomeRecord, Long> {

    List<IncomeRecord> findByIncomeSourceIdOrderByExpectedDateAsc(
            Long incomeSourceId);

    Optional<IncomeRecord> findTopByIncomeSourceIdOrderByExpectedDateDesc(
            Long incomeSourceId);

    boolean existsByIncomeSourceIdAndExpectedDate(
            Long incomeSourceId,
            LocalDate expectedDate);

    @Query("""
        SELECT ir
        FROM IncomeRecord ir
        WHERE ir.incomeSource.userId = :userId
          AND ir.received = false
        ORDER BY ir.expectedDate ASC
        """)
    List<IncomeRecord> findUnreceivedByUserId(
            @Param("userId") UUID userId);

    @Query("""
        SELECT ir
        FROM IncomeRecord ir
        WHERE ir.id = :recordId
          AND ir.incomeSource.userId = :userId
        """)
    Optional<IncomeRecord> findByIdAndUserId(
            @Param("recordId") Long recordId,
            @Param("userId") UUID userId);

    @Query("""
    SELECT MIN(ir.expectedDate)
    FROM IncomeRecord ir
    WHERE ir.incomeSource.userId = :userId
      AND ir.received = false
      AND ir.expectedDate >= :today
""")
    Optional<LocalDate> findNextExpectedIncomeDate(
            @Param("userId") UUID userId,
            @Param("today") LocalDate today);
}

package com.mariver.income.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record IncomeRecordResponse(
        Long id,
        Long incomeSourceId,
        String category,
        String description,
        LocalDate expectedDate,
        BigDecimal expectedAmount,
        Boolean received,
        BigDecimal receivedAmount,
        LocalDate receivedDate
) {}


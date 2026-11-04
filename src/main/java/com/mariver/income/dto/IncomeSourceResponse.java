package com.mariver.income.dto;

import com.mariver.income.IntervalUnit;

import java.math.BigDecimal;
import java.time.LocalDate;

public record IncomeSourceResponse(
        Long id,
        String category,
        String description,
        BigDecimal amount,
        LocalDate startDate,
        Integer intervalValue,
        IntervalUnit intervalUnit,
        Boolean active
) {}

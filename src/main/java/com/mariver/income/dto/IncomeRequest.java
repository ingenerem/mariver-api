package com.mariver.income.dto;

import com.mariver.income.IncomeType;
import com.mariver.income.IntervalUnit;

import java.math.BigDecimal;
import java.time.LocalDate;

public record IncomeRequest(IncomeType incomeType,
                            String name,
                            String category,
                            String description,
                            BigDecimal amount,
                            LocalDate date,
                            Integer intervalValue,
                            IntervalUnit intervalUnit,
                            Long fundId) {
}

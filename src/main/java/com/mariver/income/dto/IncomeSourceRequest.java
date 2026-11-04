package com.mariver.income.dto;

import com.mariver.income.IntervalUnit;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record IncomeSourceRequest(
        @NotBlank String category,
        String description,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotNull
        @FutureOrPresent
        LocalDate startDate,
        @NotNull @Positive Integer intervalValue,
        @NotNull IntervalUnit intervalUnit
) {}
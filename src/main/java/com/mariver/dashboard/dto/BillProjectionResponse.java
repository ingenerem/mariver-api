package com.mariver.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BillProjectionResponse(LocalDate nextIncomeDate,
                                     BigDecimal billsDueBeforeNextIncome,
                                     BigDecimal coveredByFunds,
                                     BigDecimal neededFromMainBalance,
                                     BigDecimal projectedMainBalance,
                                     BigDecimal coveredBillsAmount,
                                     BigDecimal monthlyBillsTotal,
                                     BigDecimal coveragePercentage) {
}

package com.mariver.dashboard.dto;

import java.math.BigDecimal;

public record DashboardResponse(BigDecimal currentBalance, BigDecimal protectedBills,
    BigDecimal accountBalance, BigDecimal spendableAmount, BillProjectionResponse billProjection) {
}
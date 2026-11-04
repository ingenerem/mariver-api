package com.mariver.dashboard;

import com.mariver.account.Account;
import com.mariver.account.AccountRepository;
import com.mariver.bill.BillRecord;
import com.mariver.bill.BillRecordService;
import com.mariver.dashboard.dto.BillProjectionResponse;
import com.mariver.dashboard.dto.DashboardResponse;
import com.mariver.funds.Fund;
import com.mariver.funds.FundService;
import com.mariver.income.IncomeRecordService;
import com.mariver.user.User;
import com.mariver.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

        private final UserRepository userRepository;
        private final AccountRepository accountRepository;
        private final BillRecordService billRecordService;
        private final FundService fundService;
        private final IncomeRecordService incomeRecordService;

        public DashboardResponse getDashboardSummary(String email) {

                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                billRecordService.synchronizeBillRecords(email);
                incomeRecordService.synchronizeIncomeRecords(email);
                billRecordService.processAutoPayBills(email);

                Account account = accountRepository.findByUser(user)
                        .orElseThrow(() -> new RuntimeException("Account not found"));

                BigDecimal currentBalance = account.getCurrentBalance();

                BigDecimal protectedBills = billRecordService.getTotalUnpaidBillsForCurrentMonth(email);

                BigDecimal totalFunds = fundService.getTotalFundBalance(account.getId());

                BigDecimal accountBalance = currentBalance.subtract(totalFunds);

                BigDecimal spendableAmount = currentBalance
                                .subtract(protectedBills)
                                .subtract(totalFunds);

                BillProjectionResponse billProjection = buildBillProjection(email, accountBalance);

                return new DashboardResponse(currentBalance, protectedBills, accountBalance, spendableAmount, billProjection);
        }

        private BillProjectionResponse buildBillProjection(
                String email,
                BigDecimal accountBalance) {

                LocalDate today = LocalDate.now();

                LocalDate nextIncomeDate =
                        incomeRecordService.getNextExpectedIncomeDate(email);

                LocalDate cutoffDate = nextIncomeDate != null
                        ? nextIncomeDate
                        : today.with(TemporalAdjusters.lastDayOfMonth());

                // Bills requiring payment before the next income,
                // or through the current month if no income is expected.
                List<BillRecord> billsDueBeforeNextIncome =
                        billRecordService.getUnpaidBillsThroughDate(email, cutoffDate);

                BigDecimal neededFromMainBalance =
                        calculateMainBalanceNeeded(billsDueBeforeNextIncome);

                BigDecimal billsDueTotal = billsDueBeforeNextIncome.stream()
                        .map(BillRecord::getEstimatedAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal coveredByFunds =
                        billsDueTotal.subtract(neededFromMainBalance);

                BigDecimal projectedMainBalance =
                        accountBalance.subtract(neededFromMainBalance);


                // Monthly bills coverage: paid bills + unpaid bills
                // covered by their assigned funds.

                BigDecimal paidBillsTotal =
                        billRecordService.getTotalPaidBillsForCurrentMonth(email);

                List<BillRecord> monthlyUnpaidBills =
                        billRecordService.getUnpaidBillsForCurrentMonth(email);

                BigDecimal monthlyUnpaidTotal = monthlyUnpaidBills.stream()
                        .map(BillRecord::getEstimatedAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal monthlyBillsTotal =
                        paidBillsTotal.add(monthlyUnpaidTotal);

                BigDecimal monthlyNeededFromMainBalance =
                        calculateMainBalanceNeeded(monthlyUnpaidBills);

                BigDecimal monthlyCoveredByFunds =
                        monthlyUnpaidTotal.subtract(monthlyNeededFromMainBalance);

                BigDecimal coveredBillsAmount =
                        paidBillsTotal.add(monthlyCoveredByFunds);

                BigDecimal coveragePercentage = monthlyBillsTotal.signum() == 0
                        ? BigDecimal.ZERO
                        : coveredBillsAmount
                        .multiply(BigDecimal.valueOf(100))
                        .divide(monthlyBillsTotal, 2, RoundingMode.HALF_UP)
                        .min(BigDecimal.valueOf(100));

                return new BillProjectionResponse(
                        nextIncomeDate,
                        billsDueTotal,
                        coveredByFunds,
                        neededFromMainBalance,
                        projectedMainBalance,
                        coveredBillsAmount,
                        monthlyBillsTotal,
                        coveragePercentage
                );
        }


//        private BillProjectionResponse buildBillProjection(String email, BigDecimal accountBalance) {
//
//                LocalDate today = LocalDate.now();
//
//                LocalDate nextIncomeDate = incomeRecordService.getNextExpectedIncomeDate(email);
//
//                LocalDate cutoffDate = nextIncomeDate != null
//                        ? nextIncomeDate
//                        : today.with(TemporalAdjusters.lastDayOfMonth());
//
//                List<BillRecord> billsDueBeforeNextIncome = billRecordService.getUnpaidBillsThroughDate(email, cutoffDate);
//
//                BigDecimal neededFromMainBalance = calculateMainBalanceNeeded(billsDueBeforeNextIncome);
//
//                BigDecimal billsDueTotal = billsDueBeforeNextIncome.stream()
//                        .map(BillRecord::getEstimatedAmount)
//                        .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//                BigDecimal coveredByFunds = billsDueTotal.subtract(neededFromMainBalance);
//
//                BigDecimal projectedMainBalance = accountBalance.subtract(neededFromMainBalance);
//
//                BigDecimal coveredByMainBalance = neededFromMainBalance.min(accountBalance.max(BigDecimal.ZERO));
//
//                BigDecimal coveredBillsAmount = coveredByFunds.add(coveredByMainBalance);
//
//                BigDecimal coveragePercentage = billsDueTotal.signum() == 0
//                        ? BigDecimal.valueOf(100)
//                        : coveredBillsAmount
//                        .multiply(BigDecimal.valueOf(100))
//                        .divide(billsDueTotal, 2, RoundingMode.HALF_UP);
//
//                return new BillProjectionResponse(
//                        nextIncomeDate,
//                        billsDueTotal,
//                        coveredByFunds,
//                        neededFromMainBalance,
//                        projectedMainBalance,
//                        coveredBillsAmount,
//                        coveragePercentage
//                );
//
//        }


        private BigDecimal calculateMainBalanceNeeded(List<BillRecord> bills) {

                Map<Long, BigDecimal> remainingFundBalances = new HashMap<>();

                BigDecimal totalNeededFromMainBalance = BigDecimal.ZERO;

                for (BillRecord bill : bills) {

                        BigDecimal billAmount = bill.getEstimatedAmount();
                        BigDecimal covered = BigDecimal.ZERO;

                        Fund fund = bill.getBillSchedule().getFund();

                        if (fund != null) {

                                BigDecimal available = remainingFundBalances.computeIfAbsent(
                                        fund.getId(), id -> fund.getBalance().max(BigDecimal.ZERO));

                                covered = billAmount.min(available);

                                remainingFundBalances.put(fund.getId(), available.subtract(covered));
                        }

                        BigDecimal uncovered = billAmount.subtract(covered);

                        totalNeededFromMainBalance = totalNeededFromMainBalance.add(uncovered);
                }

                return totalNeededFromMainBalance;
        }
}
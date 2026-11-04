package com.mariver.income;

import com.mariver.account.AccountRepository;
import com.mariver.income.dto.IncomeRecordResponse;
import com.mariver.income.dto.IncomeRecordRequest;
import com.mariver.transaction.Transaction;
import com.mariver.transaction.TransactionService;
import com.mariver.transaction.TransactionSource;
import com.mariver.transaction.TransactionType;
import com.mariver.transaction.dto.TransactionRequest;
import com.mariver.user.User;
import com.mariver.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class IncomeRecordService {


    private final IncomeSourceRepository incomeSourceRepository;
    private final IncomeRecordRepository incomeRecordRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final TransactionService transactionService;



    @Transactional
    public void synchronizeIncomeRecords(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        UUID userId = user.getId();
        LocalDate today = LocalDate.now();

        // Lock all active income sources before processing any records.
        List<IncomeSource> sources =
                incomeSourceRepository.findActiveSourcesForUpdate(userId);

        for (IncomeSource source : sources) {

            IncomeRecord latestRecord = incomeRecordRepository
                    .findTopByIncomeSourceIdOrderByExpectedDateDesc(source.getId())
                    .orElse(null);

            if (latestRecord != null && latestRecord.getExpectedDate().isAfter(today)) {
                continue;
            }

            LocalDate nextDate = latestRecord == null
                    ? source.getStartDate()
                    : calculateNextDate(
                    latestRecord.getExpectedDate(),
                    source.getStartDate(),
                    source.getIntervalValue(),
                    source.getIntervalUnit());

            while (true) {

                IncomeRecord record = IncomeRecord.builder()
                        .incomeSource(source)
                        .expectedDate(nextDate)
                        .expectedAmount(source.getAmount())
                        .received(false)
                        .build();

                incomeRecordRepository.save(record);

                // Stop after generating the closest upcoming payday.
                if (nextDate.isAfter(today)) {
                    break;
                }

                nextDate = calculateNextDate(
                        nextDate,
                        source.getStartDate(),
                        source.getIntervalValue(),
                        source.getIntervalUnit()
                );
            }
        }
    }


    private LocalDate calculateNextDate(LocalDate latestDate, LocalDate startDate, int intervalValue, IntervalUnit intervalUnit)
    {
        return switch (intervalUnit) {
            case DAY -> latestDate.plusDays(intervalValue);
            case WEEK -> latestDate.plusWeeks(intervalValue);

            case MONTH -> {
                YearMonth targetMonth = YearMonth.from(latestDate)
                        .plusMonths(intervalValue);

                int day = Math.min(startDate.getDayOfMonth(), targetMonth.lengthOfMonth());

                yield targetMonth.atDay(day);
            }

            case YEAR -> {
                int targetYear = latestDate.getYear() + intervalValue;

                yield startDate
                        .withYear(targetYear);
            }
        };
    }

    @Transactional
    public IncomeRecordResponse receiveIncome(String email, Long recordId, IncomeRecordRequest request)
    {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        UUID userId = user.getId();

        IncomeRecord record = incomeRecordRepository
                .findByIdAndUserId(recordId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Income record not found"));

        if (Boolean.TRUE.equals(record.getReceived())) {
            throw new IllegalStateException("This income has already been recorded");
        }

        // Create the transaction

        TransactionRequest transactionRequest = new TransactionRequest(
                record.getIncomeSource().getCategory(),     // name
                request.amount(),
                TransactionType.INFLOW,
                record.getIncomeSource().getDescription(),
                TransactionSource.INCOME,
                record.getIncomeSource().getCategory(),
                request.date(),                     // transactionDate
                request.fundId()
        );

        Transaction savedTransaction = transactionService.createTransaction(email, transactionRequest, false);

        record.setReceived(true);
        record.setReceivedAmount(request.amount());
        record.setReceivedDate(request.date());
        record.setTransactionId(savedTransaction.getId());

        incomeRecordRepository.save(record);

        return new IncomeRecordResponse(
                record.getId(),
                record.getIncomeSource().getId(),
                record.getIncomeSource().getCategory(),
                record.getIncomeSource().getDescription(),
                record.getExpectedDate(),
                record.getExpectedAmount(),
                record.getReceived(),
                record.getReceivedAmount(),
                record.getReceivedDate());

    }


    @Transactional
    public void receiveIncome(String email, IncomeRecordRequest request) {
        TransactionRequest transactionRequest = new TransactionRequest(
                request.name(),
                request.amount(),
                TransactionType.INFLOW,
                request.description(),
                TransactionSource.INCOME,
                request.category(),
                request.date(),
                request.fundId()
        );

        transactionService.createTransaction(email, transactionRequest, false);
    }

    @Transactional
    public List<IncomeRecordResponse> getExpectedIncome(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(()-> new RuntimeException("User not found"));

        return incomeRecordRepository.findUnreceivedByUserId(user.getId())
                .stream()
                .map(record -> new IncomeRecordResponse(
                        record.getId(),
                        record.getIncomeSource().getId(),
                        record.getIncomeSource().getCategory(),
                        record.getIncomeSource().getDescription(),
                        record.getExpectedDate(),
                        record.getExpectedAmount(),
                        record.getReceived(),
                        record.getReceivedAmount(),
                        record.getReceivedDate()
                ))
                .toList();
    }

    public LocalDate getNextExpectedIncomeDate(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(()-> new RuntimeException("User not found"));
        return incomeRecordRepository
                .findNextExpectedIncomeDate(user.getId(), LocalDate.now())
                .orElse(null);
    }



}

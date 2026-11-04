package com.mariver.income;

import com.mariver.income.dto.IncomeRequest;
import com.mariver.income.dto.IncomeSourceRequest;
import com.mariver.income.dto.IncomeSourceResponse;
import com.mariver.income.dto.IncomeRecordRequest;
import com.mariver.user.User;
import com.mariver.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IncomeSourceService {

    private final IncomeSourceRepository incomeSourceRepository;
    private final IncomeRecordService incomeRecordService;
    private final IncomeRecordRepository incomeRecordRepository;
    private final UserRepository userRepository;

        @Transactional
        public void createIncomes(String email, List<IncomeRequest> requests) {
            for (IncomeRequest request : requests) {

                switch (request.incomeType()) {
                    case ONE_TIME -> createOneTimeIncome(email, request);
                    case RECURRING -> createRecurringIncome(email, request);
                }
            }
        }


    private void createOneTimeIncome(String email, IncomeRequest request) {
        IncomeRecordRequest recordRequest = new IncomeRecordRequest(
                request.name(),
                request.category(),
                request.description(),
                request.amount(),
                request.date(),
                request.fundId());

        incomeRecordService.receiveIncome(email, recordRequest);
    }


    private void createRecurringIncome(
            String email,
            IncomeRequest request
    ) {
        IncomeSourceRequest sourceRequest = new IncomeSourceRequest(
                request.category(),
                request.description(),
                request.amount(),
                request.date(),
                request.intervalValue(),
                request.intervalUnit()
        );

        createIncomeSource(sourceRequest,email);
    }


    @Transactional
    public IncomeSourceResponse createIncomeSource(IncomeSourceRequest request, String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        IncomeSource incomeSource = IncomeSource.builder()
                .userId(user.getId())
                .category(request.category())
                .description(request.description())
                .amount(request.amount())
                .startDate(request.startDate())
                .intervalValue(request.intervalValue())
                .intervalUnit(request.intervalUnit())
                .active(true)
                .build();

        incomeSource = incomeSourceRepository.save(incomeSource);

        IncomeRecord incomeRecord = IncomeRecord.builder()
                .incomeSource(incomeSource)
                .expectedDate(incomeSource.getStartDate())
                .expectedAmount(incomeSource.getAmount())
                .received(false)
                .build();

        incomeRecordRepository.save(incomeRecord);

        return new IncomeSourceResponse(
                incomeSource.getId(),
                incomeSource.getCategory(),
                incomeSource.getDescription(),
                incomeSource.getAmount(),
                incomeSource.getStartDate(),
                incomeSource.getIntervalValue(),
                incomeSource.getIntervalUnit(),
                incomeSource.getActive()
        );
    }

    public List<IncomeSourceResponse> getIncomeSources(String email) {

        User user = userRepository.findByEmail(email).orElseThrow(()-> new RuntimeException("User not found"));


        return incomeSourceRepository.findByUserIdAndActiveTrue(user.getId())
                .stream()
                .map(source -> new IncomeSourceResponse(
                        source.getId(),
                        source.getCategory(),
                        source.getDescription(),
                        source.getAmount(),
                        source.getStartDate(),
                        source.getIntervalValue(),
                        source.getIntervalUnit(),
                        source.getActive()
                ))
                .toList();
    }


}

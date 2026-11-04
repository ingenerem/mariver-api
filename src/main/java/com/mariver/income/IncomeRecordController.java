package com.mariver.income;

import com.mariver.income.dto.IncomeRecordResponse;
import com.mariver.income.dto.IncomeRecordRequest;
import com.mariver.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/income-records")
@RequiredArgsConstructor
public class IncomeRecordController {

    private final IncomeRecordService incomeRecordService;

    @PatchMapping("/{recordId}/receive")
    public ResponseEntity<IncomeRecordResponse> receiveIncome(Authentication authentication,
                                                              @PathVariable Long recordId,
                                                              @Valid @RequestBody IncomeRecordRequest request) {
        User user = (User) authentication.getPrincipal();
        IncomeRecordResponse response = incomeRecordService.receiveIncome(
                user.getEmail(),
                recordId,
                request
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/expected")
    public ResponseEntity<List<IncomeRecordResponse>> getExpectedIncome(
            Authentication authentication
    ) {
        User user = (User) authentication.getPrincipal();
        return ResponseEntity.ok(
                incomeRecordService.getExpectedIncome(user.getEmail())
        );
    }
}

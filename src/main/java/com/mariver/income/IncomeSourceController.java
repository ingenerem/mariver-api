package com.mariver.income;

import com.mariver.income.dto.IncomeRequest;
import com.mariver.income.dto.IncomeSourceRequest;
import com.mariver.income.dto.IncomeSourceResponse;
import com.mariver.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/income-sources")
@RequiredArgsConstructor
public class IncomeSourceController {

    private final IncomeSourceService incomeSourceService;

    @PostMapping
    public ResponseEntity<Void> createIncomeSource(Authentication authentication,
                                                                   @Valid @RequestBody List <IncomeRequest> requests
    ) {
        User user = (User) authentication.getPrincipal();
        incomeSourceService.createIncomes(user.getEmail(), requests);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping
    public ResponseEntity<List<IncomeSourceResponse>> getIncomeSources(Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        return ResponseEntity.ok(
                incomeSourceService.getIncomeSources(user.getEmail())
        );
    }
}

package com.weddingevent.admin.finance;

import com.weddingevent.admin.finance.FinanceService.CreateTransactionRequest;
import com.weddingevent.admin.finance.FinanceService.SummaryDto;
import com.weddingevent.admin.finance.FinanceService.TransactionDto;
import com.weddingevent.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The ledger: seeing it and recording in it are separate permissions (CR-22). */
@RestController
@RequestMapping("/api/v1/admin/financials")
public class FinanceController {

    private final FinanceService service;

    public FinanceController(FinanceService service) {
        this.service = service;
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasAuthority('FINANCE_VIEW')")
    public ApiResponse<List<TransactionDto>> transactions() {
        return ApiResponse.ok(service.list());
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('FINANCE_VIEW')")
    public ApiResponse<SummaryDto> summary() {
        return ApiResponse.ok(service.currentMonthSummary());
    }

    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FINANCE_CREATE')")
    public ApiResponse<TransactionDto> create(@Valid @RequestBody CreateTransactionRequest req) {
        return ApiResponse.ok(service.create(req), "Đã ghi nhận giao dịch");
    }
}

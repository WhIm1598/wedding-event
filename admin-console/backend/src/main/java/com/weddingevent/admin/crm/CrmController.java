package com.weddingevent.admin.crm;

import com.weddingevent.admin.crm.CustomerService.ActivityDto;
import com.weddingevent.admin.crm.CustomerService.ActivityRequest;
import com.weddingevent.admin.crm.CustomerService.AssignRequest;
import com.weddingevent.admin.crm.CustomerService.CustomerDto;
import com.weddingevent.admin.crm.CustomerService.CustomerRequest;
import com.weddingevent.admin.crm.CustomerService.LeadDto;
import com.weddingevent.admin.security.CurrentUser;
import com.weddingevent.common.api.ApiResponse;
import com.weddingevent.common.domain.enums.LeadStage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** CRM pipeline Kanban (FN-ADM-CRM-01) and the customer's profile (FN-ADM-CRM-02). Every account sees the whole pipeline. */
@RestController
@RequestMapping("/api/v1/admin/crm")
public class CrmController {

    public record UpdateStageRequest(@NotNull LeadStage stage) {}

    private final CustomerService customers;

    public CrmController(CustomerService customers) {
        this.customers = customers;
    }

    @GetMapping("/pipeline")
    public ApiResponse<List<LeadDto>> pipeline(@RequestParam(defaultValue = "false") boolean includeLost) {
        return ApiResponse.ok(customers.pipeline(includeLost));
    }

    @GetMapping("/customers/{id}")
    public ApiResponse<CustomerDto> profile(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(customers.profile(id, CurrentUser.from(jwt)));
    }

    @PostMapping("/customers")
    @PreAuthorize("hasAuthority('CUSTOMER_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LeadDto> create(@Valid @RequestBody CustomerRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(customers.create(req, CurrentUser.from(jwt)), "Đã lưu khách hàng");
    }

    @PutMapping("/customers/{id}")
    @PreAuthorize("hasAuthority('CUSTOMER_MANAGE')")
    public ApiResponse<LeadDto> update(@PathVariable UUID id, @Valid @RequestBody CustomerRequest req) {
        return ApiResponse.ok(customers.update(id, req), "Đã lưu khách hàng");
    }

    @PatchMapping("/customers/{id}/stage")
    @PreAuthorize("hasAuthority('CUSTOMER_MANAGE')")
    public ApiResponse<LeadDto> updateStage(@PathVariable UUID id, @Valid @RequestBody UpdateStageRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(customers.moveTo(id, req.stage(), CurrentUser.from(jwt)));
    }

    @PatchMapping("/customers/{id}/assignee")
    @PreAuthorize("hasAuthority('CUSTOMER_ASSIGN')")
    public ApiResponse<LeadDto> assign(@PathVariable UUID id, @RequestBody AssignRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(customers.assign(id, req.assigneeId(), CurrentUser.from(jwt)), "Đã giao khách");
    }

    @PostMapping("/customers/{id}/activities")
    @PreAuthorize("hasAuthority('CUSTOMER_MANAGE')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ActivityDto> note(@PathVariable UUID id, @Valid @RequestBody ActivityRequest req) {
        return ApiResponse.ok(customers.note(id, req), "Đã ghi chú");
    }
}

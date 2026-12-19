package com.weddingevent.admin.asset;

import com.weddingevent.admin.asset.AssetService.AssetConflictDto;
import com.weddingevent.admin.asset.AssetService.AssetDto;
import com.weddingevent.admin.asset.AssetService.AssetStatusRequest;
import com.weddingevent.admin.asset.AssetService.AvailabilityDto;
import com.weddingevent.admin.asset.AssetService.CreateAssetRequest;
import com.weddingevent.admin.asset.ReservationService.CancelRequest;
import com.weddingevent.admin.asset.ReservationService.HandoverDto;
import com.weddingevent.admin.asset.ReservationService.ReservationDto;
import com.weddingevent.admin.asset.ReservationService.ReserveRequest;
import com.weddingevent.admin.asset.ReservationService.ReturnRequest;
import com.weddingevent.admin.security.CurrentUser;
import com.weddingevent.common.api.ApiResponse;
import com.weddingevent.common.domain.enums.AssetCategory;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/assets")
public class AssetController {

    private final AssetService service;
    private final ReservationService reservations;
    private final AssetImportService imports;

    public AssetController(AssetService service, ReservationService reservations, AssetImportService imports) {
        this.service = service;
        this.reservations = reservations;
        this.imports = imports;
    }

    @GetMapping
    public ApiResponse<List<AssetDto>> list(@RequestParam(required = false) AssetCategory category) {
        return ApiResponse.ok(service.list(category));
    }

    @GetMapping("/conflicts")
    public ApiResponse<List<AssetConflictDto>> conflicts() {
        return ApiResponse.ok(service.conflicts());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ASSET_CREATE')")
    public ApiResponse<AssetDto> create(@Valid @RequestBody CreateAssetRequest req) {
        return ApiResponse.ok(service.create(req), "Đã thêm sản phẩm");
    }

    /** FN-ADM-ASSET-05 (CR-19): preview ({@code apply = false}) or import a CSV / Excel file */
    @PostMapping("/import")
    @PreAuthorize("hasAuthority('ASSET_CREATE')")
    public ApiResponse<AssetImportService.ImportResultDto> importFile(@Valid @RequestBody AssetImportService.ImportRequest req) {
        return ApiResponse.ok(imports.importFile(req));
    }

    /** FN-ADM-ASSET-02: broken or repaired */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ASSET_CREATE')")
    public ApiResponse<AssetDto> setStatus(@PathVariable UUID id, @Valid @RequestBody AssetStatusRequest req) {
        return ApiResponse.ok(service.setStatus(id, req.status()));
    }

    /** FN-ADM-ASSET-03 */
    @GetMapping("/availability")
    public ApiResponse<List<AvailabilityDto>> availability(@RequestParam AssetCategory category, @RequestParam(required = false) String size,
            @RequestParam LocalDate startDate, @RequestParam LocalDate endDate) {
        return ApiResponse.ok(service.availability(category, size, startDate, endDate));
    }

    @GetMapping("/{id}/reservations")
    public ApiResponse<List<ReservationDto>> ofAsset(@PathVariable UUID id) {
        return ApiResponse.ok(reservations.ofAsset(id));
    }

    @GetMapping("/reservations")
    public ApiResponse<List<ReservationDto>> of(@RequestParam(required = false) UUID bookingId, @RequestParam(required = false) UUID contractId) {
        return ApiResponse.ok(reservations.of(bookingId, contractId));
    }

    /** FN-ADM-ASSET-04: what to approve, hand over and take back today */
    @GetMapping("/handover")
    public ApiResponse<HandoverDto> handover() {
        return ApiResponse.ok(reservations.handover());
    }

    /** POST /assets/booking — reserve an item for a rental period */
    @PostMapping("/booking")
    @PreAuthorize("hasAuthority('ASSET_RESERVE')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReservationDto> reserve(@Valid @RequestBody ReserveRequest req, @AuthenticationPrincipal Jwt jwt) {
        ReservationDto r = reservations.reserve(req, CurrentUser.from(jwt));
        return ApiResponse.ok(r, r.status() == com.weddingevent.common.domain.enums.ReservationStatus.PENDING ? "Đã giữ lịch, chờ duyệt" : "Khóa lịch thành công");
    }

    @PostMapping("/reservations/{id}/approve")
    @PreAuthorize("hasAuthority('ASSET_APPROVE')")
    public ApiResponse<ReservationDto> approve(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(reservations.approve(id, CurrentUser.from(jwt)));
    }

    @PostMapping("/reservations/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('ASSET_RESERVE', 'ASSET_APPROVE')")
    public ApiResponse<ReservationDto> cancel(@PathVariable UUID id, @Valid @RequestBody(required = false) CancelRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(reservations.cancel(id, req == null ? null : req.reason(), CurrentUser.from(jwt)));
    }

    @PostMapping("/reservations/{id}/pickup")
    @PreAuthorize("hasAuthority('ASSET_RESERVE')")
    public ApiResponse<ReservationDto> pickup(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(reservations.pickup(id, CurrentUser.from(jwt)));
    }

    @PostMapping("/reservations/{id}/return")
    @PreAuthorize("hasAuthority('ASSET_RESERVE')")
    public ApiResponse<ReservationDto> giveBack(@PathVariable UUID id, @Valid @RequestBody ReturnRequest req) {
        return ApiResponse.ok(reservations.giveBack(id, req));
    }
}

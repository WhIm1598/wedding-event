package com.weddingevent.admin.packages;

import com.weddingevent.admin.security.CurrentStudio;
import com.weddingevent.common.api.ApiResponse;
import com.weddingevent.common.domain.ServicePackage;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.BookingRepository;
import com.weddingevent.common.repository.ContractRepository;
import com.weddingevent.common.repository.ServicePackageRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Service packages (feature spec §5.4). Everyone can read (booking/lead forms); each change needs its permission (CR-22). */
@RestController
@RequestMapping("/api/v1/admin/packages")
public class PackageController {

    public record PackageDto(String id, String name, String type, BigDecimal price, List<String> features, boolean isActive) {
        static PackageDto of(ServicePackage p) {
            return new PackageDto(p.getId().toString(), p.getName(), p.getType(), p.getPrice(), List.copyOf(p.getFeatures()), p.isActive());
        }
    }

    public record CreatePackageRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 100) String type,
            @NotNull @Positive BigDecimal price,
            @Size(max = 20) List<@NotBlank @Size(max = 255) String> features) {}

    public record SetActiveRequest(@NotNull Boolean isActive) {}

    private final ServicePackageRepository packages;
    private final ContractRepository contracts;
    private final BookingRepository bookings;

    public PackageController(ServicePackageRepository packages, ContractRepository contracts, BookingRepository bookings) {
        this.packages = packages;
        this.contracts = contracts;
        this.bookings = bookings;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<List<PackageDto>> list() {
        return ApiResponse.ok(packages.findAllByStudioIdOrderByPriceDesc(CurrentStudio.require()).stream().map(PackageDto::of).toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PACKAGE_CREATE')")
    @Transactional
    public ApiResponse<PackageDto> create(@Valid @RequestBody CreatePackageRequest req) {
        ServicePackage p = new ServicePackage();
        p.setStudioId(CurrentStudio.require());
        apply(p, req);
        return ApiResponse.ok(PackageDto.of(packages.save(p)), "Đã tạo gói dịch vụ");
    }

    /** Existing contracts keep the name, price and benefits they copied when created */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PACKAGE_UPDATE')")
    @Transactional
    public ApiResponse<PackageDto> update(@PathVariable UUID id, @Valid @RequestBody CreatePackageRequest req) {
        ServicePackage p = studioPackage(id);
        p.getFeatures().clear();
        apply(p, req);
        return ApiResponse.ok(PackageDto.of(p), "Đã cập nhật gói dịch vụ");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PACKAGE_DELETE')")
    @Transactional
    public ApiResponse<Void> delete(@PathVariable UUID id) {
        ServicePackage p = studioPackage(id);
        if (contracts.existsByServicePackageId(id) || bookings.existsByServicePackageId(id)) {
            throw inUse();
        }
        packages.delete(p);
        try {
            packages.flush();
        } catch (DataIntegrityViolationException e) {
            throw inUse(); // a concurrent request used the package after the check above
        }
        return ApiResponse.ok(null, "Đã xóa gói dịch vụ");
    }

    private static AppException inUse() {
        return AppException.conflict("PACKAGE_IN_USE", "Gói đã dùng trong hợp đồng hoặc lịch hẹn, chỉ có thể tắt");
    }

    private ServicePackage studioPackage(UUID id) {
        return packages.findByIdAndStudioId(id, CurrentStudio.require()).orElseThrow(() -> new ResourceNotFoundException("gói dịch vụ", id));
    }

    private static void apply(ServicePackage p, CreatePackageRequest req) {
        p.setName(req.name().trim());
        p.setType(req.type().trim());
        p.setPrice(req.price());
        if (req.features() != null) {
            req.features().stream().map(String::trim).forEach(p.getFeatures()::add);
        }
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAuthority('PACKAGE_TOGGLE')")
    @Transactional
    public ApiResponse<PackageDto> setActive(@PathVariable UUID id, @Valid @RequestBody SetActiveRequest req) {
        ServicePackage p = studioPackage(id);
        p.setActive(req.isActive());
        return ApiResponse.ok(PackageDto.of(p));
    }
}

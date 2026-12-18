package com.weddingevent.admin.supplier;

import com.weddingevent.admin.staff.StaffService;
import com.weddingevent.common.api.ApiResponse;
import com.weddingevent.common.domain.Supplier;
import com.weddingevent.common.domain.SupplierPrice;
import com.weddingevent.common.domain.enums.SupplierCategory;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.SupplierRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The studio's supplier book (CR-17, FN-ADM-SUP-01). Everyone reads it; changes need SUPPLIER_MANAGE. */
@RestController
@RequestMapping("/api/v1/admin/suppliers")
public class SupplierController {

    public record PriceDto(String name, BigDecimal price, String unit) {}

    public record SupplierDto(String id, String name, SupplierCategory category, String contactName, String phone, boolean hasZalo,
            String address, List<String> links, String notes, Integer rating, List<PriceDto> prices) {
        static SupplierDto of(Supplier s) {
            return new SupplierDto(s.getId().toString(), s.getName(), s.getCategory(), s.getContactName(), s.getPhone(), s.isHasZalo(),
                    s.getAddress(), List.copyOf(s.getLinks()), s.getNotes(), s.getRating(),
                    s.getPrices().stream().map(p -> new PriceDto(p.getName(), p.getPrice(), p.getUnit())).toList());
        }
    }

    public record PriceRequest(
            @NotBlank @Size(max = 200) String name,
            @NotNull @PositiveOrZero @Digits(integer = 15, fraction = 0) BigDecimal price,
            @Size(max = 50) String unit) {}

    public record SupplierRequest(
            @NotBlank @Size(max = 200) String name,
            @NotNull SupplierCategory category,
            @Size(max = 100) String contactName,
            @Pattern(regexp = "^$|" + StaffService.VN_PHONE, message = "Số điện thoại không hợp lệ") String phone,
            Boolean hasZalo,
            @Size(max = 255) String address,
            @Size(max = 3) List<@NotBlank @Size(max = 500) @Pattern(regexp = "^https?://.+", message = "Link phải bắt đầu bằng http:// hoặc https://") String> links,
            @Size(max = 1000) String notes,
            @Min(1) @Max(5) Integer rating,
            @Size(max = 50) List<@NotNull @Valid PriceRequest> prices) {}

    private final SupplierRepository suppliers;

    public SupplierController(SupplierRepository suppliers) {
        this.suppliers = suppliers;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<List<SupplierDto>> list() {
        return ApiResponse.ok(suppliers.findAllByOrderByNameAsc().stream().map(SupplierDto::of).toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('SUPPLIER_MANAGE')")
    @Transactional
    public ApiResponse<SupplierDto> create(@Valid @RequestBody SupplierRequest req) {
        Supplier s = new Supplier();
        apply(s, req);
        return ApiResponse.ok(SupplierDto.of(suppliers.save(s)), "Đã thêm nhà cung cấp");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPPLIER_MANAGE')")
    @Transactional
    public ApiResponse<SupplierDto> update(@PathVariable UUID id, @Valid @RequestBody SupplierRequest req) {
        Supplier s = find(id);
        apply(s, req);
        return ApiResponse.ok(SupplierDto.of(s), "Đã cập nhật nhà cung cấp");
    }

    /** Expenses paid to it stay in the cash book, unlinked (ON DELETE SET NULL) */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPPLIER_MANAGE')")
    @Transactional
    public ApiResponse<Void> delete(@PathVariable UUID id) {
        suppliers.delete(find(id));
        return ApiResponse.ok(null, "Đã xóa nhà cung cấp");
    }

    private Supplier find(UUID id) {
        return suppliers.findById(id).orElseThrow(() -> new ResourceNotFoundException("nhà cung cấp", id));
    }

    private static void apply(Supplier s, SupplierRequest req) {
        s.setName(req.name().trim());
        s.setCategory(req.category());
        s.setContactName(blankToNull(req.contactName()));
        s.setPhone(blankToNull(req.phone()));
        s.setHasZalo(Boolean.TRUE.equals(req.hasZalo()));
        s.setAddress(blankToNull(req.address()));
        s.setNotes(blankToNull(req.notes()));
        s.setRating(req.rating());
        s.getLinks().clear();
        if (req.links() != null) {
            req.links().stream().map(String::trim).forEach(s.getLinks()::add);
        }
        s.getPrices().clear();
        if (req.prices() != null) {
            req.prices().forEach(p -> s.getPrices().add(new SupplierPrice(p.name().trim(), p.price(), p.unit() == null ? "" : p.unit().trim())));
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

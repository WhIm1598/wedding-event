package com.weddingevent.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One package of a contract (CR-14). Name and benefits are copies, so later package edits don't change the contract. */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContractItem {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_package_id")
    private ServicePackage servicePackage;

    @Column(name = "package_name", nullable = false)
    private String packageName;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<String> features;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 0)
    private BigDecimal unitPrice;

    /** CR-29: whole percent off this line only, 0–100 */
    @Column(name = "discount_percent", nullable = false)
    private int discountPercent;

    public ContractItem(ServicePackage pkg, BigDecimal unitPrice) {
        this(pkg, unitPrice, 0);
    }

    public ContractItem(ServicePackage pkg, BigDecimal unitPrice, int discountPercent) {
        this(pkg, pkg.getName(), pkg.getFeatures(), unitPrice, discountPercent);
    }

    private ContractItem(ServicePackage pkg, String packageName, List<String> features, BigDecimal unitPrice, int discountPercent) {
        if (discountPercent < 0 || discountPercent > 100) {
            throw new IllegalArgumentException("discountPercent must be 0-100");
        }
        servicePackage = pkg;
        this.packageName = packageName;
        this.features = List.copyOf(features);
        this.unitPrice = unitPrice;
        this.discountPercent = discountPercent;
    }

    /** What the customer pays for this line: price × (100 − discount) / 100, rounded half up to the đồng */
    public BigDecimal getAmount() {
        return unitPrice.multiply(BigDecimal.valueOf(100L - discountPercent)).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    /** The same agreed package at this price and discount; this very line when neither changes */
    public ContractItem withPrice(BigDecimal price, int discount) {
        return price.compareTo(unitPrice) == 0 && discount == discountPercent ? this
                : new ContractItem(servicePackage, packageName, features, price, discount);
    }
}

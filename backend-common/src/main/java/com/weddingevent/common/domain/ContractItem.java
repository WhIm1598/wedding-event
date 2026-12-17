package com.weddingevent.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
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

    public ContractItem(ServicePackage pkg, BigDecimal unitPrice) {
        this(pkg, pkg.getName(), pkg.getFeatures(), unitPrice);
    }

    private ContractItem(ServicePackage pkg, String packageName, List<String> features, BigDecimal unitPrice) {
        servicePackage = pkg;
        this.packageName = packageName;
        this.features = List.copyOf(features);
        this.unitPrice = unitPrice;
    }

    /** The same agreed package at this price; this very line when the price doesn't change */
    public ContractItem withPrice(BigDecimal price) {
        return price.compareTo(unitPrice) == 0 ? this : new ContractItem(servicePackage, packageName, features, price);
    }
}

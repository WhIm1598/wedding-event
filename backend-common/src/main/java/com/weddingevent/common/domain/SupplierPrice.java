package com.weddingevent.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One line of a supplier's price list (CR-17) */
@Getter
@Embeddable
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SupplierPrice {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 15, scale = 0)
    private BigDecimal price;

    /** e.g. "/buổi"; "" when none */
    @Column(nullable = false)
    private String unit;
}

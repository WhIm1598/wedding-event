package com.weddingevent.common.domain;

import com.weddingevent.common.domain.enums.SupplierCategory;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A supplier in the studio's own book (CR-17, FN-ADM-SUP-01); not the WedPlanner app's vendors */
@Getter
@Setter
@Entity
@Table(name = "suppliers")
public class Supplier extends StudioOwnedEntity {

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SupplierCategory category;

    @Column(name = "contact_name")
    private String contactName;

    private String phone;

    @Column(name = "has_zalo", nullable = false)
    private boolean hasZalo;

    /** Address or area */
    private String address;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<String> links = new ArrayList<>();

    private String notes;

    /** 1-5, null = not rated */
    private Integer rating;

    @ElementCollection
    @CollectionTable(name = "supplier_prices", joinColumns = @JoinColumn(name = "supplier_id"))
    @OrderColumn(name = "position")
    private List<SupplierPrice> prices = new ArrayList<>();
}

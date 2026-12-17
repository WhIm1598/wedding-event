package com.weddingevent.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One line of a contract's history (CR-21). Never changed once written. */
@Getter
@Entity
@Table(name = "contract_events")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContractEvent extends StudioOwnedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false, updatable = false)
    private Contract contract;

    /** Null when it was the customer, or demo data */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id", updatable = false)
    private User actor;

    @Column(nullable = false, updatable = false)
    private String description;

    /** Order of writing, set by the database */
    @Column(insertable = false, updatable = false)
    private Long seq;

    public ContractEvent(Contract contract, User actor, String description) {
        this.contract = contract;
        this.actor = actor;
        this.description = description;
    }
}

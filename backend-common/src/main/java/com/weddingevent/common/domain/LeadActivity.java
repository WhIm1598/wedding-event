package com.weddingevent.common.domain;

import com.weddingevent.common.domain.enums.ActivityChannel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One line of a customer's timeline (CR-25, FN-ADM-CRM-02). Never changed once written. */
@Getter
@Entity
@Table(name = "lead_activities")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LeadActivity extends StudioOwnedEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false, updatable = false)
    private Lead lead;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private ActivityChannel channel;

    @Column(nullable = false, updatable = false)
    private String content;

    /** Null for demo data */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id", updatable = false)
    private User actor;

    /** Order of writing, set by the database */
    @Column(insertable = false, updatable = false)
    private Long seq;

    public LeadActivity(Lead lead, ActivityChannel channel, String content, User actor) {
        this.lead = lead;
        this.channel = channel;
        this.content = content;
        this.actor = actor;
    }
}

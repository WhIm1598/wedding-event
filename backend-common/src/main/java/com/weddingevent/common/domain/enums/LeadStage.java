package com.weddingevent.common.domain.enums;

public enum LeadStage {
    NEW_LEAD, IN_CONSULTATION, AWAITING_DEPOSIT, IN_PROGRESS, COMPLETED,
    /** Never signed, or every contract was cancelled (§1.6); off the board unless asked for */
    LOST
}


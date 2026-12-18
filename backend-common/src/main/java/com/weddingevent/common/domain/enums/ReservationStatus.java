package com.weddingevent.common.domain.enums;

public enum ReservationStatus {
    /** Made by someone without ASSET_APPROVE (CR-27): holds the item until approved or rejected */
    PENDING, CONFIRMED, PICKED_UP, RETURNED, CANCELLED
}


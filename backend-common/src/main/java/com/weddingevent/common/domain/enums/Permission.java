package com.weddingevent.common.domain.enums;

import java.util.Set;

/**
 * What a ROLE_STAFF account may do (CR-22, spec §1.5); ROLE_ADMIN has all of them. Stored by name, so never rename one.
 * Accounts, studio settings and Zalo OA are not here on purpose: whoever can grant permissions could grant themselves all.
 */
public enum Permission {
    DASHBOARD_VIEW,
    PACKAGE_CREATE,
    PACKAGE_UPDATE,
    PACKAGE_TOGGLE,
    PACKAGE_DELETE,
    CONTRACT_CREATE,
    CONTRACT_UPDATE,
    CONTRACT_PAYMENT,
    CONTRACT_DELIVER,
    CONTRACT_CANCEL,
    FINANCE_VIEW,
    FINANCE_CREATE,
    BOOKING_VIEW_ALL,
    BOOKING_CREATE,
    BOOKING_APPROVE,
    ASSET_CREATE,
    ASSET_RESERVE,
    ASSET_APPROVE,
    STAFF_CREATE,
    TASK_MANAGE,
    CUSTOMER_MANAGE,
    CUSTOMER_ASSIGN,
    SUPPLIER_MANAGE;

    /** The "Nhân viên" template: what every staff account could do before permissions existed (V22) */
    public static final Set<Permission> STAFF_TEMPLATE = Set.of(BOOKING_CREATE, ASSET_RESERVE, CUSTOMER_MANAGE);
}

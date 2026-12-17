package com.weddingevent.common.domain;

import com.weddingevent.common.domain.enums.Permission;
import com.weddingevent.common.domain.enums.Role;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

@Getter
@Setter
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    private String phone;

    @Column(name = "avatar_url")
    private String avatarUrl;

    /** Null for a new mobile account until it picks ROLE_COUPLE / ROLE_VENDOR (FN-AUTH-03). */
    @Enumerated(EnumType.STRING)
    private Role role;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "is_verified", nullable = false)
    private boolean verified;

    /** A new e-mail waiting for its OTP (FN-AUTH-04); {@code email} keeps the proven address until then */
    @Column(name = "pending_email")
    private String pendingEmail;

    /** Google's user id ({@code sub}) once the account has signed in with Google; null otherwise */
    @Column(name = "google_sub", unique = true)
    private String googleSub;

    /** Wrong admin-console passwords in a row (FN-ADM-AUTH-01 step 3) */
    @Column(name = "failed_login_count", nullable = false)
    private int failedLoginCount;

    /** Admin-console login refused until then */
    @Column(name = "locked_until")
    private Instant lockedUntil;

    /** Set on a temporary password (FN-ADM-USER-01): only change-password, me and logout work until it is changed */
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    /** Last successful admin-console login */
    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    /** Studio of a ROLE_ADMIN / ROLE_STAFF account (ADR-0001); null for mobile and platform accounts */
    @Column(name = "studio_id")
    private UUID studioId;

    /** Links a ROLE_STAFF account to its staff profile so they only see their own schedule. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "staff_member_id")
    private StaffMember staffMember;

    /** Granted one by one to a ROLE_STAFF account (CR-22); read {@link #effectivePermissions()} to check access */
    @ElementCollection
    @CollectionTable(name = "user_permissions", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false)
    @BatchSize(size = 100)
    private Set<Permission> permissions = new HashSet<>();

    /** What the account may do, in enum order: everything for a manager, its own list for staff */
    public Set<Permission> effectivePermissions() {
        return role == Role.ROLE_ADMIN ? EnumSet.allOf(Permission.class)
                : role == Role.ROLE_STAFF ? new TreeSet<>(permissions)
                : Set.of();
    }
}

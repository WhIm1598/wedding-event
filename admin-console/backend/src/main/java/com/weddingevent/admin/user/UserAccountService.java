package com.weddingevent.admin.user;

import com.weddingevent.admin.security.ConsoleAuthenticationConverter;
import com.weddingevent.admin.security.CurrentStudio;
import com.weddingevent.admin.staff.StaffService;
import com.weddingevent.common.api.PageResponse;
import com.weddingevent.common.domain.StaffMember;
import com.weddingevent.common.domain.User;
import com.weddingevent.common.domain.enums.Permission;
import com.weddingevent.common.domain.enums.Role;
import com.weddingevent.common.exception.AppException;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.RefreshTokenRepository;
import com.weddingevent.common.repository.StaffRepository;
import com.weddingevent.common.repository.UserRepository;
import com.weddingevent.common.support.CodeGenerator;
import com.weddingevent.common.support.CodeGenerator.Code;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FN-ADM-USER-01: login accounts of the caller's studio (ADR-0001). Accounts are never deleted, only locked. */
@Service
public class UserAccountService {

    static final int TEMP_PASSWORD_LENGTH = 12;
    /** No look-alike characters (0/O, 1/l/I), since the password is read out or copied by hand */
    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    public record UserAccountDto(String id, String email, String name, Role role, String staffId, String staffName,
            String staffCode, String staffPosition, boolean isActive, Instant lastLoginAt, Set<Permission> permissions) {
        static UserAccountDto of(User u) {
            StaffMember s = u.getStaffMember();
            return new UserAccountDto(u.getId().toString(), u.getEmail(), u.getFullName(), u.getRole(),
                    s == null ? null : s.getId().toString(), s == null ? null : s.getFullName(),
                    s == null ? null : s.getCode(), s == null ? null : s.getPosition(), u.isActive(), u.getLastLoginAt(), u.effectivePermissions());
        }
    }

    /** The temporary password is only ever shown in this response */
    public record CreatedAccountDto(UserAccountDto user, String temporaryPassword) {}

    public record CreateUserRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 100) String name,
            @NotNull Role role,
            UUID staffId,
            /** Only for a staff account without a profile: the new profile's phone (CR-24) */
            @Pattern(regexp = StaffService.VN_PHONE, message = "Số điện thoại không hợp lệ") String phone,
            /** Staff only (CR-22); left out = the staff template. A manager has every permission anyway */
            Set<@NotNull Permission> permissions) {}

    /**
     * The edit form always sends every field; {@code staffId = null} unlinks the staff profile. Without
     * {@code permissions} (web tabs from before CR-22) a staff account keeps its list.
     */
    public record UpdateUserRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull Role role,
            @NotNull Boolean isActive,
            UUID staffId,
            Set<@NotNull Permission> permissions) {}

    private final UserRepository users;
    private final StaffRepository staff;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final CodeGenerator codes;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public UserAccountService(UserRepository users, StaffRepository staff, RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder, CodeGenerator codes, Clock clock) {
        this.users = users;
        this.staff = staff;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.codes = codes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserAccountDto> list(int page, int size, Role role, Boolean active) {
        return PageResponse.of(users.findConsoleUsers(CurrentStudio.require(), ConsoleAuthenticationConverter.STUDIO_ROLES, role, active,
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100))), UserAccountDto::of);
    }

    @Transactional
    public CreatedAccountDto create(CreateUserRequest req) {
        return createIn(CurrentStudio.require(), req);
    }

    /** Also used by the platform admin for a studio's first admin (ADR-0001) */
    @Transactional
    public CreatedAccountDto createIn(UUID studioId, CreateUserRequest req) {
        requireConsoleRole(req.role());
        // Lower case, like AdminBootstrap: the unique index is case-sensitive while login compares lower(email)
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw AppException.conflict("EMAIL_EXISTS", "Email đã được dùng cho một tài khoản khác");
        }
        User u = new User();
        u.setEmail(email);
        u.setFullName(req.name().trim());
        grant(u, req.role(), req.permissions());
        u.setRole(req.role());
        u.setStudioId(studioId);
        u.setVerified(true);
        u.setStaffMember(req.role() == Role.ROLE_STAFF && req.staffId() == null
                ? newStaffProfile(studioId, u.getFullName(), req.phone())
                : linkableStaff(req.staffId(), null));
        String temporary = temporaryPassword(u);
        return new CreatedAccountDto(UserAccountDto.of(users.save(u)), temporary);
    }

    @Transactional
    public UserAccountDto update(UUID actorId, UUID id, UpdateUserRequest req) {
        requireConsoleRole(req.role());
        User u = consoleUser(id);
        boolean staysActiveAdmin = req.isActive() && req.role() == Role.ROLE_ADMIN;
        boolean wasActiveAdmin = u.isActive() && u.getRole() == Role.ROLE_ADMIN;
        if (u.getId().equals(actorId) && !staysActiveAdmin) {
            throw AppException.conflict("CANNOT_MODIFY_SELF", "Không thể tự khóa hoặc tự hạ quyền tài khoản của mình");
        }
        if (wasActiveAdmin && !staysActiveAdmin
                && users.findActiveAdminsForUpdate(u.getStudioId()).stream().noneMatch(a -> !a.getId().equals(u.getId()))) {
            throw AppException.conflict("LAST_ADMIN", "Phải còn ít nhất một quản lý đang hoạt động");
        }
        // An old account without a profile can still be locked, e.g. when someone leaves
        boolean lockingUnlinked = !req.isActive() && u.getStaffMember() == null;
        if (req.role() == Role.ROLE_STAFF && req.staffId() == null && !lockingUnlinked) {
            throw AppException.invalidField("staffId", "Tài khoản nhân viên phải gắn hồ sơ nhân sự");
        }
        if (u.isActive() && !req.isActive()) {
            refreshTokens.revokeAll(u.getId(), clock.instant());
        }
        u.setFullName(req.name().trim());
        grant(u, req.role(), req.permissions());
        u.setRole(req.role());
        u.setActive(req.isActive());
        u.setStaffMember(linkableStaff(req.staffId(), u.getId()));
        return UserAccountDto.of(u);
    }

    /** Call before the role changes: becoming staff without a list starts from the template, not from old grants */
    private static void grant(User u, Role role, Set<Permission> requested) {
        Set<Permission> granted = role == Role.ROLE_ADMIN ? Set.of()
                : requested != null ? requested
                : u.getRole() == Role.ROLE_STAFF ? Set.copyOf(u.getPermissions())
                : Permission.STAFF_TEMPLATE;
        u.getPermissions().retainAll(granted);
        u.getPermissions().addAll(granted);
    }

    /** New temporary password; every session of the account ends */
    @Transactional
    public CreatedAccountDto resetPassword(UUID id) {
        User u = consoleUser(id);
        String temporary = temporaryPassword(u);
        u.setFailedLoginCount(0);
        u.setLockedUntil(null);
        refreshTokens.revokeAll(u.getId(), clock.instant());
        return new CreatedAccountDto(UserAccountDto.of(u), temporary);
    }

    private String temporaryPassword(User u) {
        String password;
        do {
            StringBuilder sb = new StringBuilder(TEMP_PASSWORD_LENGTH);
            for (int i = 0; i < TEMP_PASSWORD_LENGTH; i++) {
                sb.append(TEMP_PASSWORD_CHARS.charAt(random.nextInt(TEMP_PASSWORD_CHARS.length())));
            }
            password = sb.toString();
        } while (!password.chars().anyMatch(Character::isLetter) || !password.chars().anyMatch(Character::isDigit));
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setMustChangePassword(true);
        return password;
    }

    /** A staff account always has a staff profile, so its schedule and tasks reach it (CR-24) */
    private StaffMember newStaffProfile(UUID studioId, String name, String phone) {
        if (phone == null || phone.isBlank()) {
            throw AppException.invalidField("phone", "Nhân viên cần số điện thoại để tạo hồ sơ nhân sự");
        }
        StaffMember s = new StaffMember();
        s.setCode(codes.next(Code.STAFF, studioId));
        s.setFullName(name);
        s.setPhone(phone);
        s.setPosition("Nhân viên");
        return staff.save(s);
    }

    /** The staff row lock serializes two requests linking the same profile */
    private StaffMember linkableStaff(UUID staffId, UUID accountId) {
        if (staffId == null) {
            return null;
        }
        List<StaffMember> locked = staff.findAllByIdForUpdate(List.of(staffId));
        if (locked.isEmpty()) {
            throw new ResourceNotFoundException("Nhân sự", staffId);
        }
        users.findByStaffMemberId(staffId).filter(other -> !other.getId().equals(accountId)).ifPresent(other -> {
            throw AppException.conflict("STAFF_ALREADY_LINKED", "Nhân sự này đã có tài khoản đăng nhập");
        });
        return locked.getFirst();
    }

    private User consoleUser(UUID id) {
        UUID studio = CurrentStudio.require();
        return users.findById(id).filter(u -> studio.equals(u.getStudioId()))
                .orElseThrow(() -> new ResourceNotFoundException("Tài khoản", id));
    }

    private static void requireConsoleRole(Role role) {
        if (!ConsoleAuthenticationConverter.STUDIO_ROLES.contains(role)) {
            throw AppException.invalidField("role", "Vai trò phải là ROLE_ADMIN hoặc ROLE_STAFF");
        }
    }
}

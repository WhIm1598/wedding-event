package com.weddingevent.admin.security;

import com.weddingevent.common.domain.enums.Permission;
import com.weddingevent.common.domain.enums.Role;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** The authenticated caller, read from the access token. */
public record CurrentUser(UUID id, String email, Role role, UUID staffMemberId, UUID studioId) {

    public static CurrentUser from(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList(TokenService.CLAIM_ROLES);
        String staffId = jwt.getClaimAsString(TokenService.CLAIM_STAFF_ID);
        String studioId = jwt.getClaimAsString(TokenService.CLAIM_STUDIO_ID);
        return new CurrentUser(
                UUID.fromString(jwt.getSubject()),
                jwt.getClaimAsString(TokenService.CLAIM_EMAIL),
                Role.valueOf(roles.getFirst()),
                staffId == null ? null : UUID.fromString(staffId),
                studioId == null ? null : UUID.fromString(studioId));
    }

    /** Account id of the caller of this request; null when nobody is signed in (public page, demo data) */
    public static UUID idOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof Jwt jwt ? UUID.fromString(jwt.getSubject()) : null;
    }

    /** Whether the caller of this request has the permission now (CR-22), as loaded by ConsoleAuthenticationConverter */
    public static boolean can(Permission permission) {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> permission.name().equals(a.getAuthority()));
    }
}

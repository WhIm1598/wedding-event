package com.weddingevent.admin.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.weddingevent.admin.config.AppProperties;
import com.weddingevent.common.domain.enums.Permission;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless JWT (HS256) security. Every /api/v1/admin/** call needs ROLE_ADMIN or ROLE_STAFF; the
 * operations of spec §1.5 also need their {@link Permission}, repeated with @PreAuthorize on the controllers.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String PLATFORM_ADMIN = "hasRole('PLATFORM_ADMIN')";

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JwtDecoder accessTokenDecoder, ConsoleAuthenticationConverter accounts,
            SecurityErrorHandler errors) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/admin/auth/login", "/api/v1/admin/auth/refresh", "/api/v1/admin/auth/logout").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/error").permitAll()
                        // The customer's contract page (FN-PUB-CONTR-01): the link token is the credential; rate-limited at the gateway
                        .requestMatchers("/api/v1/public/contracts/**").permitAll()
                        // Also reachable with a temporary password, which grants no role (FN-ADM-AUTH-01 step 6)
                        .requestMatchers("/api/v1/admin/auth/me", "/api/v1/admin/auth/change-password",
                                "/api/v1/admin/auth/logout-all").authenticated()
                        // Permissions are enforced here, before request parsing/validation, so a caller without one
                        // gets 403 rather than validation details. @PreAuthorize repeats them as defense in depth.
                        .requestMatchers("/api/v1/admin/dashboard/**").hasAuthority(Permission.DASHBOARD_VIEW.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/financials/**").hasAuthority(Permission.FINANCE_CREATE.name())
                        .requestMatchers("/api/v1/admin/financials/**").hasAuthority(Permission.FINANCE_VIEW.name())
                        .requestMatchers("/api/v1/admin/staff/*/tasks", "/api/v1/admin/staff/tasks/**").hasAuthority(Permission.TASK_MANAGE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/staff").hasAuthority(Permission.STAFF_CREATE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/bookings").hasAuthority(Permission.BOOKING_CREATE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/bookings/*/reject").hasAuthority(Permission.BOOKING_APPROVE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/assets").hasAuthority(Permission.ASSET_CREATE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/assets/import").hasAuthority(Permission.ASSET_CREATE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/assets/booking", "/api/v1/admin/assets/reservations/*/pickup",
                                "/api/v1/admin/assets/reservations/*/return").hasAuthority(Permission.ASSET_RESERVE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/assets/reservations/*/approve").hasAuthority(Permission.ASSET_APPROVE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/assets/reservations/*/cancel")
                                .hasAnyAuthority(Permission.ASSET_RESERVE.name(), Permission.ASSET_APPROVE.name())
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/admin/assets/*/status").hasAuthority(Permission.ASSET_CREATE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/contracts").hasAuthority(Permission.CONTRACT_CREATE.name())
                        .requestMatchers(HttpMethod.PUT, "/api/v1/admin/contracts/*").hasAuthority(Permission.CONTRACT_UPDATE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/contracts/*/payments").hasAuthority(Permission.CONTRACT_PAYMENT.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/contracts/*/cancel").hasAuthority(Permission.CONTRACT_CANCEL.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/contracts/*/deliver", "/api/v1/admin/contracts/*/revoke-link")
                                .hasAuthority(Permission.CONTRACT_DELIVER.name())
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/admin/crm/customers/*/assignee").hasAuthority(Permission.CUSTOMER_ASSIGN.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/crm/customers", "/api/v1/admin/crm/customers/*/activities")
                        .hasAuthority(Permission.CUSTOMER_MANAGE.name())
                        .requestMatchers(HttpMethod.PUT, "/api/v1/admin/crm/customers/*").hasAuthority(Permission.CUSTOMER_MANAGE.name())
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/admin/crm/customers/**").hasAuthority(Permission.CUSTOMER_MANAGE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/packages").hasAuthority(Permission.PACKAGE_CREATE.name())
                        .requestMatchers(HttpMethod.PUT, "/api/v1/admin/packages/**").hasAuthority(Permission.PACKAGE_UPDATE.name())
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/admin/packages/**").hasAuthority(Permission.PACKAGE_TOGGLE.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/admin/packages/**").hasAuthority(Permission.PACKAGE_DELETE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/suppliers").hasAuthority(Permission.SUPPLIER_MANAGE.name())
                        .requestMatchers(HttpMethod.PUT, "/api/v1/admin/suppliers/*").hasAuthority(Permission.SUPPLIER_MANAGE.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/admin/suppliers/*").hasAuthority(Permission.SUPPLIER_MANAGE.name())
                        // Never grantable (CR-22): accounts, studio settings, Zalo OA
                        .requestMatchers("/api/v1/admin/users/**", "/api/v1/admin/settings/zalo-oa").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/admin/settings/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/**").hasAnyRole("ADMIN", "STAFF")
                        // Studios are managed by the platform admin only (ADR-0001)
                        .requestMatchers("/api/v1/platform/**").hasRole("PLATFORM_ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.decoder(accessTokenDecoder).jwtAuthenticationConverter(accounts))
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors))
                .exceptionHandling(e -> e.authenticationEntryPoint(errors).accessDeniedHandler(errors));
        return http.build();
    }

    @Bean
    SecretKey jwtSigningKey(AppProperties props) {
        return new SecretKeySpec(props.jwt().secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
    }

    /** Resource-server decoder: accepts only access tokens (refresh tokens can't call the API). */
    @Bean
    JwtDecoder accessTokenDecoder(SecretKey jwtSigningKey, AppProperties props) {
        return decoder(jwtSigningKey, props, TokenService.TYPE_ACCESS);
    }

    static NimbusJwtDecoder decoder(SecretKey key, AppProperties props, String requiredType) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> type = jwt -> requiredType.equals(jwt.getClaimAsString(TokenService.CLAIM_TYPE))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong token type", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(props.jwt().issuer()), type));
        return decoder;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Only needed when the SPA is served from another origin; the Vite proxy / nginx gateway avoid CORS. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(AppProperties props) {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origins = props.cors() == null || props.cors().allowedOrigins() == null ? List.of() : props.cors().allowedOrigins();
        config.setAllowedOrigins(origins.stream().filter(o -> !o.isBlank()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}

package com.bikeandbids.auth.service;

import com.bikeandbids.auth.dto.UpdateProfileRequest;
import com.bikeandbids.auth.dto.UserProfileResponse;
import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.repository.UserRepository;
import com.bikeandbids.common.exception.BusinessRuleException;
import com.bikeandbids.common.exception.ConflictException;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Synchronizes authenticated Keycloak OIDC identities (BFF OidcUser or Bearer Jwt) into the local PostgreSQL users table.
 */
@Service
public class AuthService {

    private static final String DEFAULT_CITY = "Pune";
    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User resolveOrSyncCurrentUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new BusinessRuleException("Authenticated user context is required");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof Jwt jwt) {
            return resolveOrSyncCurrentUser(jwt);
        }
        if (principal instanceof OidcUser oidcUser) {
            return syncFromClaims(
                    oidcUser.getSubject(),
                    oidcUser.getEmail(),
                    oidcUser.getClaimAsString("preferred_username"),
                    oidcUser.getFullName(),
                    oidcUser.getEmailVerified(),
                    resolveRoleFromAuthoritiesOrClaims(authentication.getAuthorities(), oidcUser.getClaims())
            );
        }
        throw new BusinessRuleException("Unsupported authentication principal");
    }

    @Transactional
    public User resolveOrSyncCurrentUser(Jwt jwt) {
        return syncFromClaims(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("preferred_username"),
                jwt.getClaimAsString("name"),
                jwt.getClaimAsBoolean("email_verified"),
                resolvePrimaryRole(jwt.getClaims())
        );
    }

    @Transactional
    public UserProfileResponse getProfile(Authentication authentication) {
        return UserProfileResponse.from(resolveOrSyncCurrentUser(authentication));
    }

    @Transactional
    public UserProfileResponse getProfile(Jwt jwt) {
        return UserProfileResponse.from(resolveOrSyncCurrentUser(jwt));
    }

    @Transactional
    public UserProfileResponse updateProfile(Authentication authentication, UpdateProfileRequest request) {
        return updateProfileForUser(resolveOrSyncCurrentUser(authentication), request);
    }

    @Transactional
    public UserProfileResponse updateProfile(Jwt jwt, UpdateProfileRequest request) {
        return updateProfileForUser(resolveOrSyncCurrentUser(jwt), request);
    }

    private UserProfileResponse updateProfileForUser(User user, UpdateProfileRequest request) {
        String normalizedPhone = request.phone().trim();
        if (userRepository.existsByPhoneAndIdNot(normalizedPhone, user.getId())) {
            throw new ConflictException("Phone number is already linked to another account");
        }
        user.updateProfile(request.fullName().trim(), normalizedPhone, request.city().trim());
        return UserProfileResponse.from(userRepository.save(user));
    }

    private User syncFromClaims(
            String sub,
            String rawEmail,
            String preferredUsername,
            String rawName,
            Boolean emailVerified,
            Role role
    ) {
        if (sub == null || sub.isBlank()) {
            throw new BusinessRuleException("OIDC subject (sub) claim is missing");
        }

        String email = resolveEmail(rawEmail, preferredUsername, sub);
        String fullName = resolveFullName(rawName, preferredUsername, email);
        boolean verified = Boolean.TRUE.equals(emailVerified);

        return userRepository.findByKeycloakSub(sub)
                .map(existing -> {
                    existing.syncFromKeycloak(fullName, email, role, verified);
                    return existing;
                })
                .or(() -> verified
                        ? userRepository.findByEmailIgnoreCase(email).map(existing -> {
                            existing.rebindKeycloakSub(sub);
                            existing.syncFromKeycloak(fullName, email, role, true);
                            return userRepository.save(existing);
                        })
                        : Optional.empty())
                .orElseGet(() -> userRepository.save(
                        new User(sub, fullName, email, null, role, DEFAULT_CITY, verified)
                ));
    }

    private String resolveEmail(String rawEmail, String preferredUsername, String sub) {
        String candidate = rawEmail;
        if (candidate == null || candidate.isBlank()) {
            candidate = preferredUsername;
        }
        if (candidate == null || candidate.isBlank()) {
            return sub + "@users.bikeandbids.local";
        }
        return candidate.trim().toLowerCase();
    }

    private String resolveFullName(String rawName, String preferredUsername, String fallbackEmail) {
        String candidate = rawName;
        if (candidate == null || candidate.isBlank()) {
            candidate = preferredUsername;
        }
        if (candidate == null || candidate.isBlank()) {
            return fallbackEmail;
        }
        return candidate.trim();
    }

    private Role resolveRoleFromAuthoritiesOrClaims(
            Collection<? extends GrantedAuthority> authorities,
            Map<String, Object> claims
    ) {
        if (authorities != null && !authorities.isEmpty()) {
            Set<String> names = authorities.stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(Objects::nonNull)
                    .map(String::toUpperCase)
                    .collect(Collectors.toSet());
            if (names.contains("ROLE_ADMIN")) return Role.ADMIN;
            if (names.contains("ROLE_MECHANIC")) return Role.MECHANIC;
            if (names.contains("ROLE_SELLER")) return Role.SELLER;
            if (names.contains("ROLE_BUYER")) return Role.BUYER;
        }
        return resolvePrimaryRole(claims);
    }

    private Role resolvePrimaryRole(Map<String, Object> claims) {
        if (claims == null || !(claims.get("realm_access") instanceof Map<?, ?> realmAccess)) {
            return Role.BUYER;
        }
        if (!(realmAccess.get("roles") instanceof Collection<?> rawRoles)) {
            return Role.BUYER;
        }
        Set<String> normalized = rawRoles.stream()
                .filter(Objects::nonNull)
                .map(Object::toString)
                .map(String::toUpperCase)
                .collect(Collectors.toSet());

        if (normalized.contains(Role.ADMIN.name())) return Role.ADMIN;
        if (normalized.contains(Role.MECHANIC.name())) return Role.MECHANIC;
        if (normalized.contains(Role.SELLER.name())) return Role.SELLER;
        return Role.BUYER;
    }
}

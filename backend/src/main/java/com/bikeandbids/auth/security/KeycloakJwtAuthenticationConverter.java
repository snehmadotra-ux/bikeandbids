package com.bikeandbids.auth.security;

import com.bikeandbids.auth.model.Role;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Maps Keycloak realm_access and resource_access roles from OIDC JWTs into Spring ROLE_* authorities.
 */
public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final Set<String> VALID_ROLES = Set.of(
            Role.BUYER.name(),
            Role.SELLER.name(),
            Role.MECHANIC.name(),
            Role.ADMIN.name()
    );

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = extractAuthorities(jwt.getClaims());
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }

    public static Set<GrantedAuthority> extractAuthorities(Map<String, Object> claims) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        if (claims != null) {
            if (claims.get("realm_access") instanceof Map<?, ?> realmAccess) {
                extractRoles(realmAccess, authorities);
            }
            if (claims.get("resource_access") instanceof Map<?, ?> resourceAccess) {
                for (Object clientEntry : resourceAccess.values()) {
                    if (clientEntry instanceof Map<?, ?> clientMap) {
                        extractRoles(clientMap, authorities);
                    }
                }
            }
        }
        if (authorities.isEmpty()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + Role.BUYER.name()));
        }
        return authorities;
    }

    private static void extractRoles(Map<?, ?> accessMap, Set<GrantedAuthority> authorities) {
        Object rawRoles = accessMap.get("roles");
        if (!(rawRoles instanceof Collection<?> roleCollection)) {
            return;
        }
        Set<SimpleGrantedAuthority> mapped = roleCollection.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .map(String::toUpperCase)
                .filter(VALID_ROLES::contains)
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toSet());
        authorities.addAll(mapped);
    }
}

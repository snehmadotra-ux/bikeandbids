package com.bikeandbids.auth.security;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * Loads OIDC user for BFF oauth2Login sessions and enriches Spring ROLE_* authorities
 * from Keycloak's access token realm_access/resource_access claims.
 */
public class KeycloakOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private final OidcUserService delegate = new OidcUserService();
    private final JwtDecoder jwtDecoder;

    public KeycloakOidcUserService(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = delegate.loadUser(userRequest);
        Map<String, Object> mergedClaims = new LinkedHashMap<>(oidcUser.getClaims());

        String accessTokenValue = userRequest.getAccessToken().getTokenValue();
        try {
            Jwt accessJwt = jwtDecoder.decode(accessTokenValue);
            if (accessJwt.getClaims().containsKey("realm_access")) {
                mergedClaims.put("realm_access", accessJwt.getClaims().get("realm_access"));
            }
            if (accessJwt.getClaims().containsKey("resource_access")) {
                mergedClaims.put("resource_access", accessJwt.getClaims().get("resource_access"));
            }
        } catch (Exception ignored) {
            // Fall back to ID token / UserInfo claims if access token is opaque.
        }

        Set<GrantedAuthority> authorities = new LinkedHashSet<>(oidcUser.getAuthorities());
        authorities.addAll(KeycloakJwtAuthenticationConverter.extractAuthorities(mergedClaims));

        return new DefaultOidcUser(authorities, oidcUser.getIdToken(), oidcUser.getUserInfo(), "sub");
    }
}

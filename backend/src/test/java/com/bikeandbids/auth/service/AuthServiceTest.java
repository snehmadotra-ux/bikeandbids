package com.bikeandbids.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bikeandbids.auth.dto.UpdateProfileRequest;
import com.bikeandbids.auth.dto.UserProfileResponse;
import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.repository.UserRepository;
import com.bikeandbids.common.exception.ConflictException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository);
    }

    @Test
    void provisionsLocalUserOnFirstKeycloakLogin() {
        Jwt jwt = buildJwt("kc-sub-1", "Kabir@Example.com", "Kabir Deshmukh", List.of("SELLER"));
        when(userRepository.findByKeycloakSub("kc-sub-1")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 15L);
            return saved;
        });

        UserProfileResponse profile = authService.getProfile(jwt);

        assertThat(profile.id()).isEqualTo(15L);
        assertThat(profile.keycloakSub()).isEqualTo("kc-sub-1");
        assertThat(profile.email()).isEqualTo("kabir@example.com");
        assertThat(profile.role()).isEqualTo(Role.SELLER);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void rejectsPhoneConflictDuringProfileUpdate() {
        Jwt jwt = buildJwt("kc-sub-2", "rohan@example.com", "Rohan", List.of("BUYER"));
        User existing = new User("kc-sub-2", "Rohan", "rohan@example.com", null, Role.BUYER, "Pune", true);
        ReflectionTestUtils.setField(existing, "id", 20L);
        when(userRepository.findByKeycloakSub("kc-sub-2")).thenReturn(Optional.of(existing));
        when(userRepository.existsByPhoneAndIdNot("9876543210", 20L)).thenReturn(true);

        UpdateProfileRequest request = new UpdateProfileRequest("Rohan Patil", "9876543210", "Mumbai");

        assertThatThrownBy(() -> authService.updateProfile(jwt, request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void provisionsLocalUserFromBffOidcSessionAuthentication() {
        OidcIdToken idToken = OidcIdToken.withTokenValue("id-tok")
                .subject("kc-sub-mech")
                .claim("email", "mechanic@bikeandbids.in")
                .claim("name", "Vikram Joshi")
                .claim("email_verified", true)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_MECHANIC"));
        OidcUser oidcUser = new DefaultOidcUser(authorities, idToken, "sub");
        OAuth2AuthenticationToken auth = new OAuth2AuthenticationToken(oidcUser, authorities, "keycloak");

        when(userRepository.findByKeycloakSub("kc-sub-mech")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 30L);
            return saved;
        });

        UserProfileResponse profile = authService.getProfile(auth);

        assertThat(profile.id()).isEqualTo(30L);
        assertThat(profile.role()).isEqualTo(Role.MECHANIC);
        assertThat(profile.email()).isEqualTo("mechanic@bikeandbids.in");
    }

    @Test
    void rebindsKeycloakSubjectWhenVerifiedEmailMatchesExistingUser() {
        User existing = new User("old-kc-sub", "Aarav Kulkarni", "buyer@bikeandbids.in", "9820011223", Role.BUYER, "Pune", true);
        ReflectionTestUtils.setField(existing, "id", 42L);
        Jwt jwt = buildJwt("new-kc-sub", "buyer@bikeandbids.in", "Aarav Kulkarni", List.of("BUYER"));

        when(userRepository.findByKeycloakSub("new-kc-sub")).thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase("buyer@bikeandbids.in")).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);

        UserProfileResponse profile = authService.getProfile(jwt);

        assertThat(profile.id()).isEqualTo(42L);
        assertThat(profile.keycloakSub()).isEqualTo("new-kc-sub");
        verify(userRepository).save(existing);
    }

    private Jwt buildJwt(String sub, String email, String name, List<String> roles) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject(sub)
                .claim("email", email)
                .claim("name", name)
                .claim("email_verified", true)
                .claim("realm_access", Map.of("roles", roles))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}

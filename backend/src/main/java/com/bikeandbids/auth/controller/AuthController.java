package com.bikeandbids.auth.controller;

import com.bikeandbids.auth.dto.AuthSessionResponse;
import com.bikeandbids.auth.dto.UpdateProfileRequest;
import com.bikeandbids.auth.dto.UserProfileResponse;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.dto.ApiResponse;
import com.bikeandbids.config.SecurityConfig;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final String issuerUri;
    private final String frontendBaseUrl;

    public AuthController(
            AuthService authService,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl
    ) {
        this.authService = authService;
        this.issuerUri = issuerUri;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @GetMapping("/login")
    public void login(
            @RequestParam(name = "returnTo", required = false) String returnTo,
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {
        HttpSession session = request.getSession(true);
        session.removeAttribute(SecurityConfig.SESSION_AUTH_ACTION);
        if (SecurityConfig.isSafeRelativePath(returnTo)) {
            session.setAttribute(SecurityConfig.SESSION_RETURN_TO, returnTo);
        }
        response.sendRedirect("/oauth2/authorization/keycloak");
    }

    @GetMapping("/register")
    public void register(
            @RequestParam(name = "returnTo", required = false) String returnTo,
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {
        HttpSession session = request.getSession(true);
        session.setAttribute(SecurityConfig.SESSION_AUTH_ACTION, "register");
        if (SecurityConfig.isSafeRelativePath(returnTo)) {
            session.setAttribute(SecurityConfig.SESSION_RETURN_TO, returnTo);
        }
        response.sendRedirect("/oauth2/authorization/keycloak");
    }

    @GetMapping("/session")
    public ApiResponse<AuthSessionResponse> session(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return ApiResponse.ok(new AuthSessionResponse(false, null));
        }
        return ApiResponse.ok(new AuthSessionResponse(true, authService.getProfile(authentication)));
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me(Authentication authentication) {
        return ApiResponse.ok(authService.getProfile(authentication));
    }

    @PatchMapping("/me")
    public ApiResponse<UserProfileResponse> updateMe(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ApiResponse.ok("Profile updated", authService.updateProfile(authentication, request));
    }

    @PostMapping("/logout")
    public ApiResponse<Map<String, String>> logout(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String idToken = null;
        if (authentication != null && authentication.getPrincipal() instanceof OidcUser oidcUser) {
            idToken = oidcUser.getIdToken().getTokenValue();
        }

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();

        Cookie clearCookie = new Cookie("JSESSIONID", "");
        clearCookie.setPath("/");
        clearCookie.setMaxAge(0);
        clearCookie.setHttpOnly(true);
        clearCookie.setSecure(request.isSecure());
        response.addCookie(clearCookie);

        String postLogoutUri = URLEncoder.encode(frontendBaseUrl + "/", StandardCharsets.UTF_8);
        StringBuilder logoutUrl = new StringBuilder(issuerUri)
                .append("/protocol/openid-connect/logout?post_logout_redirect_uri=")
                .append(postLogoutUri);
        if (idToken != null) {
            logoutUrl.append("&id_token_hint=")
                    .append(URLEncoder.encode(idToken, StandardCharsets.UTF_8));
        } else {
            logoutUrl.append("&client_id=bike-and-bids-backend");
        }

        return ApiResponse.ok("Signed out", Map.of("logoutUrl", logoutUrl.toString()));
    }
}

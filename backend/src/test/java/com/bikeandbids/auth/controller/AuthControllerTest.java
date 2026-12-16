package com.bikeandbids.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.dto.ApiResponse;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthControllerTest {

    @Test
    void logoutClearsSessionCookieMatchingRequestTransportSecurity() {
        AuthController controller = new AuthController(
                mock(AuthService.class),
                "http://localhost:8180/realms/bike-and-bids",
                "http://localhost:5173"
        );

        MockHttpServletRequest httpsRequest = new MockHttpServletRequest();
        httpsRequest.setSecure(true);
        MockHttpServletResponse httpsResponse = new MockHttpServletResponse();

        ApiResponse<Map<String, String>> result = controller.logout(null, httpsRequest, httpsResponse);

        assertThat(result.success()).isTrue();
        Cookie httpsCookie = httpsResponse.getCookie("JSESSIONID");
        assertThat(httpsCookie).isNotNull();
        assertThat(httpsCookie.getMaxAge()).isZero();
        assertThat(httpsCookie.isHttpOnly()).isTrue();
        assertThat(httpsCookie.getSecure()).isTrue();

        MockHttpServletRequest httpRequest = new MockHttpServletRequest();
        httpRequest.setSecure(false);
        MockHttpServletResponse httpResponse = new MockHttpServletResponse();

        controller.logout(null, httpRequest, httpResponse);

        Cookie httpCookie = httpResponse.getCookie("JSESSIONID");
        assertThat(httpCookie).isNotNull();
        assertThat(httpCookie.isHttpOnly()).isTrue();
        assertThat(httpCookie.getSecure()).isFalse();
    }
}

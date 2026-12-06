package com.depromeet.global.config.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.depromeet.global.util.SpringEnvironmentUtil;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

class WebSecurityConfigTest {

    @Test
    void productionSocialLoginPreflightAcceptsOnlyTheCurrentWebOrigin() throws Exception {
        SpringEnvironmentUtil springEnvironmentUtil = mock(SpringEnvironmentUtil.class);
        when(springEnvironmentUtil.isProdProfile()).thenReturn(true);
        WebSecurityConfig webSecurityConfig =
                new WebSecurityConfig(springEnvironmentUtil, null, null);
        CorsFilter corsFilter = new CorsFilter(webSecurityConfig.corsConfigurationSource());

        MockHttpServletResponse allowed = new MockHttpServletResponse();
        corsFilter.doFilter(preflightRequest("https://tenmm.app"), allowed, new MockFilterChain());

        assertThat(allowed.getStatus()).isEqualTo(200);
        assertThat(allowed.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN))
                .isEqualTo("https://tenmm.app");
        assertThat(allowed.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS))
                .isEqualTo("true");

        MockHttpServletResponse rejected = new MockHttpServletResponse();
        corsFilter.doFilter(
                preflightRequest("https://www.10mm.site"), rejected, new MockFilterChain());

        assertThat(rejected.getStatus()).isEqualTo(403);
        assertThat(rejected.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isNull();
    }

    private MockHttpServletRequest preflightRequest(String origin) {
        MockHttpServletRequest request =
                new MockHttpServletRequest("OPTIONS", "/auth/social-login");
        request.setScheme("https");
        request.setServerName("api.tenmm.app");
        request.setServerPort(443);
        request.setQueryString("provider=kakao");
        request.addHeader(HttpHeaders.ORIGIN, origin);
        request.addHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST");
        request.addHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type");
        return request;
    }
}

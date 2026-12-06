package com.depromeet.global.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.depromeet.domain.auth.application.JwtTokenService;
import com.depromeet.domain.auth.dto.AccessTokenDto;
import com.depromeet.domain.auth.dto.RefreshTokenDto;
import com.depromeet.domain.member.domain.MemberRole;
import com.depromeet.global.util.CookieUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {

    private static final String EXPIRED_ACCESS_TOKEN = "expired-access-token";
    private static final String REFRESH_TOKEN = "refresh-token";
    private static final String REISSUED_ACCESS_TOKEN = "reissued-access-token";

    private JwtTokenService jwtTokenService;
    private JwtAuthenticationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        jwtTokenService = mock(JwtTokenService.class);
        filter = new JwtAuthenticationFilter(jwtTokenService, mock(CookieUtil.class));
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        request.addHeader("Authorization", "Bearer " + EXPIRED_ACCESS_TOKEN);
        given(jwtTokenService.retrieveAccessToken(EXPIRED_ACCESS_TOKEN)).willReturn(null);
        given(jwtTokenService.reissueAccessTokenIfExpired(EXPIRED_ACCESS_TOKEN))
                .willReturn(new AccessTokenDto(1L, MemberRole.USER, REISSUED_ACCESS_TOKEN));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void 헤더_AT가_만료되고_헤더_RT가_유효하면_AT를_재발급해_응답_헤더로_내려준다() throws Exception {
        // given
        request.addHeader("Refresh-Token", "Bearer " + REFRESH_TOKEN);
        given(jwtTokenService.retrieveRefreshToken(REFRESH_TOKEN))
                .willReturn(new RefreshTokenDto(1L, REFRESH_TOKEN, 100L));

        // when
        filter.doFilter(request, response, new MockFilterChain());

        // then
        assertThat(response.getHeader("Authorization"))
                .isEqualTo("Bearer " + REISSUED_ACCESS_TOKEN);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        verify(jwtTokenService, never()).createRefreshTokenDto(1L);
    }

    @Test
    void 헤더_RT의_회원이_AT의_회원과_다르면_재발급하지_않는다() throws Exception {
        // given
        request.addHeader("Refresh-Token", "Bearer " + REFRESH_TOKEN);
        given(jwtTokenService.retrieveRefreshToken(REFRESH_TOKEN))
                .willReturn(new RefreshTokenDto(2L, REFRESH_TOKEN, 100L));

        // when
        filter.doFilter(request, response, new MockFilterChain());

        // then
        assertThat(response.getHeader("Authorization")).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void 헤더_RT가_유효하지_않으면_재발급하지_않는다() throws Exception {
        // given
        request.addHeader("Refresh-Token", "Bearer " + REFRESH_TOKEN);
        given(jwtTokenService.retrieveRefreshToken(anyString())).willReturn(null);

        // when
        filter.doFilter(request, response, new MockFilterChain());

        // then
        assertThat(response.getHeader("Authorization")).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void 헤더_RT가_없으면_재발급하지_않는다() throws Exception {
        // when
        filter.doFilter(request, response, new MockFilterChain());

        // then
        assertThat(response.getHeader("Authorization")).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void 쿠키_RT의_회원이_AT의_회원과_다르면_재발급하지_않는다() throws Exception {
        // given
        MockHttpServletRequest cookieRequest = new MockHttpServletRequest();
        cookieRequest.setCookies(
                new jakarta.servlet.http.Cookie("accessToken", EXPIRED_ACCESS_TOKEN),
                new jakarta.servlet.http.Cookie("refreshToken", REFRESH_TOKEN));
        given(jwtTokenService.retrieveRefreshToken(REFRESH_TOKEN))
                .willReturn(new RefreshTokenDto(2L, REFRESH_TOKEN, 100L));

        // when
        filter.doFilter(cookieRequest, response, new MockFilterChain());

        // then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(jwtTokenService, never()).createRefreshTokenDto(2L);
    }
}

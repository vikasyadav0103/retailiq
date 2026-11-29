package com.innov8labs.retailiq.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {
    private static final UUID USER_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID MERCHANT_A = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
    private static final UUID MERCHANT_B = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");

    private final JwtService jwt = mock(JwtService.class);
    private final MerchantUserRepository users = mock(MerchantUserRepository.class);
    private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, users, refreshTokens);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesActiveUserAndUsesDatabaseRole() throws Exception {
        Claims tokenClaims = claims("owner@example.test", MERCHANT_A, "STALE_ROLE");
        when(jwt.parse("valid")).thenReturn(tokenClaims);
        when(users.findById(USER_ID)).thenReturn(Optional.of(new MerchantUser(
                MERCHANT_A, "owner@example.test", "hash")));
        when(refreshTokens.existsByFamilyIdAndRevokedAtIsNull(any())).thenReturn(true);

        var request = request("/api/v1/merchants/" + MERCHANT_A + "/products");
        request.addHeader("Authorization", "Bearer valid");
        var response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getName()).isEqualTo("owner@example.test");
        assertThat(authentication.getAuthorities()).extracting("authority").containsExactly("ROLE_OWNER");
        assertThat(response.getStatus()).isEqualTo(200);
        verify(chain).doFilter(request, response);
    }

    @Test
    void rejectsCrossMerchantRequestBeforeController() throws Exception {
        Claims tokenClaims = claims("owner@example.test", MERCHANT_A, "OWNER");
        when(jwt.parse("valid")).thenReturn(tokenClaims);
        when(users.findById(USER_ID)).thenReturn(Optional.of(new MerchantUser(
                MERCHANT_A, "owner@example.test", "hash")));
        when(refreshTokens.existsByFamilyIdAndRevokedAtIsNull(any())).thenReturn(true);

        var request = request("/api/v1/merchants/" + MERCHANT_B + "/sales");
        request.addHeader("Authorization", "Bearer valid");
        var response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(403);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsDisabledOrDeletedUser() throws Exception {
        Claims tokenClaims = claims("owner@example.test", MERCHANT_A, "OWNER");
        when(jwt.parse("valid")).thenReturn(tokenClaims);
        when(users.findById(USER_ID)).thenReturn(Optional.empty());

        var request = request("/api/v1/merchants/" + MERCHANT_A + "/sales");
        request.addHeader("Authorization", "Bearer valid");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, mock(FilterChain.class));

        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void rejectsTokenWhenEmailOrMerchantAssignmentChanged() throws Exception {
        Claims tokenClaims = claims("old@example.test", MERCHANT_A, "OWNER");
        when(jwt.parse("valid")).thenReturn(tokenClaims);
        when(users.findById(USER_ID)).thenReturn(Optional.of(new MerchantUser(
                MERCHANT_B, "new@example.test", "hash")));

        var request = request("/api/v1/merchants/" + MERCHANT_A + "/sales");
        request.addHeader("Authorization", "Bearer valid");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, mock(FilterChain.class));

        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void rejectsInvalidToken() throws Exception {
        when(jwt.parse("bad")).thenThrow(new IllegalArgumentException("invalid"));
        var request = request("/api/v1/merchants/" + MERCHANT_A + "/sales");
        request.addHeader("Authorization", "Bearer bad");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, mock(FilterChain.class));

        assertThat(response.getStatus()).isEqualTo(401);
    }

    private MockHttpServletRequest request(String uri) {
        var request = new MockHttpServletRequest();
        request.setRequestURI(uri);
        return request;
    }

    private Claims claims(String email, UUID merchantId, String role) {
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(email);
        when(claims.get("user_id", String.class)).thenReturn(USER_ID.toString());
        when(claims.get("merchant_id", String.class)).thenReturn(merchantId.toString());
        when(claims.get("session_family_id", String.class)).thenReturn("cccccccc-cccc-4ccc-8ccc-cccccccccccc");
        when(claims.get("role", String.class)).thenReturn(role);
        return claims;
    }
}

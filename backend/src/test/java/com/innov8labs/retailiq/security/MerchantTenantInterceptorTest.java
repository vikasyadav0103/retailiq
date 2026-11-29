package com.innov8labs.retailiq.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerMapping;

class MerchantTenantInterceptorTest {
    private static final UUID MERCHANT_A =
            UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
    private static final UUID MERCHANT_B =
            UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allowsRequestForAuthenticatedMerchant() throws Exception {
        authenticate(MERCHANT_A);
        MerchantTenantInterceptor interceptor = interceptor(false, "prod");
        MockHttpServletRequest request = request(MERCHANT_A.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
    }

    @Test
    void rejectsRequestForDifferentMerchant() throws Exception {
        authenticate(MERCHANT_A);
        MerchantTenantInterceptor interceptor = interceptor(false, "prod");
        MockHttpServletRequest request = request(MERCHANT_B.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(request, response, new Object())).isFalse();
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FORBIDDEN);
    }

    @Test
    void rejectsMissingAuthenticatedMerchantIdentity() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user@example.test", null,
                        List.of(new SimpleGrantedAuthority("ROLE_OWNER"))));
        MerchantTenantInterceptor interceptor = interceptor(false, "prod");
        MockHttpServletRequest request = request(MERCHANT_A.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(request, response, new Object())).isFalse();
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
    }

    @Test
    void rejectsMalformedMerchantIdentifier() throws Exception {
        authenticate(MERCHANT_A);
        MerchantTenantInterceptor interceptor = interceptor(false, "prod");
        MockHttpServletRequest request = request("not-a-uuid");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(request, response, new Object())).isFalse();
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    void bypassIsEnabledOnlyWhenTestProfileAndPropertyAreBothSet() throws Exception {
        MerchantTenantInterceptor enabled = interceptor(true, "test");
        MockHttpServletRequest request = request(MERCHANT_B.toString());
        assertThat(enabled.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();

        MerchantTenantInterceptor disabled = interceptor(true, "prod");
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertThat(disabled.preHandle(request(MERCHANT_B.toString()), response, new Object())).isFalse();
        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
    }

    private MerchantTenantInterceptor interceptor(boolean bypass, String profile) {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.profiles.active", profile);
        environment.setActiveProfiles(profile);
        return new MerchantTenantInterceptor(new CurrentMerchantProvider(), environment, bypass);
    }

    private MockHttpServletRequest request(String merchantId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/merchants/" + merchantId + "/sales");
        request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE,
                Map.of("merchantId", merchantId));
        return request;
    }

    private void authenticate(UUID merchantId) {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken("user@example.test", null,
                        List.of(new SimpleGrantedAuthority("ROLE_OWNER")));
        authentication.setDetails(new JwtAuthenticationFilter.AuthenticatedMerchant(
                UUID.fromString("11111111-1111-4111-8111-111111111111"), merchantId));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}

package com.innov8labs.retailiq.security;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Defense-in-depth tenant boundary for every MVC handler exposing {merchantId}.
 */
@Component
public class MerchantTenantInterceptor implements HandlerInterceptor {
    private final CurrentMerchantProvider currentMerchant;
    private final boolean testBypassEnabled;

    public MerchantTenantInterceptor(CurrentMerchantProvider currentMerchant, Environment environment,
            @Value("${retailiq.security.test-bypass:false}") boolean testBypass) {
        this.currentMerchant = currentMerchant;
        this.testBypassEnabled = testBypass
                && Arrays.asList(environment.getActiveProfiles()).contains("test");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // The bypass is confined to the test profile and exists for legacy service/controller fixtures.
        if (testBypassEnabled) {
            return true;
        }

        Object variables = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (!(variables instanceof Map<?, ?> pathVariables)) {
            return true;
        }

        Object merchantValue = pathVariables.get("merchantId");
        if (merchantValue == null) {
            return true;
        }

        try {
            UUID requestedMerchantId = UUID.fromString(merchantValue.toString());
            currentMerchant.requireMerchant(requestedMerchantId);
            return true;
        } catch (org.springframework.security.access.AccessDeniedException ex) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Merchant access denied");
            return false;
        } catch (IllegalArgumentException ex) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid merchant identifier");
            return false;
        } catch (IllegalStateException ex) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authenticated merchant identity is required");
            return false;
        }
    }
}

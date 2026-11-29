package com.innov8labs.retailiq.security;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Resolves the tenant identity from the authenticated principal rather than
 * trusting a merchant identifier supplied by a client.
 */
@Component
public class CurrentMerchantProvider {

    public JwtAuthenticationFilter.AuthenticatedMerchant getRequired() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getDetails() instanceof JwtAuthenticationFilter.AuthenticatedMerchant merchant)) {
            throw new IllegalStateException("An authenticated merchant identity is required");
        }
        return merchant;
    }

    public UUID requireMerchant(UUID requestedMerchantId) {
        JwtAuthenticationFilter.AuthenticatedMerchant current = getRequired();
        if (!current.merchantId().equals(requestedMerchantId)) {
            throw new org.springframework.security.access.AccessDeniedException("Merchant access denied");
        }
        return current.merchantId();
    }
}

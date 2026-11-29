package com.innov8labs.retailiq.security;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    public record AuthenticatedMerchant(UUID userId, UUID merchantId) {}

    private final JwtService jwt;
    private final MerchantUserRepository users;
    private final RefreshTokenRepository refreshTokens;

    public JwtAuthenticationFilter(JwtService jwt, MerchantUserRepository users,
            RefreshTokenRepository refreshTokens) {
        this.jwt = jwt;
        this.users = users;
        this.refreshTokens = refreshTokens;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = jwt.parse(header.substring(7));
                String email = claims.getSubject();
                UUID userId = UUID.fromString(requiredClaim(claims, "user_id"));
                UUID merchantId = UUID.fromString(requiredClaim(claims, "merchant_id"));
                UUID familyId = UUID.fromString(requiredClaim(claims, "session_family_id"));

                MerchantUser user = users.findById(userId)
                        .filter(MerchantUser::isEnabled)
                        .filter(candidate -> candidate.getEmail().equalsIgnoreCase(email))
                        .filter(candidate -> candidate.getMerchantId().equals(merchantId))
                        .orElseThrow(() -> new IllegalArgumentException("Token user is no longer active"));

                if (!refreshTokens.existsByFamilyIdAndRevokedAtIsNull(familyId)) {
                    throw new IllegalArgumentException("Token session has been revoked");
                }

                String[] segments = request.getRequestURI().split("/");
                for (int i = 0; i < segments.length - 1; i++) {
                    if ("merchants".equals(segments[i]) && !merchantId.toString().equals(segments[i + 1])) {
                        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Merchant access denied");
                        return;
                    }
                }

                var authentication = new UsernamePasswordAuthenticationToken(email, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
                authentication.setDetails(new AuthenticatedMerchant(userId, merchantId));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (Exception exception) {
                SecurityContextHolder.clearContext();
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid, expired, or revoked access token");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private String requiredClaim(Claims claims, String name) {
        String value = claims.get(name, String.class);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Required token claim is missing: " + name);
        }
        return value;
    }
}

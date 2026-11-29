package com.innov8labs.retailiq.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfiguration {
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${retailiq.frontend-origin:http://localhost:5173}") String frontendOrigin) {
        CorsConfiguration config = new CorsConfiguration();
        java.util.Set<String> origins = new java.util.LinkedHashSet<>();
        for (String origin : frontendOrigin.split(",")) {
            String trimmed = origin.trim();
            if (!trimmed.isEmpty()) {
                origins.add(trimmed);
            }
        }
        origins.add("http://localhost:5173");
        origins.add("http://127.0.0.1:5173");
        origins.add("http://localhost:5174");
        origins.add("http://127.0.0.1:5174");
        origins.add("http://localhost:3000");
        origins.add("http://127.0.0.1:3000");
        config.setAllowedOrigins(new java.util.ArrayList<>(origins));
        config.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwt, MerchantUserRepository users, RefreshTokenRepository refreshTokens,
            Environment environment,
            @Value("${retailiq.security.test-bypass:false}") boolean testBypass) throws Exception {
        boolean testProfile = java.util.Arrays.asList(environment.getActiveProfiles()).contains("test");
        boolean testBypassEnabled = testProfile && testBypass;

        http.csrf(c -> c.disable())
                .cors(c -> {})
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> {
                    if (testBypassEnabled) {
                        a.anyRequest().permitAll();
                        return;
                    }

                    a.requestMatchers("/", "/index.html", "/assets/**", "/favicon.ico",
                                    "/api/v1/auth/**", "/api/v1/system/health", "/actuator/health/**", "/error")
                            .permitAll()
                            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                            // STAFF can record sales and use read-only business capabilities.
                            .requestMatchers(HttpMethod.POST, "/api/v1/merchants/*/sales")
                            .hasAnyRole("OWNER", "STAFF")

                            // Owner-only write operations.
                            .requestMatchers(HttpMethod.POST,
                                    "/api/v1/merchants/*/products",
                                    "/api/v1/merchants/*/expenses",
                                    "/api/v1/merchants/*/receivables",
                                    "/api/v1/merchants/*/recommendations/refresh",
                                    "/api/v1/merchants/*/recommendations/*/approve",
                                    "/api/v1/merchants/*/recommendations/*/reject",
                                    "/api/v1/merchants/*/recommendations/*/complete",
                                    "/api/v1/merchants/*/payment-reminders/refresh",
                                    "/api/v1/merchants/*/payment-reminders/*/approve",
                                    "/api/v1/merchants/*/payment-reminders/*/reject")
                            .hasRole("OWNER")
                            .requestMatchers(HttpMethod.PUT, "/api/v1/merchants/*/inventory/*")
                            .hasRole("OWNER")
                            .requestMatchers(HttpMethod.PATCH, "/api/v1/merchants/*/payment-reminders/*")
                            .hasRole("OWNER")
                            .anyRequest().authenticated();
                })
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> res.sendError(401, "Authentication required"))
                        .accessDeniedHandler((req, res, ex) -> res.sendError(403, "Access denied")));

        if (!testBypassEnabled) {
            http.addFilterBefore(new JwtAuthenticationFilter(jwt, users, refreshTokens),
                    UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }
}

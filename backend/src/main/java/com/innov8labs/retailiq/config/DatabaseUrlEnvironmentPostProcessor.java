package com.innov8labs.retailiq.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

/**
 * In the prod profile, translates standard libpq PostgreSQL URIs
 * (DATABASE_URL and DATABASE_URL_UNPOOLED) provided by Neon and Render into
 * Spring Boot JDBC and Flyway properties.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "neonDatabaseUrlProperties";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!environment.acceptsProfiles(Profiles.of("prod"))) {
            return;
        }
        Map<String, Object> props = new HashMap<>();

        String explicitSpringUrl = environment.getProperty("SPRING_DATASOURCE_URL");
        String databaseUrl = environment.getProperty("DATABASE_URL");
        if ((explicitSpringUrl == null || explicitSpringUrl.isBlank())
                && databaseUrl != null && !databaseUrl.isBlank()) {
            ParsedJdbc parsed = parsePostgresUri(databaseUrl);
            if (parsed != null) {
                props.put("spring.datasource.url", parsed.jdbcUrl());
                if (parsed.username() != null) {
                    props.put("spring.datasource.username", parsed.username());
                }
                if (parsed.password() != null) {
                    props.put("spring.datasource.password", parsed.password());
                }
            }
        }

        String explicitFlywayUrl = environment.getProperty("SPRING_FLYWAY_URL");
        String unpooledUrl = environment.getProperty("DATABASE_URL_UNPOOLED");
        if ((explicitFlywayUrl == null || explicitFlywayUrl.isBlank())
                && unpooledUrl != null && !unpooledUrl.isBlank()) {
            ParsedJdbc parsed = parsePostgresUri(unpooledUrl);
            if (parsed != null) {
                props.put("spring.flyway.url", parsed.jdbcUrl());
                if (parsed.username() != null) {
                    props.put("spring.flyway.user", parsed.username());
                }
                if (parsed.password() != null) {
                    props.put("spring.flyway.password", parsed.password());
                }
            }
        }

        if (!props.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, props));
        }
    }

    static ParsedJdbc parsePostgresUri(String rawUrl) {
        String trimmed = rawUrl.trim();
        if (trimmed.startsWith("jdbc:postgresql://")) {
            return new ParsedJdbc(trimmed, null, null);
        }
        if (!trimmed.startsWith("postgres://") && !trimmed.startsWith("postgresql://")) {
            return null;
        }
        String normalized = trimmed.startsWith("postgres://")
                ? "postgresql://" + trimmed.substring("postgres://".length())
                : trimmed;
        URI uri = URI.create(normalized);
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            return null;
        }
        int port = uri.getPort();
        String path = uri.getRawPath();
        String query = uri.getRawQuery();

        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(host);
        if (port > 0) {
            jdbc.append(':').append(port);
        }
        if (path != null && !path.isEmpty()) {
            jdbc.append(path);
        }
        if (query != null && !query.isBlank()) {
            jdbc.append('?').append(query);
        }

        String username = null;
        String password = null;
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isEmpty()) {
            int colonIdx = userInfo.indexOf(':');
            if (colonIdx >= 0) {
                username = decode(userInfo.substring(0, colonIdx));
                password = decode(userInfo.substring(colonIdx + 1));
            } else {
                username = decode(userInfo);
            }
        }
        return new ParsedJdbc(jdbc.toString(), username, password);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    record ParsedJdbc(String jdbcUrl, String username, String password) {}
}

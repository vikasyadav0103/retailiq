package com.innov8labs.retailiq.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.env.MockEnvironment;

class DatabaseUrlEnvironmentPostProcessorTest {

    private final DatabaseUrlEnvironmentPostProcessor processor = new DatabaseUrlEnvironmentPostProcessor();

    @Test
    void translatesPooledAndUnpooledNeonUrlsIntoJdbcAndFlywayPropertiesInProd() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "DATABASE_URL", "postgresql://neondb_owner:secret123@ep-pooler.us-east-2.aws.neon.tech/neondb?sslmode=require",
                "DATABASE_URL_UNPOOLED", "postgresql://neondb_owner:secret123@ep-direct.us-east-2.aws.neon.tech/neondb?sslmode=require"
        )));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://ep-pooler.us-east-2.aws.neon.tech/neondb?sslmode=require");
        assertThat(env.getProperty("spring.datasource.username")).isEqualTo("neondb_owner");
        assertThat(env.getProperty("spring.datasource.password")).isEqualTo("secret123");

        assertThat(env.getProperty("spring.flyway.url"))
                .isEqualTo("jdbc:postgresql://ep-direct.us-east-2.aws.neon.tech/neondb?sslmode=require");
        assertThat(env.getProperty("spring.flyway.user")).isEqualTo("neondb_owner");
        assertThat(env.getProperty("spring.flyway.password")).isEqualTo("secret123");
    }

    @Test
    void ignoresDatabaseUrlInDevProfile() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("dev");
        env.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "DATABASE_URL", "postgresql://neondb_owner:secret123@ep-pooler.us-east-2.aws.neon.tech/neondb?sslmode=require"
        )));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url")).isNull();
    }

    @Test
    void respectsExplicitSpringDatasourceUrlOverrideInProd() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        env.getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "SPRING_DATASOURCE_URL", "jdbc:postgresql://localhost:5432/retailiq",
                "DATABASE_URL", "postgresql://neondb_owner:secret123@ep-pooler.us-east-2.aws.neon.tech/neondb?sslmode=require"
        )));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.datasource.url")).isNull();
    }
}

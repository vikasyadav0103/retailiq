package com.innov8labs.retailiq.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.EntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "retailiq.security.test-bypass=false")
@Transactional
class AuthApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;

    @Test
    void registersOwnerAndReturnsSignedAccessToken() throws Exception {
        String email = "owner-" + UUID.randomUUID() + "@example.test";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"businessName":"Auth Test Store","ownerName":"Test Owner","email":"%s",
                     "password":"secure-password-123","currencyCode":"INR"}
                    """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.merchantId").isNotEmpty())
                .andExpect(jsonPath("$.role").value("OWNER"));
    }

    @Test
    void rejectsDuplicateEmailAndInvalidCredentials() throws Exception {
        String email = "duplicate-" + UUID.randomUUID() + "@example.test";
        String payload = """
            {"businessName":"Auth Duplicate Store","ownerName":"Test Owner","email":"%s",
             "password":"secure-password-123","currencyCode":"INR"}
            """.formatted(email);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","password":"incorrect-password"}
                    """.formatted(email)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validatesRegistrationInput() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"businessName":"","ownerName":"Owner","email":"not-an-email",
                     "password":"short","currencyCode":"INR"}
                    """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void staffCanReadSalesButCannotCreateExpenses() throws Exception {
        String email = "staff-" + UUID.randomUUID() + "@example.test";
        String registration = """
            {"businessName":"Staff Test Store","ownerName":"Test Owner","email":"%s",
             "password":"secure-password-123","currencyCode":"INR"}
            """.formatted(email);
        var result = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registration))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode auth = mapper.readTree(result.getResponse().getContentAsString());
        String token = auth.get("accessToken").asText();
        String merchantId = auth.get("merchantId").asText();

        jdbc.update("UPDATE retailiq.merchant_users SET role = 'STAFF' WHERE email = ?", email);
        entityManager.clear();

        mvc.perform(get("/api/v1/merchants/{id}/sales", merchantId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/merchants/{id}/expenses", merchantId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"category":"RENT","description":"Staff restriction test",
                             "amount":100.00,"incurredAt":"2026-11-29T09:00:00Z"}
                            """))
                .andExpect(status().isForbidden());
    }
}

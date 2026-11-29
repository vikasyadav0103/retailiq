package com.innov8labs.retailiq.security;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.UUID;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.EntityManager;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
@TestPropertySource(properties="retailiq.security.test-bypass=false")
class RefreshTokenIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;

    @Test void rotatesRefreshTokenAndRejectsReplayByRevokingFamily() throws Exception {
        JsonNode first=register();
        String oldToken=first.get("refreshToken").asText();
        MvcResult rotated=mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(java.util.Map.of("refreshToken",oldToken))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty()).andReturn();
        String newToken=mapper.readTree(rotated.getResponse().getContentAsString()).get("refreshToken").asText();
        org.junit.jupiter.api.Assertions.assertNotEquals(oldToken,newToken);

        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(java.util.Map.of("refreshToken",oldToken))))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(java.util.Map.of("refreshToken",newToken))))
            .andExpect(status().isUnauthorized());
    }

    @Test void logoutRevokesRefreshTokenFamilyAndExistingAccessToken() throws Exception {
        JsonNode session=register();
        String token=session.get("refreshToken").asText();
        String accessToken=session.get("accessToken").asText();
        String merchantId=session.get("merchantId").asText();
        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(java.util.Map.of("refreshToken",token))))
            .andExpect(status().isNoContent());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                "/api/v1/merchants/{id}", merchantId).header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(java.util.Map.of("refreshToken",token))))
            .andExpect(status().isUnauthorized());
    }

    @Test void rejectsUnknownRefreshToken() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(java.util.Map.of("refreshToken","not-a-real-token"))))
            .andExpect(status().isUnauthorized());
    }

    @Test void disabledUserCannotUseExistingAccessOrRefreshToken() throws Exception {
        JsonNode session=register();
        String accessToken=session.get("accessToken").asText();
        String refreshToken=session.get("refreshToken").asText();
        String merchantId=session.get("merchantId").asText();
        String email=session.get("email").asText();
        jdbc.update("UPDATE retailiq.merchant_users SET enabled = false WHERE email = ?", email);
        entityManager.clear();

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                "/api/v1/merchants/{id}", merchantId).header("Authorization","Bearer "+accessToken))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(java.util.Map.of("refreshToken",refreshToken))))
            .andExpect(status().isUnauthorized());
    }

    private JsonNode register() throws Exception {
        String email="refresh-"+UUID.randomUUID()+"@example.test";
        MvcResult result=mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("""
             {"businessName":"Refresh Test Store","ownerName":"Test Owner","email":"%s","password":"secure-password-123","currencyCode":"INR"}
             """.formatted(email))).andExpect(status().isCreated()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString());
    }
}

package com.innov8labs.retailiq.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties="retailiq.security.test-bypass=false")
@Transactional
class MerchantSecurityIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper mapper;

 @Test void enforcesAuthenticationAndRejectsCrossMerchantAccess() throws Exception {
  String tokenA=register("tenant-a@example.test","Tenant A");
  String tokenB=register("tenant-b@example.test","Tenant B");
  JsonNode accountA=mapper.readTree(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
   .content("""
    {"email":"tenant-a@example.test","password":"secure-password-123"}
    """)).andReturn().getResponse().getContentAsString());
  String merchantA=accountA.get("merchantId").asText();

  mvc.perform(get("/api/v1/merchants/{id}",merchantA))
   .andExpect(status().isUnauthorized());
  mvc.perform(get("/api/v1/merchants/{id}",merchantA).header("Authorization","Bearer "+tokenA))
   .andExpect(status().isOk());
  mvc.perform(get("/api/v1/merchants/{id}",merchantA).header("Authorization","Bearer "+tokenB))
   .andExpect(status().isForbidden());
 }


 @Test void attributesReminderAuditEventsToAuthenticatedMerchantUser() throws Exception {
  String email="audit-"+java.util.UUID.randomUUID()+"@example.test";
  MvcResult registration=mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
   .content("""
    {"businessName":"Audit Store","ownerName":"Audit Owner","email":"%s","password":"secure-password-123","currencyCode":"INR"}
    """.formatted(email))).andExpect(status().isCreated()).andReturn();
  JsonNode account=mapper.readTree(registration.getResponse().getContentAsString());
  String token=account.get("accessToken").asText();
  String merchantId=account.get("merchantId").asText();
  String userId=mapper.readTree(new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]))).get("user_id").asText();
  mvc.perform(post("/api/v1/merchants/{id}/receivables",merchantId).header("Authorization","Bearer "+token)
   .contentType(MediaType.APPLICATION_JSON).content("""
    {"invoiceNumber":"AUDIT-INV-1","customerName":"Audit Customer","amount":1250.00,"dueDate":"%s"}
    """.formatted(LocalDate.now().plusDays(1)))).andExpect(status().isCreated());
  MvcResult drafts=mvc.perform(post("/api/v1/merchants/{id}/payment-reminders/refresh",merchantId)
   .header("Authorization","Bearer "+token)).andExpect(status().isOk()).andReturn();
  String reminderId=mapper.readTree(drafts.getResponse().getContentAsString()).get(0).get("id").asText();
  mvc.perform(get("/api/v1/merchants/{id}/payment-reminders/{reminderId}/history",merchantId,reminderId)
   .header("Authorization","Bearer "+token)).andExpect(status().isOk())
   .andExpect(jsonPath("$[0].actorType").value("MERCHANT_USER"))
   .andExpect(jsonPath("$[0].actorUserId").value(userId));
 }

 private String register(String email,String businessName)throws Exception{
  MvcResult result=mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
   .content("""
    {"businessName":"%s","ownerName":"Test Owner","email":"%s","password":"secure-password-123","currencyCode":"INR"}
    """.formatted(businessName,email)))
   .andExpect(status().isCreated()).andReturn();
  return mapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
 }
}
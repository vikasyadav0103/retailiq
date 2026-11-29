package com.innov8labs.retailiq.api;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.innov8labs.retailiq.inventory.InventoryBalanceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MerchantApiIntegrationTest {
    private static final String API = "/api/v1/merchants/";
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private InventoryBalanceRepository inventory;

    @Test
    void ownerRegistrationCreatesMerchantAndCanBeRetrieved() throws Exception {
        String email = "merchant-registration-" + UUID.randomUUID() + "@example.test";
        MvcResult created = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"businessName":"Integration Store","ownerName":"Test Owner","email":"%s",
                     "password":"secure-password-123","currencyCode":"INR"}
                    """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.merchantId", notNullValue()))
                .andExpect(jsonPath("$.businessName").value("Integration Store"))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andReturn();

        String id = mapper.readTree(created.getResponse().getContentAsString()).get("merchantId").asText();
        mvc.perform(get("/api/v1/merchants/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerName").value("Test Owner"));
    }

    @Test
    void productValidationAndDuplicateSkuAreMappedToExpectedHttpStatuses() throws Exception {
        String merchantId = createMerchant("Product API Store");

        mvc.perform(post(API + merchantId + "/products").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"sku":"SKU-1","name":"Coffee","description":"Ground coffee","unitPrice":12.50}
                    """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("SKU-1"))
                .andExpect(jsonPath("$.unitPrice").value(12.50));

        mvc.perform(post(API + merchantId + "/products").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"sku":"sku-1","name":"Duplicate","unitPrice":10.00}
                    """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mvc.perform(post(API + merchantId + "/products").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"sku":"","name":"Invalid","unitPrice":-1}
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void saleEndpointCalculatesTotalAndDeductsInventory() throws Exception {
        String merchantId = createMerchant("Sales API Store");
        String productId = createProduct(merchantId, "RICE-1", "Rice", "125.00");
        mvc.perform(put(API + merchantId + "/inventory/" + productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"quantityOnHand":10.000,"reorderLevel":2.000}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityOnHand").value(10.000));

        mvc.perform(post(API + merchantId + "/sales").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"saleReference":"SALE-100","soldAt":"2026-11-28T10:00:00Z",
                     "items":[{"productId":"%s","quantity":2.000}]}
                    """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saleReference").value("SALE-100"))
                .andExpect(jsonPath("$.totalAmount").value(250.00))
                .andExpect(jsonPath("$.currencyCode").value("INR"));

        mvc.perform(get(API + merchantId + "/inventory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quantityOnHand").value(8.000));

        mvc.perform(post(API + merchantId + "/sales").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"saleReference":"SALE-101","soldAt":"2026-11-28T10:00:00Z",
                     "items":[{"productId":"%s","quantity":99.000}]}
                    """.formatted(productId)))
                .andExpect(status().isConflict());
    }

    @Test
    void expenseReceivableAndDashboardEndpointsExposePersistedFacts() throws Exception {
        String merchantId = createMerchant("Finance API Store");

        mvc.perform(post(API + merchantId + "/expenses").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"category":"RENT","description":"Monthly rent","amount":300.00,"incurredAt":"2026-11-28T09:00:00Z"}
                    """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(300.00))
                .andExpect(jsonPath("$.currencyCode").value("INR"));

        mvc.perform(post(API + merchantId + "/receivables").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"invoiceNumber":"INV-API-1","customerName":"Synthetic Customer","amount":700.00,"dueDate":"2026-12-10"}
                    """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.outstandingAmount").value(700.00))
                .andExpect(jsonPath("$.status").value("OPEN"));

        mvc.perform(get(API + merchantId + "/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recordedSales").value(0))
                .andExpect(jsonPath("$.recordedExpenses").value(300.00))
                .andExpect(jsonPath("$.recordedNet").value(-300.00))
                .andExpect(jsonPath("$.outstandingReceivables").value(700.00))
                .andExpect(jsonPath("$.expenseCount").value(1))
                .andExpect(jsonPath("$.openReceivablesCount").value(1));
    }

    @Test
    void merchantBoundariesAndUnknownResourcesReturnNotFound() throws Exception {
        String ownerId = createMerchant("Owner API Store");
        String otherId = createMerchant("Other API Store");
        String productId = createProduct(ownerId, "OWNER-SKU", "Owner Product", "20.00");

        mvc.perform(get(API + otherId + "/products"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mvc.perform(put(API + otherId + "/inventory/" + productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"quantityOnHand":5.000,"reorderLevel":1.000}
                    """))
                .andExpect(status().isNotFound());

        mvc.perform(get(API + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private String createMerchant(String businessName) throws Exception {
        String email = "fixture-" + UUID.randomUUID() + "@example.test";
        MvcResult result = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.createObjectNode().put("businessName", businessName)
                        .put("ownerName", "Integration Test").put("email", email)
                        .put("password", "secure-password-123").put("currencyCode", "INR").toString()))
                .andExpect(status().isCreated()).andReturn();
        JsonNode json = mapper.readTree(result.getResponse().getContentAsString());
        return json.get("merchantId").asText();
    }

    private String createProduct(String merchantId, String sku, String name, String price) throws Exception {
        MvcResult result = mvc.perform(post(API + merchantId + "/products").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.createObjectNode().put("sku", sku).put("name", name)
                        .put("unitPrice", new BigDecimal(price)).toString()))
                .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}

package com.innov8labs.retailiq.copilot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CopilotContextServiceTest {
    @Autowired CopilotContextService context;
    @Autowired MerchantRepository merchants;
    @Autowired LlmProvider provider;

    @Test
    void buildsVerifiedMerchantFactsAndExplicitSafetyGuardrails() {
        Merchant merchant = merchants.saveAndFlush(new Merchant("Copilot Context Store", "Owner", "INR"));
        CopilotContext result = context.build(merchant.getId());

        assertThat(result.merchantId()).isEqualTo(merchant.getId());
        assertThat(result.currencyCode()).isEqualTo("INR");
        assertThat(result.facts()).extracting(CopilotContext.Fact::key)
                .contains("recorded_sales_all_time", "recorded_net_all_time",
                        "outstanding_receivables", "average_daily_sales_30d",
                        "products_recommended_for_reorder");
        assertThat(result.guardrails()).anyMatch(x -> x.contains("untrusted data"));
        assertThat(result.guardrails()).anyMatch(x -> x.contains("Never describe recorded net"));
        assertThat(result.availability()).isEqualTo("LLM_NOT_CONFIGURED");
    }

    @Test
    void llmProviderFailsClosedUntilConfigured() {
        LlmProvider.ProviderResponse response = provider.generate(
                new LlmProvider.ProviderRequest("safe instructions", "hello", java.util.List.of()));
        assertThat(response.available()).isFalse();
        assertThat(response.content()).isNull();
    }

    @Test
    void rejectsUnknownMerchant() {
        assertThatThrownBy(() -> context.build(UUID.randomUUID()))
                .isInstanceOf(CopilotContextService.MerchantNotFoundException.class);
    }
}

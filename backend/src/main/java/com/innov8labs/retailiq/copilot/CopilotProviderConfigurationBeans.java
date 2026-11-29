package com.innov8labs.retailiq.copilot;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(CopilotProviderConfiguration.class)
public class CopilotProviderConfigurationBeans {
    @Bean
    @ConditionalOnProperty(prefix = "retailiq.copilot", name = "provider", havingValue = "gemini")
    LlmProvider geminiProvider(RestClient.Builder builder, CopilotProviderConfiguration config) {
        if (config.apiKey() == null || config.apiKey().isBlank()) {
            return new DisabledLlmProvider();
        }
        return new GeminiLlmProvider(builder, config);
    }

    @Bean
    @ConditionalOnProperty(prefix = "retailiq.copilot", name = "provider", havingValue = "openai")
    LlmProvider openAiResponsesProvider(RestClient.Builder builder, CopilotProviderConfiguration config) {
        return new OpenAiResponsesLlmProvider(builder, config);
    }

    @Bean
    @ConditionalOnMissingBean(LlmProvider.class)
    LlmProvider disabledLlmProvider() {
        return new DisabledLlmProvider();
    }
}

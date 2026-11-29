package com.innov8labs.retailiq.copilot;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "retailiq.copilot")
public record CopilotProviderConfiguration(
        String provider,
        String apiKey,
        String baseUrl,
        String model,
        Duration timeout,
        int maxOutputTokens) {
    public CopilotProviderConfiguration {
        provider = provider == null ? "disabled" : provider;
        baseUrl = baseUrl == null || baseUrl.isBlank() ? "https://api.openai.com/v1" : baseUrl;
        model = model == null || model.isBlank() ? "gpt-6.2-astra" : model;
        timeout = timeout == null ? Duration.ofSeconds(25) : timeout;
        maxOutputTokens = maxOutputTokens <= 0 ? 700 : maxOutputTokens;
    }
}

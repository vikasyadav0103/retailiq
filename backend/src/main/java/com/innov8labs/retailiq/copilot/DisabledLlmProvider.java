package com.innov8labs.retailiq.copilot;

/** Safe default when no external model provider has been configured. */
public class DisabledLlmProvider implements LlmProvider {
    @Override
    public ProviderResponse generate(ProviderRequest request) {
        return new ProviderResponse(false, "none", null, "No LLM provider is configured.");
    }
}

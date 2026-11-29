package com.innov8labs.retailiq.copilot;

import java.util.List;

public interface LlmProvider {
    ProviderResponse generate(ProviderRequest request);

    record ProviderRequest(String systemInstructions, String userMessage,
            List<CopilotContext.Fact> verifiedFacts) {}
    record ProviderResponse(boolean available, String provider, String content, String reason) {}
}

package com.innov8labs.retailiq.copilot;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CopilotContext(
        UUID merchantId,
        String currencyCode,
        Instant generatedAt,
        List<Fact> facts,
        List<String> guardrails,
        String availability) {
    public record Fact(String key, String value, String source, String interpretation) {}
}

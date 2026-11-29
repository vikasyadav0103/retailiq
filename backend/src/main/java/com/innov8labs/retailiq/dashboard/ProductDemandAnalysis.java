package com.innov8labs.retailiq.dashboard;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProductDemandAnalysis(
        UUID merchantId,
        LocalDate generatedOn,
        int historicalWindowDays,
        int planningBufferDays,
        List<ProductDemandRecommendation> products,
        List<String> assumptions,
        List<String> limitations) {}

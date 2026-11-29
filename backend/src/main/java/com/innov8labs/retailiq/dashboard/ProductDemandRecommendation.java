package com.innov8labs.retailiq.dashboard;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductDemandRecommendation(
        UUID productId,
        String sku,
        String productName,
        BigDecimal quantityOnHand,
        BigDecimal reorderLevel,
        BigDecimal unitsSoldInWindow,
        BigDecimal averageDailyDemand,
        BigDecimal estimatedDaysOfStock,
        BigDecimal suggestedReorderQuantity,
        String recommendation,
        String explanation) {}

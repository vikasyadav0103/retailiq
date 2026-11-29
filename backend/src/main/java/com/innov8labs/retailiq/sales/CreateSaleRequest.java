package com.innov8labs.retailiq.sales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateSaleRequest(String saleReference, Instant soldAt, List<SaleLineRequest> items) {
    public record SaleLineRequest(UUID productId, BigDecimal quantity) {}
}

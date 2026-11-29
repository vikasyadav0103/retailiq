package com.innov8labs.retailiq.dashboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.Product;
import com.innov8labs.retailiq.catalog.ProductRepository;
import com.innov8labs.retailiq.inventory.InventoryBalance;
import com.innov8labs.retailiq.inventory.InventoryBalanceRepository;
import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import com.innov8labs.retailiq.sales.SaleItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductDemandService {
    static final int HISTORICAL_WINDOW_DAYS = 30;
    static final int PLANNING_BUFFER_DAYS = 7;
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal SEVEN = BigDecimal.valueOf(PLANNING_BUFFER_DAYS);

    private final MerchantRepository merchants;
    private final ProductRepository products;
    private final InventoryBalanceRepository inventory;
    private final SaleItemRepository saleItems;
    private final Clock clock;

    public ProductDemandService(MerchantRepository merchants, ProductRepository products,
            InventoryBalanceRepository inventory, SaleItemRepository saleItems, Clock clock) {
        this.merchants = merchants;
        this.products = products;
        this.inventory = inventory;
        this.saleItems = saleItems;
        this.clock = clock;
    }

    public ProductDemandAnalysis analyze(UUID merchantId) {
        if (merchantId == null) throw new IllegalArgumentException("Merchant id is required");
        merchants.findById(merchantId).orElseThrow(() -> new MerchantNotFoundException(merchantId));

        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        Instant from = today.minusDays(HISTORICAL_WINDOW_DAYS).atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant to = today.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        Map<UUID, BigDecimal> demand = new HashMap<>();
        for (SaleItemRepository.ProductDemandAggregate row : saleItems.aggregateDemand(merchantId, from, to)) {
            demand.put(row.getProductId(), row.getUnitsSold() == null ? ZERO : row.getUnitsSold());
        }

        Map<UUID, InventoryBalance> stockByProduct = new HashMap<>();
        for (InventoryBalance balance : inventory.findAllByProductMerchantId(merchantId)) {
            stockByProduct.put(balance.getProduct().getId(), balance);
        }

        List<ProductDemandRecommendation> results = new ArrayList<>();
        for (Product product : products.findAllByMerchantIdOrderByNameAsc(merchantId)) {
            if (!product.isActive()) continue;
            InventoryBalance stock = stockByProduct.get(product.getId());
            BigDecimal onHand = stock == null ? ZERO : stock.getQuantityOnHand();
            BigDecimal reorderLevel = stock == null ? ZERO : stock.getReorderLevel();
            BigDecimal sold = demand.getOrDefault(product.getId(), ZERO);
            BigDecimal dailyDemand = sold.divide(BigDecimal.valueOf(HISTORICAL_WINDOW_DAYS), 3, RoundingMode.HALF_UP);
            BigDecimal daysOfStock = dailyDemand.signum() == 0 ? null
                    : onHand.divide(dailyDemand, 1, RoundingMode.HALF_UP);
            BigDecimal targetStock = dailyDemand.multiply(SEVEN).max(reorderLevel);
            BigDecimal reorderQuantity = targetStock.subtract(onHand).max(ZERO).setScale(3, RoundingMode.HALF_UP);

            String recommendation;
            String explanation;
            if (onHand.compareTo(reorderLevel) <= 0) {
                recommendation = "REORDER";
                explanation = "On-hand quantity is at or below the merchant-defined reorder level.";
            } else if (daysOfStock != null && daysOfStock.compareTo(SEVEN) <= 0) {
                recommendation = "REORDER";
                explanation = "At the observed sales velocity, current stock covers seven days or less.";
            } else if (dailyDemand.signum() == 0) {
                recommendation = "NO_DEMAND_SIGNAL";
                explanation = "No units were sold in the historical window; demand-based stock coverage cannot be estimated.";
            } else {
                recommendation = "HEALTHY";
                explanation = "Current stock is above the reorder level and estimated coverage exceeds seven days.";
            }

            results.add(new ProductDemandRecommendation(product.getId(), product.getSku(), product.getName(),
                    onHand, reorderLevel, sold, dailyDemand, daysOfStock, reorderQuantity,
                    recommendation, explanation));
        }

        return new ProductDemandAnalysis(merchantId, today, HISTORICAL_WINDOW_DAYS, PLANNING_BUFFER_DAYS,
                List.copyOf(results),
                List.of(
                    "Demand is calculated from sale-item quantities recorded in the previous 30 complete UTC calendar days.",
                    "Average daily demand = units sold divided by 30, including zero-sales days.",
                    "Suggested target stock is the greater of the merchant reorder level and seven days of average demand.",
                    "Suggested reorder quantity is target stock minus current on-hand quantity, floored at zero."
                ),
                List.of(
                    "The seven-day buffer is a planning assumption, not a supplier lead-time measurement.",
                    "The model does not account for purchase orders, supplier constraints, seasonality, promotions, returns or stock adjustments.",
                    "Products without an inventory balance are treated as having zero on-hand quantity and zero reorder level.",
                    "Sparse sales history can understate future demand; recommendations are advisory and require merchant review."
                ));
    }

    public static class MerchantNotFoundException extends RuntimeException {
        public MerchantNotFoundException(UUID id) { super("Merchant not found: " + id); }
    }
}

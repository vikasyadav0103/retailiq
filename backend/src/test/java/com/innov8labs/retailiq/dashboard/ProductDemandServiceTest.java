package com.innov8labs.retailiq.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.Product;
import com.innov8labs.retailiq.catalog.ProductRepository;
import com.innov8labs.retailiq.inventory.InventoryBalance;
import com.innov8labs.retailiq.inventory.InventoryBalanceRepository;
import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import com.innov8labs.retailiq.sales.Sale;
import com.innov8labs.retailiq.sales.SaleItem;
import com.innov8labs.retailiq.sales.SaleItemRepository;
import com.innov8labs.retailiq.sales.SaleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ProductDemandServiceTest {
    @Autowired ProductDemandService demand;
    @Autowired MerchantRepository merchants;
    @Autowired ProductRepository products;
    @Autowired InventoryBalanceRepository inventory;
    @Autowired SaleRepository sales;
    @Autowired SaleItemRepository saleItems;

    @Test
    void calculatesDemandCoverageAndReorderQuantityFromMerchantSales() {
        Merchant merchant = merchants.saveAndFlush(new Merchant("Demand Store", "Owner", "INR"));
        Merchant other = merchants.saveAndFlush(new Merchant("Other Demand Store", "Owner", "INR"));
        Product fast = products.saveAndFlush(new Product(merchant, "FAST-1", "Fast mover", new BigDecimal("10")));
        Product slow = products.saveAndFlush(new Product(merchant, "SLOW-1", "Slow mover", new BigDecimal("10")));
        Product otherProduct = products.saveAndFlush(new Product(other, "OTHER-1", "Other item", new BigDecimal("10")));
        inventory.saveAndFlush(new InventoryBalance(fast, new BigDecimal("5"), new BigDecimal("10")));
        inventory.saveAndFlush(new InventoryBalance(slow, new BigDecimal("100"), new BigDecimal("5")));
        inventory.saveAndFlush(new InventoryBalance(otherProduct, BigDecimal.ZERO, BigDecimal.ZERO));

        LocalDate today = LocalDate.now(Clock.systemUTC());
        Instant recent = today.minusDays(1).atTime(10, 0).toInstant(ZoneOffset.UTC);
        Instant outside = today.minusDays(31).atTime(10, 0).toInstant(ZoneOffset.UTC);
        Sale sale = sales.saveAndFlush(new Sale(merchant, "D-SALE-1", recent, new BigDecimal("100"), "INR"));
        saleItems.saveAndFlush(new SaleItem(sale, fast, new BigDecimal("30"), BigDecimal.TEN, new BigDecimal("300")));
        saleItems.saveAndFlush(new SaleItem(sale, slow, new BigDecimal("3"), BigDecimal.TEN, new BigDecimal("30")));
        Sale oldSale = sales.saveAndFlush(new Sale(merchant, "D-SALE-OLD", outside, new BigDecimal("900"), "INR"));
        saleItems.saveAndFlush(new SaleItem(oldSale, fast, new BigDecimal("900"), BigDecimal.ONE, new BigDecimal("900")));
        Sale otherSale = sales.saveAndFlush(new Sale(other, "D-SALE-OTHER", recent, new BigDecimal("500"), "INR"));
        saleItems.saveAndFlush(new SaleItem(otherSale, otherProduct, new BigDecimal("500"), BigDecimal.ONE, new BigDecimal("500")));

        ProductDemandAnalysis result = demand.analyze(merchant.getId());
        assertThat(result.products()).hasSize(2);
        ProductDemandRecommendation fastResult = result.products().stream()
                .filter(p -> p.productId().equals(fast.getId())).findFirst().orElseThrow();
        assertThat(fastResult.unitsSoldInWindow()).isEqualByComparingTo("30");
        assertThat(fastResult.averageDailyDemand()).isEqualByComparingTo("1.000");
        assertThat(fastResult.estimatedDaysOfStock()).isEqualByComparingTo("5.0");
        assertThat(fastResult.recommendation()).isEqualTo("REORDER");
        assertThat(fastResult.suggestedReorderQuantity()).isEqualByComparingTo("5.000");

        ProductDemandRecommendation slowResult = result.products().stream()
                .filter(p -> p.productId().equals(slow.getId())).findFirst().orElseThrow();
        assertThat(slowResult.recommendation()).isEqualTo("HEALTHY");
        assertThat(slowResult.suggestedReorderQuantity()).isEqualByComparingTo("0.000");
    }

    @Test
    void marksNoDemandAndTreatsMissingInventoryAsZeroStock() {
        Merchant merchant = merchants.saveAndFlush(new Merchant("No Demand Store", "Owner", "INR"));
        Product product = products.saveAndFlush(new Product(merchant, "NONE-1", "No demand", BigDecimal.TEN));
        ProductDemandRecommendation result = demand.analyze(merchant.getId()).products().get(0);
        assertThat(result.quantityOnHand()).isEqualByComparingTo("0");
        assertThat(result.recommendation()).isEqualTo("REORDER");
        assertThat(result.estimatedDaysOfStock()).isNull();
        assertThat(result.suggestedReorderQuantity()).isEqualByComparingTo("0.000");
    }

    @Test
    void rejectsUnknownMerchant() {
        assertThatThrownBy(() -> demand.analyze(UUID.randomUUID()))
                .isInstanceOf(ProductDemandService.MerchantNotFoundException.class);
    }
}

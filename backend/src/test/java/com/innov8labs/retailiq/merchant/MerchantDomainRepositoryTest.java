package com.innov8labs.retailiq.merchant;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.innov8labs.retailiq.catalog.Product;
import com.innov8labs.retailiq.catalog.ProductRepository;
import com.innov8labs.retailiq.expenses.Expense;
import com.innov8labs.retailiq.expenses.ExpenseRepository;
import com.innov8labs.retailiq.inventory.InventoryBalance;
import com.innov8labs.retailiq.inventory.InventoryBalanceRepository;
import com.innov8labs.retailiq.receivables.Receivable;
import com.innov8labs.retailiq.receivables.ReceivableRepository;
import com.innov8labs.retailiq.sales.Sale;
import com.innov8labs.retailiq.sales.SaleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class MerchantDomainRepositoryTest {
    @Autowired private MerchantRepository merchantRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private InventoryBalanceRepository inventoryRepository;
    @Autowired private SaleRepository saleRepository;
    @Autowired private ExpenseRepository expenseRepository;
    @Autowired private ReceivableRepository receivableRepository;

    @Test
    void productsAreScopedToTheirMerchant() {
        Merchant firstMerchant = merchantRepository.saveAndFlush(new Merchant("Mumbai Grocery", "Asha", "INR"));
        Merchant secondMerchant = merchantRepository.saveAndFlush(new Merchant("Pune Grocery", "Ravi", "INR"));

        productRepository.saveAndFlush(new Product(firstMerchant, "RICE-001", "Basmati Rice", new BigDecimal("125.5000")));
        productRepository.saveAndFlush(new Product(secondMerchant, "RICE-001", "Basmati Rice", new BigDecimal("129.0000")));

        List<Product> firstMerchantProducts = productRepository.findAllByMerchantIdOrderByNameAsc(firstMerchant.getId());

        assertThat(firstMerchantProducts).hasSize(1);
        assertThat(firstMerchantProducts.get(0).getSku()).isEqualTo("RICE-001");
        assertThat(productRepository.findAllByMerchantIdOrderByNameAsc(secondMerchant.getId())).hasSize(1);
        assertThat(productRepository.existsByMerchantIdAndSkuIgnoreCase(firstMerchant.getId(), "rice-001")).isTrue();
    }

    @Test
    void productLookupCannotCrossMerchantBoundary() {
        Merchant owner = merchantRepository.saveAndFlush(new Merchant("Owner Store", "Owner", "INR"));
        Merchant other = merchantRepository.saveAndFlush(new Merchant("Other Store", "Other", "INR"));
        Product product = productRepository.saveAndFlush(new Product(owner, "SKU-1", "Tea", new BigDecimal("40.0000")));

        assertThat(productRepository.findByIdAndMerchantId(product.getId(), owner.getId())).isPresent();
        assertThat(productRepository.findByIdAndMerchantId(product.getId(), other.getId())).isEmpty();
    }

    @Test
    void inventoryLookupIsScopedThroughProductMerchant() {
        Merchant owner = merchantRepository.saveAndFlush(new Merchant("Owner Store", "Owner", "INR"));
        Merchant other = merchantRepository.saveAndFlush(new Merchant("Other Store", "Other", "INR"));
        Product product = productRepository.saveAndFlush(new Product(owner, "SKU-2", "Tea", new BigDecimal("40.0000")));
        inventoryRepository.saveAndFlush(new InventoryBalance(product, new BigDecimal("12.000"), new BigDecimal("3.000")));

        assertThat(inventoryRepository.findByProductIdAndProductMerchantId(product.getId(), owner.getId())).isPresent();
        assertThat(inventoryRepository.findByProductIdAndProductMerchantId(product.getId(), other.getId())).isEmpty();
        assertThat(inventoryRepository.findAllByProductMerchantId(owner.getId())).hasSize(1);
    }

    @Test
    void salesExpensesAndReceivablesAreMerchantScoped() {
        Merchant owner = merchantRepository.saveAndFlush(new Merchant("Owner Store", "Owner", "INR"));
        Merchant other = merchantRepository.saveAndFlush(new Merchant("Other Store", "Other", "INR"));
        Instant now = Instant.parse("2026-11-28T10:00:00Z");

        saleRepository.saveAndFlush(new Sale(owner, "SALE-1", now, new BigDecimal("250.0000"), "INR"));
        expenseRepository.saveAndFlush(new Expense(owner, "RENT", new BigDecimal("100.0000"), "INR", now));
        receivableRepository.saveAndFlush(new Receivable(owner, "INV-1", new BigDecimal("500.0000"),
                new BigDecimal("300.0000"), "INR", LocalDate.of(2026, 12, 15)));

        assertThat(saleRepository.findAllByMerchantIdOrderBySoldAtDesc(owner.getId())).hasSize(1);
        assertThat(saleRepository.findAllByMerchantIdOrderBySoldAtDesc(other.getId())).isEmpty();
        assertThat(expenseRepository.findAllByMerchantIdOrderByIncurredAtDesc(owner.getId())).hasSize(1);
        assertThat(expenseRepository.findAllByMerchantIdOrderByIncurredAtDesc(other.getId())).isEmpty();
        assertThat(receivableRepository.findAllByMerchantIdOrderByDueDateAsc(owner.getId())).hasSize(1);
        assertThat(receivableRepository.findAllByMerchantIdOrderByDueDateAsc(other.getId())).isEmpty();
    }
}

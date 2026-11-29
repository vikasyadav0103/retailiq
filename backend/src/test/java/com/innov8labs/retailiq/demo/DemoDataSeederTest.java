package com.innov8labs.retailiq.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.innov8labs.retailiq.catalog.ProductRepository;
import com.innov8labs.retailiq.expenses.ExpenseRepository;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import com.innov8labs.retailiq.receivables.ReceivableRepository;
import com.innov8labs.retailiq.sales.SaleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("demo")
class DemoDataSeederTest {
    @Autowired private DemoDataSeeder seeder;
    @Autowired private MerchantRepository merchants;
    @Autowired private ProductRepository products;
    @Autowired private SaleRepository sales;
    @Autowired private ExpenseRepository expenses;
    @Autowired private ReceivableRepository receivables;

    @Test
    void seedsSyntheticMerchantDataAndIsIdempotent() throws Exception {
        var merchant = merchants.findAll().stream()
                .filter(m -> m.getBusinessName().equals("RetailIQ Demo Store"))
                .findFirst().orElseThrow();

        assertThat(products.findAllByMerchantIdOrderByNameAsc(merchant.getId())).hasSize(6);
        assertThat(sales.findAllByMerchantIdOrderBySoldAtDesc(merchant.getId())).hasSize(13);
        assertThat(expenses.findAllByMerchantIdOrderByIncurredAtDesc(merchant.getId())).hasSize(6);
        assertThat(receivables.findAllByMerchantIdOrderByDueDateAsc(merchant.getId())).hasSize(3);

        seeder.run(new DefaultApplicationArguments(new String[0]));

        assertThat(merchants.findAll().stream().filter(m -> m.getBusinessName().equals("RetailIQ Demo Store"))).hasSize(1);
        assertThat(sales.findAllByMerchantIdOrderBySoldAtDesc(merchant.getId())).hasSize(13);
    }
}

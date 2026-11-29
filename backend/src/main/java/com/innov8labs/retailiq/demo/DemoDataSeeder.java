package com.innov8labs.retailiq.demo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import com.innov8labs.retailiq.catalog.CreateProductRequest;
import com.innov8labs.retailiq.catalog.Product;
import com.innov8labs.retailiq.catalog.ProductService;
import com.innov8labs.retailiq.expenses.CreateExpenseRequest;
import com.innov8labs.retailiq.expenses.ExpenseService;
import com.innov8labs.retailiq.inventory.InventoryService;
import com.innov8labs.retailiq.inventory.UpdateInventoryRequest;
import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import com.innov8labs.retailiq.receivables.CreateReceivableRequest;
import com.innov8labs.retailiq.receivables.ReceivableService;
import com.innov8labs.retailiq.sales.CreateSaleRequest;
import com.innov8labs.retailiq.sales.SaleService;
import com.innov8labs.retailiq.security.MerchantUser;
import com.innov8labs.retailiq.security.MerchantUserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"demo", "dev"})
public class DemoDataSeeder implements ApplicationRunner {
    private static final String DEMO_BUSINESS = "RetailIQ Demo Store";
    private static final String DEMO_EMAIL = "demo@retailiq.local";
    private static final String DEMO_PASSWORD = "DemoPassword123!";
    private final MerchantRepository merchants;
    private final MerchantUserRepository users;
    private final PasswordEncoder passwords;
    private final ProductService products;
    private final InventoryService inventory;
    private final SaleService sales;
    private final ExpenseService expenses;
    private final ReceivableService receivables;

    public DemoDataSeeder(MerchantRepository merchants, MerchantUserRepository users, PasswordEncoder passwords,
            ProductService products, InventoryService inventory,
            SaleService sales, ExpenseService expenses, ReceivableService receivables) {
        this.merchants = merchants;
        this.users = users;
        this.passwords = passwords;
        this.products = products;
        this.inventory = inventory;
        this.sales = sales;
        this.expenses = expenses;
        this.receivables = receivables;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Merchant merchant = merchants.findAll().stream()
                .filter(m -> DEMO_BUSINESS.equals(m.getBusinessName()))
                .findFirst()
                .orElse(null);

        if (merchant == null) {
            merchant = merchants.saveAndFlush(new Merchant(DEMO_BUSINESS, "Demo Merchant", "INR"));
            merchant.setEmail(DEMO_EMAIL);
            seedDemoRecords(merchant);
        }

        if (!users.existsByEmailIgnoreCase(DEMO_EMAIL)) {
            users.save(new MerchantUser(merchant.getId(), DEMO_EMAIL, passwords.encode(DEMO_PASSWORD)));
        }
    }

    private void seedDemoRecords(Merchant merchant) {
        List<Product> catalogue = new ArrayList<>();
        catalogue.add(products.create(merchant.getId(), new CreateProductRequest("RICE-001", "Basmati Rice 5kg", "Premium long-grain rice", new BigDecimal("650.00"))));
        catalogue.add(products.create(merchant.getId(), new CreateProductRequest("OIL-001", "Sunflower Oil 1L", "Refined cooking oil", new BigDecimal("145.00"))));
        catalogue.add(products.create(merchant.getId(), new CreateProductRequest("TEA-001", "Assam Tea 500g", "Strong leaf tea", new BigDecimal("220.00"))));
        catalogue.add(products.create(merchant.getId(), new CreateProductRequest("SUGAR-001", "Sugar 1kg", "Packaged white sugar", new BigDecimal("48.00"))));
        catalogue.add(products.create(merchant.getId(), new CreateProductRequest("SOAP-001", "Bath Soap Pack", "Pack of four", new BigDecimal("120.00"))));
        catalogue.add(products.create(merchant.getId(), new CreateProductRequest("DAL-001", "Toor Dal 1kg", "Premium pulses", new BigDecimal("185.00"))));

        for (Product product : catalogue) {
            inventory.upsert(merchant.getId(), product.getId(),
                    new UpdateInventoryRequest(new BigDecimal("24.000"), new BigDecimal("5.000")));
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant now = Instant.now();
        for (int day = 13; day >= 1; day--) {
            Product product = catalogue.get((13 - day) % catalogue.size());
            BigDecimal quantity = BigDecimal.valueOf((day % 3) + 1L);
            sales.create(merchant.getId(), new CreateSaleRequest(
                    "DEMO-SALE-" + today.minusDays(day), now.minusSeconds(day * 86400L),
                    List.of(new CreateSaleRequest.SaleLineRequest(product.getId(), quantity))));
        }

        String[] categories = {"RENT", "UTILITIES", "SUPPLIES", "DELIVERY", "MARKETING", "MAINTENANCE"};
        String[] amounts = {"18000", "2450", "3200", "1250", "2100", "900"};
        for (int i = 0; i < categories.length; i++) {
            expenses.create(merchant.getId(), new CreateExpenseRequest(categories[i],
                    "Synthetic demo " + categories[i].toLowerCase() + " expense",
                    new BigDecimal(amounts[i]), now.minusSeconds((i + 1L) * 86400L)));
        }

        receivables.create(merchant.getId(), new CreateReceivableRequest("DEMO-INV-1001", "Aarav Retail",
                new BigDecimal("12500"), today.plusDays(3)));
        receivables.create(merchant.getId(), new CreateReceivableRequest("DEMO-INV-1002", "City Corner Shop",
                new BigDecimal("8400"), today.plusDays(7)));
        receivables.create(merchant.getId(), new CreateReceivableRequest("DEMO-INV-1003", "Mehta Stores",
                new BigDecimal("5600"), today.minusDays(2)));

        // Leave two products at or below their reorder thresholds for the inventory demo.
        inventory.upsert(merchant.getId(), catalogue.get(0).getId(),
                new UpdateInventoryRequest(new BigDecimal("3.000"), new BigDecimal("5.000")));
        inventory.upsert(merchant.getId(), catalogue.get(3).getId(),
                new UpdateInventoryRequest(new BigDecimal("0.000"), new BigDecimal("8.000")));
    }
}

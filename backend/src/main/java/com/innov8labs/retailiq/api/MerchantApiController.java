package com.innov8labs.retailiq.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.*;
import com.innov8labs.retailiq.expenses.*;
import com.innov8labs.retailiq.inventory.*;
import com.innov8labs.retailiq.merchant.*;
import com.innov8labs.retailiq.receivables.*;
import com.innov8labs.retailiq.sales.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MerchantApiController {
    private final MerchantRepository merchantRepository;
    private final ProductService products;
    private final ExpenseService expenses;
    private final ReceivableService receivables;
    private final InventoryService inventory;
    private final SaleService sales;

    public MerchantApiController(MerchantRepository merchantRepository, ProductService products,
            ExpenseService expenses, ReceivableService receivables, InventoryService inventory, SaleService sales) {
        this.merchantRepository = merchantRepository;
        this.products = products;
        this.expenses = expenses;
        this.receivables = receivables;
        this.inventory = inventory;
        this.sales = sales;
    }

    @GetMapping("/merchants/{merchantId}")
    public MerchantResponse getMerchant(@PathVariable UUID merchantId) {
        return merchantRepository.findById(merchantId).map(MerchantResponse::from)
                .orElseThrow(() -> new ApiResourceNotFoundException("Merchant not found: " + merchantId));
    }

    @GetMapping("/merchants/{merchantId}/products")
    public List<ProductResponse> getProducts(@PathVariable UUID merchantId) {
        return products.findAll(merchantId).stream().map(ProductResponse::from).toList();
    }

    @PostMapping("/merchants/{merchantId}/products")
    public ResponseEntity<ProductResponse> createProduct(@PathVariable UUID merchantId, @Valid @RequestBody CreateProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ProductResponse.from(products.create(merchantId, request)));
    }

    @GetMapping("/merchants/{merchantId}/inventory")
    public List<InventoryResponse> getInventory(@PathVariable UUID merchantId) {
        return inventory.findAll(merchantId).stream().map(InventoryResponse::from).toList();
    }

    @PutMapping("/merchants/{merchantId}/inventory/{productId}")
    public InventoryResponse updateInventory(@PathVariable UUID merchantId, @PathVariable UUID productId,
            @Valid @RequestBody UpdateInventoryRequest request) {
        return InventoryResponse.from(inventory.upsert(merchantId, productId, request));
    }

    @GetMapping("/merchants/{merchantId}/sales")
    public List<SaleResponse> getSales(@PathVariable UUID merchantId) {
        return sales.findAll(merchantId).stream().map(SaleResponse::from).toList();
    }

    @PostMapping("/merchants/{merchantId}/sales")
    public ResponseEntity<SaleResponse> createSale(@PathVariable UUID merchantId, @Valid @RequestBody CreateSaleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(SaleResponse.from(sales.create(merchantId, request)));
    }

    @GetMapping("/merchants/{merchantId}/expenses")
    public List<ExpenseResponse> getExpenses(@PathVariable UUID merchantId) {
        return expenses.findAll(merchantId).stream().map(ExpenseResponse::from).toList();
    }

    @PostMapping("/merchants/{merchantId}/expenses")
    public ResponseEntity<ExpenseResponse> createExpense(@PathVariable UUID merchantId, @Valid @RequestBody CreateExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ExpenseResponse.from(expenses.create(merchantId, request)));
    }

    @GetMapping("/merchants/{merchantId}/receivables")
    public List<ReceivableResponse> getReceivables(@PathVariable UUID merchantId) {
        return receivables.findAll(merchantId).stream().map(ReceivableResponse::from).toList();
    }

    @PostMapping("/merchants/{merchantId}/receivables")
    public ResponseEntity<ReceivableResponse> createReceivable(@PathVariable UUID merchantId, @Valid @RequestBody CreateReceivableRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ReceivableResponse.from(receivables.create(merchantId, request)));
    }

    public record MerchantResponse(UUID id, String businessName, String ownerName, String currencyCode, String email, String phone) {
        static MerchantResponse from(Merchant m) { return new MerchantResponse(m.getId(), m.getBusinessName(), m.getOwnerName(), m.getCurrencyCode(), m.getEmail(), m.getPhone()); }
    }
    public record ProductResponse(UUID id, String sku, String name, String description, BigDecimal unitPrice, boolean active) {
        static ProductResponse from(Product p) { return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getUnitPrice(), p.isActive()); }
    }
    public record InventoryResponse(UUID productId, String productName, BigDecimal quantityOnHand, BigDecimal reorderLevel, Instant updatedAt) {
        static InventoryResponse from(InventoryBalance b) { return new InventoryResponse(b.getProduct().getId(), b.getProduct().getName(), b.getQuantityOnHand(), b.getReorderLevel(), b.getUpdatedAt()); }
    }
    public record SaleResponse(UUID id, String saleReference, Instant soldAt, BigDecimal totalAmount, String currencyCode, String paymentStatus) {
        static SaleResponse from(Sale s) { return new SaleResponse(s.getId(), s.getSaleReference(), s.getSoldAt(), s.getTotalAmount(), s.getCurrencyCode(), s.getPaymentStatus()); }
    }
    public record ExpenseResponse(UUID id, String category, String description, BigDecimal amount, String currencyCode, Instant incurredAt) {
        static ExpenseResponse from(Expense e) { return new ExpenseResponse(e.getId(), e.getCategory(), e.getDescription(), e.getAmount(), e.getCurrencyCode(), e.getIncurredAt()); }
    }
    public record ReceivableResponse(UUID id, String invoiceNumber, String customerName, BigDecimal amount, BigDecimal outstandingAmount,
            String currencyCode, LocalDate dueDate, String status) {
        static ReceivableResponse from(Receivable r) { return new ReceivableResponse(r.getId(), r.getInvoiceNumber(), r.getCustomerName(), r.getAmount(), r.getOutstandingAmount(), r.getCurrencyCode(), r.getDueDate(), r.getStatus()); }
    }
    public static class ApiResourceNotFoundException extends RuntimeException {
        public ApiResourceNotFoundException(String message) { super(message); }
    }
}

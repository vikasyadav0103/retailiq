package com.innov8labs.retailiq.sales;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.Product;
import com.innov8labs.retailiq.catalog.ProductRepository;
import com.innov8labs.retailiq.inventory.InventoryBalance;
import com.innov8labs.retailiq.inventory.InventoryBalanceRepository;
import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class SaleService {
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final MerchantRepository merchantRepository;
    private final ProductRepository productRepository;
    private final InventoryBalanceRepository inventoryRepository;

    public SaleService(SaleRepository saleRepository, SaleItemRepository saleItemRepository,
            MerchantRepository merchantRepository, ProductRepository productRepository,
            InventoryBalanceRepository inventoryRepository) {
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.merchantRepository = merchantRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
    }

    public List<Sale> findAll(UUID merchantId) {
        requireMerchantId(merchantId);
        return saleRepository.findAllByMerchantIdOrderBySoldAtDesc(merchantId);
    }

    @Transactional
    public Sale create(UUID merchantId, CreateSaleRequest request) {
        requireMerchantId(merchantId);
        validate(request);
        String reference = request.saleReference().trim();
        if (saleRepository.existsByMerchantIdAndSaleReferenceIgnoreCase(merchantId, reference)) {
            throw new DuplicateSaleReferenceException(reference);
        }

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new MerchantNotFoundException(merchantId));
        Set<UUID> productIds = new HashSet<>();
        List<PreparedLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (CreateSaleRequest.SaleLineRequest line : request.items()) {
            if (!productIds.add(line.productId())) {
                throw new IllegalArgumentException("A product can appear only once in a sale");
            }
            Product product = productRepository.findByIdAndMerchantId(line.productId(), merchantId)
                    .filter(Product::isActive)
                    .orElseThrow(() -> new ProductNotFoundException(line.productId()));
            InventoryBalance balance = inventoryRepository.findByProductIdAndProductMerchantId(line.productId(), merchantId)
                    .orElseThrow(() -> new InsufficientInventoryException(line.productId(), "Inventory balance is missing"));
            if (balance.getQuantityOnHand().compareTo(line.quantity()) < 0) {
                throw new InsufficientInventoryException(line.productId(), "Insufficient stock for product: " + line.productId());
            }
            BigDecimal unitPrice = product.getUnitPrice();
            BigDecimal lineTotal = unitPrice.multiply(line.quantity());
            total = total.add(lineTotal);
            lines.add(new PreparedLine(product, balance, line.quantity(), unitPrice, lineTotal));
        }

        Sale sale = saleRepository.save(new Sale(merchant, reference, request.soldAt(), total, merchant.getCurrencyCode()));
        List<SaleItem> items = new ArrayList<>();
        for (PreparedLine line : lines) {
            items.add(new SaleItem(sale, line.product(), line.quantity(), line.unitPrice(), line.lineTotal()));
            line.balance().updateLevels(line.balance().getQuantityOnHand().subtract(line.quantity()),
                    line.balance().getReorderLevel());
        }
        saleItemRepository.saveAll(items);
        return sale;
    }

    private static void validate(CreateSaleRequest request) {
        if (request == null) throw new IllegalArgumentException("Sale details are required");
        if (!StringUtils.hasText(request.saleReference()) || request.saleReference().trim().length() > 80) {
            throw new IllegalArgumentException("Sale reference is required and must be at most 80 characters");
        }
        if (request.soldAt() == null) throw new IllegalArgumentException("Sale date is required");
        if (request.items() == null || request.items().isEmpty()) throw new IllegalArgumentException("At least one sale item is required");
        for (CreateSaleRequest.SaleLineRequest item : request.items()) {
            if (item == null || item.productId() == null || item.quantity() == null || item.quantity().signum() <= 0) {
                throw new IllegalArgumentException("Each sale item requires a product and positive quantity");
            }
        }
    }

    private static void requireMerchantId(UUID merchantId) {
        if (merchantId == null) throw new IllegalArgumentException("Merchant id is required");
    }

    private record PreparedLine(Product product, InventoryBalance balance, BigDecimal quantity,
            BigDecimal unitPrice, BigDecimal lineTotal) {}

    public static class MerchantNotFoundException extends RuntimeException {
        public MerchantNotFoundException(UUID id) { super("Merchant not found: " + id); }
    }
    public static class ProductNotFoundException extends RuntimeException {
        public ProductNotFoundException(UUID id) { super("Active product not found for merchant: " + id); }
    }
    public static class DuplicateSaleReferenceException extends RuntimeException {
        public DuplicateSaleReferenceException(String reference) { super("Sale reference already exists: " + reference); }
    }
    public static class InsufficientInventoryException extends RuntimeException {
        public InsufficientInventoryException(UUID id, String message) { super(message); }
    }
}

package com.innov8labs.retailiq.inventory;

import java.util.List;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.Product;
import com.innov8labs.retailiq.catalog.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InventoryService {
    private final InventoryBalanceRepository inventoryRepository;
    private final ProductRepository productRepository;

    public InventoryService(InventoryBalanceRepository inventoryRepository, ProductRepository productRepository) {
        this.inventoryRepository = inventoryRepository;
        this.productRepository = productRepository;
    }

    public List<InventoryBalance> findAll(UUID merchantId) {
        requireMerchantId(merchantId);
        return inventoryRepository.findAllByProductMerchantId(merchantId);
    }

    public InventoryBalance findByProductId(UUID merchantId, UUID productId) {
        requireMerchantId(merchantId);
        requireProductId(productId);
        return inventoryRepository.findByProductIdAndProductMerchantId(productId, merchantId)
                .orElseThrow(() -> new InventoryBalanceNotFoundException(productId));
    }

    @Transactional
    public InventoryBalance upsert(UUID merchantId, UUID productId, UpdateInventoryRequest request) {
        requireMerchantId(merchantId);
        requireProductId(productId);
        validate(request);

        Product product = productRepository.findByIdAndMerchantId(productId, merchantId)
                .orElseThrow(() -> new ProductNotFoundException(productId));

        InventoryBalance balance = inventoryRepository.findByProductIdAndProductMerchantId(productId, merchantId)
                .orElseGet(() -> new InventoryBalance(product, request.quantityOnHand(), request.reorderLevel()));

        if (balance.getId() != null) {
            balance.updateLevels(request.quantityOnHand(), request.reorderLevel());
        }
        return inventoryRepository.save(balance);
    }

    private static void validate(UpdateInventoryRequest request) {
        if (request == null || request.quantityOnHand() == null || request.reorderLevel() == null) {
            throw new IllegalArgumentException("Quantity on hand and reorder level are required");
        }
        if (request.quantityOnHand().signum() < 0) {
            throw new IllegalArgumentException("Quantity on hand cannot be negative");
        }
        if (request.reorderLevel().signum() < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative");
        }
    }

    private static void requireMerchantId(UUID merchantId) {
        if (merchantId == null) throw new IllegalArgumentException("Merchant id is required");
    }

    private static void requireProductId(UUID productId) {
        if (productId == null) throw new IllegalArgumentException("Product id is required");
    }

    public static class ProductNotFoundException extends RuntimeException {
        public ProductNotFoundException(UUID productId) { super("Product not found: " + productId); }
    }

    public static class InventoryBalanceNotFoundException extends RuntimeException {
        public InventoryBalanceNotFoundException(UUID productId) { super("Inventory balance not found for product: " + productId); }
    }
}

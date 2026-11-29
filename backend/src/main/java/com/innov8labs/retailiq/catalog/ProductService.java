package com.innov8labs.retailiq.catalog;

import java.util.List;
import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository productRepository;
    private final MerchantRepository merchantRepository;

    public ProductService(ProductRepository productRepository, MerchantRepository merchantRepository) {
        this.productRepository = productRepository;
        this.merchantRepository = merchantRepository;
    }

    public List<Product> findAll(UUID merchantId) {
        requireMerchantId(merchantId);
        return productRepository.findAllByMerchantIdOrderByNameAsc(merchantId);
    }

    public Product findById(UUID merchantId, UUID productId) {
        requireMerchantId(merchantId);
        if (productId == null) {
            throw new IllegalArgumentException("Product id is required");
        }
        return productRepository.findByIdAndMerchantId(productId, merchantId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
    }

    @Transactional
    public Product create(UUID merchantId, CreateProductRequest request) {
        requireMerchantId(merchantId);
        if (request == null) {
            throw new IllegalArgumentException("Product details are required");
        }

        String sku = normalize(request.sku(), "SKU");
        String name = normalize(request.name(), "Product name");
        if (request.unitPrice() == null || request.unitPrice().signum() < 0) {
            throw new IllegalArgumentException("Unit price must be zero or greater");
        }
        if (request.description() != null && request.description().length() > 1000) {
            throw new IllegalArgumentException("Description must be at most 1000 characters");
        }

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new MerchantNotFoundException(merchantId));
        if (productRepository.existsByMerchantIdAndSkuIgnoreCase(merchantId, sku)) {
            throw new DuplicateProductSkuException(sku);
        }

        Product product = new Product(merchant, sku, name, request.unitPrice());
        return productRepository.save(product);
    }

    private static void requireMerchantId(UUID merchantId) {
        if (merchantId == null) {
            throw new IllegalArgumentException("Merchant id is required");
        }
    }

    private static String normalize(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    public static class MerchantNotFoundException extends RuntimeException {
        public MerchantNotFoundException(UUID merchantId) {
            super("Merchant not found: " + merchantId);
        }
    }

    public static class ProductNotFoundException extends RuntimeException {
        public ProductNotFoundException(UUID productId) {
            super("Product not found: " + productId);
        }
    }

    public static class DuplicateProductSkuException extends RuntimeException {
        public DuplicateProductSkuException(String sku) {
            super("A product with SKU already exists: " + sku);
        }
    }
}

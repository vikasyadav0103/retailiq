package com.innov8labs.retailiq.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    List<Product> findAllByMerchantIdOrderByNameAsc(UUID merchantId);
    Optional<Product> findByIdAndMerchantId(UUID id, UUID merchantId);
    boolean existsByMerchantIdAndSkuIgnoreCase(UUID merchantId, String sku);
}

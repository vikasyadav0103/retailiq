package com.innov8labs.retailiq.sales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaleItemRepository extends JpaRepository<SaleItem, UUID> {
    @Query("""
        select si.product.id as productId, coalesce(sum(si.quantity), 0) as unitsSold
        from SaleItem si
        where si.sale.merchant.id = :merchantId
          and si.sale.soldAt >= :from
          and si.sale.soldAt < :to
        group by si.product.id
        """)
    List<ProductDemandAggregate> aggregateDemand(
            @Param("merchantId") UUID merchantId,
            @Param("from") Instant from,
            @Param("to") Instant to);

    interface ProductDemandAggregate {
        UUID getProductId();
        BigDecimal getUnitsSold();
    }
}

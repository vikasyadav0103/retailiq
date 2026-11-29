package com.innov8labs.retailiq.catalog;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import jakarta.persistence.*;

@Entity
@Table(name = "products", schema = "retailiq",
       uniqueConstraints = @UniqueConstraint(name = "uk_products_merchant_sku", columnNames = {"merchant_id", "sku"}))
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "merchant_id", nullable = false) private Merchant merchant;
    @Column(name = "sku", nullable = false, length = 64) private String sku;
    @Column(name = "name", nullable = false, length = 180) private String name;
    @Column(name = "description", length = 1000) private String description;
    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4) private BigDecimal unitPrice;
    @Column(name = "active", nullable = false) private boolean active = true;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    protected Product() {}
    public Product(Merchant merchant, String sku, String name, BigDecimal unitPrice) { this.merchant=merchant; this.sku=sku; this.name=name; this.unitPrice=unitPrice; }
    public UUID getId() { return id; }
    public Merchant getMerchant() { return merchant; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public boolean isActive() { return active; }
}

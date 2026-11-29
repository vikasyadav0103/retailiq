package com.innov8labs.retailiq.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.Product;
import jakarta.persistence.*;

@Entity
@Table(name = "inventory_balances", schema = "retailiq")
public class InventoryBalance {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @Column(name = "quantity_on_hand", nullable = false, precision = 19, scale = 3)
    private BigDecimal quantityOnHand;

    @Column(name = "reorder_level", nullable = false, precision = 19, scale = 3)
    private BigDecimal reorderLevel = BigDecimal.ZERO;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected InventoryBalance() {}

    public InventoryBalance(Product product, BigDecimal quantityOnHand, BigDecimal reorderLevel) {
        this.product = product;
        this.quantityOnHand = quantityOnHand;
        this.reorderLevel = reorderLevel;
    }

    public void updateLevels(BigDecimal quantityOnHand, BigDecimal reorderLevel) {
        this.quantityOnHand = quantityOnHand;
        this.reorderLevel = reorderLevel;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Product getProduct() { return product; }
    public BigDecimal getQuantityOnHand() { return quantityOnHand; }
    public BigDecimal getReorderLevel() { return reorderLevel; }
    public Instant getUpdatedAt() { return updatedAt; }
}

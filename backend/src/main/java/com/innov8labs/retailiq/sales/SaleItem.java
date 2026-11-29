package com.innov8labs.retailiq.sales;

import java.math.BigDecimal;
import java.util.UUID;

import com.innov8labs.retailiq.catalog.Product;
import jakarta.persistence.*;

@Entity
@Table(name = "sale_items", schema = "retailiq")
public class SaleItem {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "quantity", nullable = false, precision = 19, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 4)
    private BigDecimal lineTotal;

    protected SaleItem() {}

    public SaleItem(Sale sale, Product product, BigDecimal quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        this.sale = sale;
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
    }

    public UUID getId() { return id; }
}

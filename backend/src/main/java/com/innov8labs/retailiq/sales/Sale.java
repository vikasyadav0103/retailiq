package com.innov8labs.retailiq.sales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import jakarta.persistence.*;

@Entity
@Table(name = "sales", schema = "retailiq")
public class Sale {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "merchant_id", nullable = false)
    private Merchant merchant;

    @Column(name = "sale_reference", nullable = false, length = 80)
    private String saleReference;

    @Column(name = "sold_at", nullable = false)
    private Instant soldAt;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "payment_status", nullable = false, length = 20)
    private String paymentStatus = "PAID";

    protected Sale() {}

    public Sale(Merchant merchant, String saleReference, Instant soldAt, BigDecimal totalAmount, String currencyCode) {
        this.merchant = merchant;
        this.saleReference = saleReference;
        this.soldAt = soldAt;
        this.totalAmount = totalAmount;
        this.currencyCode = currencyCode;
    }

    public UUID getId() { return id; }
    public Merchant getMerchant() { return merchant; }
    public String getSaleReference() { return saleReference; }
    public Instant getSoldAt() { return soldAt; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCurrencyCode() { return currencyCode; }
    public String getPaymentStatus() { return paymentStatus; }
}

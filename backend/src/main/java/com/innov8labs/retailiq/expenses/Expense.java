package com.innov8labs.retailiq.expenses;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.innov8labs.retailiq.merchant.Merchant;
import jakarta.persistence.*;

@Entity
@Table(name = "expenses", schema = "retailiq")
public class Expense {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "merchant_id", nullable = false) private Merchant merchant;
    @Column(name = "category", nullable = false, length = 80) private String category;
    @Column(name = "description", length = 500) private String description;
    @Column(name = "amount", nullable = false, precision = 19, scale = 4) private BigDecimal amount;
    @Column(name = "currency_code", nullable = false, length = 3) private String currencyCode;
    @Column(name = "incurred_at", nullable = false) private Instant incurredAt;
    protected Expense() {}
    public Expense(Merchant merchant, String category, BigDecimal amount, String currencyCode, Instant incurredAt) {
        this.merchant=merchant; this.category=category; this.amount=amount; this.currencyCode=currencyCode; this.incurredAt=incurredAt;
    }
    public UUID getId() { return id; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrencyCode() { return currencyCode; }
    public Instant getIncurredAt() { return incurredAt; }
}

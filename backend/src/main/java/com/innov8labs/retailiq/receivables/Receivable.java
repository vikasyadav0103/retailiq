package com.innov8labs.retailiq.receivables;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import com.innov8labs.retailiq.merchant.Merchant;
import jakarta.persistence.*;

@Entity
@Table(name = "receivables", schema = "retailiq",
       uniqueConstraints = @UniqueConstraint(name = "uk_receivables_merchant_invoice", columnNames = {"merchant_id", "invoice_number"}))
public class Receivable {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "merchant_id", nullable = false) private Merchant merchant;
    @Column(name = "invoice_number", nullable = false, length = 80) private String invoiceNumber;
    @Column(name = "customer_name", length = 160) private String customerName;
    @Column(name = "amount", nullable = false, precision = 19, scale = 4) private BigDecimal amount;
    @Column(name = "outstanding_amount", nullable = false, precision = 19, scale = 4) private BigDecimal outstandingAmount;
    @Column(name = "currency_code", nullable = false, length = 3) private String currencyCode;
    @Column(name = "due_date", nullable = false) private LocalDate dueDate;
    @Column(name = "status", nullable = false, length = 20) private String status = "OPEN";
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    protected Receivable() {}
    public Receivable(Merchant merchant, String invoiceNumber, BigDecimal amount, BigDecimal outstandingAmount, String currencyCode, LocalDate dueDate) {
        this.merchant=merchant; this.invoiceNumber=invoiceNumber; this.amount=amount; this.outstandingAmount=outstandingAmount; this.currencyCode=currencyCode; this.dueDate=dueDate;
    }
    public UUID getId() { return id; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public String getCustomerName() { return customerName; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getOutstandingAmount() { return outstandingAmount; }
    public String getCurrencyCode() { return currencyCode; }
    public LocalDate getDueDate() { return dueDate; }
    public String getStatus() { return status; }
}

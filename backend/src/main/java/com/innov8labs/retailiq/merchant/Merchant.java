package com.innov8labs.retailiq.merchant;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "merchants", schema = "retailiq")
public class Merchant {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "business_name", nullable = false, length = 160)
    private String businessName;

    @Column(name = "owner_name", nullable = false, length = 120)
    private String ownerName;

    @Column(name = "email", length = 254)
    private String email;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode = "INR";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Merchant() {}

    public Merchant(String businessName, String ownerName, String currencyCode) {
        this.businessName = businessName;
        this.ownerName = ownerName;
        this.currencyCode = currencyCode;
    }

    public UUID getId() { return id; }
    public String getBusinessName() { return businessName; }
    public String getOwnerName() { return ownerName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getCurrencyCode() { return currencyCode; }
    public Instant getCreatedAt() { return createdAt; }
    public void setEmail(String email) { this.email = email; }
    public void setPhone(String phone) { this.phone = phone; }
}

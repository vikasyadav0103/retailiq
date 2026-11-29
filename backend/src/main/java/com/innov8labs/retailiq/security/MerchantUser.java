package com.innov8labs.retailiq.security;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="merchant_users",schema="retailiq",uniqueConstraints=@UniqueConstraint(name="uk_merchant_users_email",columnNames="email"))
public class MerchantUser{
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="merchant_id",nullable=false) private UUID merchantId;
 @Column(nullable=false,length=254) private String email;
 @Column(name="password_hash",nullable=false,length=100) private String passwordHash;
 @Column(nullable=false,length=20) private String role="OWNER";
 @Column(nullable=false) private boolean enabled=true;
 @Column(name="created_at",nullable=false) private Instant createdAt=Instant.now();
 protected MerchantUser(){}
 public MerchantUser(UUID merchantId,String email,String passwordHash){this.merchantId=merchantId;this.email=email;this.passwordHash=passwordHash;}
 public UUID getId(){return id;} public UUID getMerchantId(){return merchantId;} public String getEmail(){return email;} public String getPasswordHash(){return passwordHash;} public String getRole(){return role;} public boolean isEnabled(){return enabled;}
}

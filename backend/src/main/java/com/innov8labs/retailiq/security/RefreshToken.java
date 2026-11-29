package com.innov8labs.retailiq.security;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name="refresh_tokens", schema="retailiq", indexes={
 @Index(name="idx_refresh_tokens_family", columnList="family_id"),
 @Index(name="idx_refresh_tokens_user", columnList="user_id")
})
public class RefreshToken {
 @Id private UUID id;
 @Column(name="family_id", nullable=false) private UUID familyId;
 @Column(name="user_id", nullable=false) private UUID userId;
 @Column(name="token_hash", nullable=false, unique=true, length=64) private String tokenHash;
 @Column(name="expires_at", nullable=false) private Instant expiresAt;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="revoked_at") private Instant revokedAt;
 @Column(name="replaced_by") private UUID replacedBy;
 protected RefreshToken() {}

 /** Legacy constructor — caller supplies the entity id explicitly. */
 public RefreshToken(UUID id, UUID familyId, UUID userId, String tokenHash, Instant expiresAt) {
  this.id=id; this.familyId=familyId; this.userId=userId; this.tokenHash=tokenHash;
  this.expiresAt=expiresAt; this.createdAt=Instant.now();
 }

 /** Preferred constructor — id is auto-generated; createdAt is supplied by the caller for clock control. */
 public RefreshToken(UUID userId, UUID familyId, String tokenHash, Instant createdAt, Instant expiresAt) {
  this.id=UUID.randomUUID(); this.familyId=familyId; this.userId=userId; this.tokenHash=tokenHash;
  this.createdAt=createdAt; this.expiresAt=expiresAt;
 }
 public UUID getId(){return id;} public UUID getFamilyId(){return familyId;} public UUID getUserId(){return userId;}
 public String getTokenHash(){return tokenHash;} public Instant getExpiresAt(){return expiresAt;}
 public Instant getRevokedAt(){return revokedAt;} public UUID getReplacedBy(){return replacedBy;}
 public boolean isActive(Instant now){return revokedAt==null && expiresAt.isAfter(now);}
 public void revoke(Instant now, UUID replacement){this.revokedAt=now;this.replacedBy=replacement;}
}
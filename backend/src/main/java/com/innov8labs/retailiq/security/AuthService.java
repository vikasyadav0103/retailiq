package com.innov8labs.retailiq.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import com.innov8labs.retailiq.merchant.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final MerchantRepository merchants;
    private final MerchantUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;
    private final JwtService jwt;
    private final long refreshTtlSeconds;

    public AuthService(MerchantRepository m, MerchantUserRepository u, RefreshTokenRepository r,
                       PasswordEncoder p, JwtService j,
                       @Value("${retailiq.security.refresh-token-ttl:2592000}") long refreshTtlSeconds) {
        merchants=m; users=u; refreshTokens=r; passwords=p; jwt=j; this.refreshTtlSeconds=refreshTtlSeconds;
        if (refreshTtlSeconds < 60) throw new IllegalStateException("Refresh-token TTL must be at least 60 seconds");
    }

    @Transactional
    public AuthResponse register(RegisterRequest r) {
        String email=r.email().trim().toLowerCase(Locale.ROOT);
        if(users.existsByEmailIgnoreCase(email)) throw new EmailAlreadyRegisteredException();
        Merchant merchant=merchants.save(new Merchant(r.businessName().trim(),r.ownerName().trim(),r.currencyCode().toUpperCase(Locale.ROOT)));
        merchant.setEmail(email);
        MerchantUser user=users.save(new MerchantUser(merchant.getId(),email,passwords.encode(r.password())));
        return issueSession(user,merchant);
    }

    @Transactional
    public AuthResponse login(LoginRequest r) {
        MerchantUser user=users.findByEmailIgnoreCase(r.email().trim()).filter(MerchantUser::isEnabled)
            .orElseThrow(InvalidCredentialsException::new);
        if(!passwords.matches(r.password(),user.getPasswordHash())) throw new InvalidCredentialsException();
        Merchant merchant=merchants.findById(user.getMerchantId()).orElseThrow(InvalidCredentialsException::new);
        return issueSession(user,merchant);
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public AuthResponse refresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) throw new InvalidRefreshTokenException();
        Instant now=Instant.now();
        RefreshToken current=refreshTokens.findByTokenHashForUpdate(hash(rawToken)).orElseThrow(InvalidRefreshTokenException::new);
        if (current.getRevokedAt()!=null) {
            refreshTokens.findFamilyForUpdate(current.getFamilyId()).forEach(t -> {
                if(t.getRevokedAt()==null) t.revoke(now,null);
            });
            throw new InvalidRefreshTokenException();
        }
        if (!current.getExpiresAt().isAfter(now)) {
            current.revoke(now,null);
            throw new InvalidRefreshTokenException();
        }
        MerchantUser user=users.findById(current.getUserId()).filter(MerchantUser::isEnabled)
            .orElseThrow(InvalidRefreshTokenException::new);
        Merchant merchant=merchants.findById(user.getMerchantId()).orElseThrow(InvalidRefreshTokenException::new);
        IssuedRefresh next=createRefresh(user.getId(),current.getFamilyId(),now);
        RefreshToken saved=refreshTokens.save(next.record());
        current.revoke(now,saved.getId());
        return response(user,merchant,next.raw(),current.getFamilyId());
    }

    @Transactional
    public void logout(String rawToken) {
        if(rawToken==null || rawToken.isBlank()) return;
        refreshTokens.findByTokenHashForUpdate(hash(rawToken)).ifPresent(token -> {
            Instant now=Instant.now();
            refreshTokens.findFamilyForUpdate(token.getFamilyId()).forEach(t -> {
                if(t.getRevokedAt()==null) t.revoke(now,null);
            });
        });
    }

    private AuthResponse issueSession(MerchantUser user,Merchant merchant) {
        Instant now=Instant.now();
        IssuedRefresh refresh=createRefresh(user.getId(),UUID.randomUUID(),now);
        refreshTokens.save(refresh.record());
        return response(user,merchant,refresh.raw(),refresh.record().getFamilyId());
    }
    private AuthResponse response(MerchantUser u,Merchant m,String refresh,UUID familyId) {
        return new AuthResponse(jwt.issue(u,familyId),"Bearer",jwt.ttlSeconds(),refresh,refreshTtlSeconds,
            m.getId(),m.getBusinessName(),u.getEmail(),u.getRole());
    }
    private IssuedRefresh createRefresh(UUID userId,UUID familyId,Instant now) {
        byte[] bytes=new byte[32]; RANDOM.nextBytes(bytes);
        String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken record=new RefreshToken(userId,familyId,hash(raw),now,now.plusSeconds(refreshTtlSeconds));
        return new IssuedRefresh(raw,record);
    }
    private String hash(String raw) {
        try {
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch(Exception e) { throw new IllegalStateException("SHA-256 is unavailable",e); }
    }
    private record IssuedRefresh(String raw,RefreshToken record) {}
    public record RegisterRequest(String businessName,String ownerName,String email,String password,String currencyCode) {}
    public record LoginRequest(String email,String password) {}
    public record AuthResponse(String accessToken,String tokenType,long expiresIn,String refreshToken,
        long refreshExpiresIn,UUID merchantId,String businessName,String email,String role) {}
    public static class EmailAlreadyRegisteredException extends RuntimeException { public EmailAlreadyRegisteredException(){super("An account already exists for this email address.");} }
    public static class InvalidCredentialsException extends RuntimeException { public InvalidCredentialsException(){super("Invalid email or password.");} }
    public static class InvalidRefreshTokenException extends RuntimeException { public InvalidRefreshTokenException(){super("Refresh token is invalid, expired, or revoked. Please sign in again.");} }
}

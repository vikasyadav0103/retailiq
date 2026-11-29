package com.innov8labs.retailiq.security;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MerchantUserRepository extends JpaRepository<MerchantUser,UUID>{
 Optional<MerchantUser> findByEmailIgnoreCase(String email);
 boolean existsByEmailIgnoreCase(String email);
}

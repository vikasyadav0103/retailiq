package com.innov8labs.retailiq.merchant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MerchantRepository extends JpaRepository<Merchant, UUID> {
    boolean existsByBusinessName(String businessName);
}

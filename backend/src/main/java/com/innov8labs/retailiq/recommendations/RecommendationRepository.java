package com.innov8labs.retailiq.recommendations;
import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface RecommendationRepository extends JpaRepository<Recommendation,UUID>{
 List<Recommendation> findAllByMerchantIdOrderByPriorityRankAscCreatedAtDesc(UUID merchantId);
 Optional<Recommendation> findByIdAndMerchantId(UUID id,UUID merchantId);
 Optional<Recommendation> findByMerchantIdAndRecommendationKey(UUID merchantId,String key);
}

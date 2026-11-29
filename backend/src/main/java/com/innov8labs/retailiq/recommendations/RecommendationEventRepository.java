package com.innov8labs.retailiq.recommendations;
import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface RecommendationEventRepository extends JpaRepository<RecommendationEvent,UUID>{
 List<RecommendationEvent> findAllByMerchantIdAndRecommendationIdOrderByOccurredAtAsc(UUID merchantId,UUID recommendationId);
}

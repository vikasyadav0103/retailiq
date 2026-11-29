package com.innov8labs.retailiq.recommendations;
import java.util.*; import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/merchants/{merchantId}/recommendations") @CrossOrigin(origins="${retailiq.frontend-origin:http://localhost:5173}")
public class RecommendationApiController{
 private final RecommendationService service; public RecommendationApiController(RecommendationService s){service=s;}
 @GetMapping public List<RecommendationService.RecommendationView> list(@PathVariable UUID merchantId){return service.list(merchantId);}
 @PostMapping("/refresh") @ResponseStatus(HttpStatus.OK) public List<RecommendationService.RecommendationView> refresh(@PathVariable UUID merchantId){return service.refresh(merchantId);}
 @PostMapping("/{recommendationId}/approve") public RecommendationService.RecommendationView approve(@PathVariable UUID merchantId,@PathVariable UUID recommendationId){return service.transition(merchantId,recommendationId,RecommendationStatus.APPROVED);}
 @PostMapping("/{recommendationId}/reject") public RecommendationService.RecommendationView reject(@PathVariable UUID merchantId,@PathVariable UUID recommendationId){return service.transition(merchantId,recommendationId,RecommendationStatus.REJECTED);}
 @PostMapping("/{recommendationId}/complete") public RecommendationService.RecommendationView complete(@PathVariable UUID merchantId,@PathVariable UUID recommendationId){return service.transition(merchantId,recommendationId,RecommendationStatus.COMPLETED);}
 @GetMapping("/{recommendationId}/history") public List<RecommendationService.RecommendationEventView> history(@PathVariable UUID merchantId,@PathVariable UUID recommendationId){return service.history(merchantId,recommendationId);}
}

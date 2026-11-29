package com.innov8labs.retailiq.recommendations;
import java.math.*; import java.util.*;
import com.fasterxml.jackson.core.JsonProcessingException; import com.fasterxml.jackson.databind.ObjectMapper;
import com.innov8labs.retailiq.dashboard.*; import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
@Service @Transactional
public class RecommendationService {
 private final MerchantRepository merchants; private final DashboardSummaryService summaries; private final CashFlowForecastService cashFlow; private final ProductDemandService demand;
 private final RecommendationRepository recommendations; private final RecommendationEventRepository events; private final ObjectMapper mapper;
 public RecommendationService(MerchantRepository m,DashboardSummaryService s,CashFlowForecastService c,ProductDemandService d,RecommendationRepository r,RecommendationEventRepository e,ObjectMapper o){merchants=m;summaries=s;cashFlow=c;demand=d;recommendations=r;events=e;mapper=o;}
 @Transactional(readOnly=true) public List<RecommendationView> list(UUID merchantId){requireMerchant(merchantId);return recommendations.findAllByMerchantIdOrderByPriorityRankAscCreatedAtDesc(merchantId).stream().map(this::view).toList();}
 public List<RecommendationView> refresh(UUID merchantId){
  requireMerchant(merchantId); DashboardSummary summary=summaries.getSummary(merchantId); CashFlowForecast forecast=cashFlow.forecast(merchantId); ProductDemandAnalysis analysis=demand.analyze(merchantId);
  List<Candidate> candidates=new ArrayList<>();
  if(summary.recordedNet().signum()<0)candidates.add(new Candidate("NEGATIVE_RECORDED_NET","FINANCIAL_HEALTH","P1",1,"Review recorded operating deficit","Recorded expenses exceed recorded sales in the all-time ledger.",Map.of("recordedSales",summary.recordedSales(),"recordedExpenses",summary.recordedExpenses(),"recordedNet",summary.recordedNet())));
  if(forecast.averageDailyExpenses().compareTo(forecast.averageDailySales())>0)candidates.add(new Candidate("DAILY_EXPENSES_EXCEED_SALES","CASH_FLOW","P1",1,"Review daily operating outflow","Average daily recorded expenses exceed average daily recorded sales over the previous 30 complete UTC days.",Map.of("averageDailySales",forecast.averageDailySales(),"averageDailyExpenses",forecast.averageDailyExpenses())));
  else if(forecast.averageDailySales().signum()>0&&forecast.averageDailyExpenses().divide(forecast.averageDailySales(),4,RoundingMode.HALF_UP).compareTo(new BigDecimal("0.80"))>=0)candidates.add(new Candidate("HIGH_EXPENSE_TO_SALES_RATIO","COST_CONTROL","P2",2,"Review expense-to-sales ratio","Average daily expenses are at least 80% of average daily sales in the 30-day baseline.",Map.of("averageDailySales",forecast.averageDailySales(),"averageDailyExpenses",forecast.averageDailyExpenses(),"threshold","0.80")));
  if(summary.outstandingReceivables().signum()>0)candidates.add(new Candidate("OUTSTANDING_RECEIVABLES","COLLECTIONS","P2",2,"Review outstanding customer payments","Recorded receivables are awaiting collection. Review due dates and follow up through your normal process.",Map.of("outstandingReceivables",summary.outstandingReceivables(),"openReceivablesCount",summary.openReceivablesCount())));
  for(ProductDemandRecommendation p:analysis.products())if("REORDER".equals(p.recommendation()))candidates.add(new Candidate("LOW_STOCK:"+p.productId(),"INVENTORY","P1",1,"Review stock for "+p.productName(),p.explanation()+" Suggested reorder quantity is advisory; confirm supplier lead time and purchase constraints.",Map.of("productId",p.productId(),"sku",p.sku(),"quantityOnHand",p.quantityOnHand(),"reorderLevel",p.reorderLevel(),"suggestedReorderQuantity",p.suggestedReorderQuantity(),"averageDailyDemand",p.averageDailyDemand())));
  for(Candidate c:candidates){String evidence=json(c.evidence());Recommendation existing=recommendations.findByMerchantIdAndRecommendationKey(merchantId,c.key()).orElse(null);
   if(existing==null){Recommendation saved=recommendations.save(new Recommendation(merchantId,c.key(),c.category(),c.priority(),c.rank(),c.title(),c.description(),evidence));events.save(new RecommendationEvent(merchantId,saved.getId(),"GENERATED",null,"PENDING"));}
   else if(existing.getStatus()==RecommendationStatus.PENDING)existing.refresh(c.category(),c.priority(),c.rank(),c.title(),c.description(),evidence);
  }
  return list(merchantId);
 }
 public RecommendationView transition(UUID merchantId,UUID id,RecommendationStatus next){
  requireMerchant(merchantId);Recommendation r=recommendations.findByIdAndMerchantId(id,merchantId).orElseThrow(()->new RecommendationNotFoundException(id));RecommendationStatus from=r.getStatus();
  boolean allowed=(from==RecommendationStatus.PENDING&&(next==RecommendationStatus.APPROVED||next==RecommendationStatus.REJECTED))||(from==RecommendationStatus.APPROVED&&next==RecommendationStatus.COMPLETED);
  if(!allowed)throw new InvalidRecommendationTransitionException(from,next);r.transition(next);events.save(new RecommendationEvent(merchantId,id,next.name(),from.name(),next.name()));return view(r);
 }
 @Transactional(readOnly=true) public List<RecommendationEventView> history(UUID merchantId,UUID id){requireMerchant(merchantId);recommendations.findByIdAndMerchantId(id,merchantId).orElseThrow(()->new RecommendationNotFoundException(id));return events.findAllByMerchantIdAndRecommendationIdOrderByOccurredAtAsc(merchantId,id).stream().map(e->new RecommendationEventView(e.getEventType(),e.getFromStatus(),e.getToStatus(),e.getActorType(),e.getActorUserId(),e.getOccurredAt())).toList();}
 private RecommendationView view(Recommendation r){return new RecommendationView(r.getId(),r.getRecommendationKey(),r.getCategory(),r.getPriority(),r.getTitle(),r.getDescription(),r.getEvidenceJson(),r.getStatus(),r.getCreatedAt(),r.getUpdatedAt());}
 private String json(Object value){try{return mapper.writeValueAsString(value);}catch(JsonProcessingException ex){throw new IllegalStateException("Cannot serialize recommendation evidence",ex);}}
 private void requireMerchant(UUID id){if(id==null)throw new IllegalArgumentException("Merchant id is required");if(!merchants.existsById(id))throw new MerchantNotFoundException(id);}
 private record Candidate(String key,String category,String priority,int rank,String title,String description,Map<String,Object> evidence){}
 public record RecommendationView(UUID id,String recommendationKey,String category,String priority,String title,String description,String evidenceJson,RecommendationStatus status,java.time.Instant createdAt,java.time.Instant updatedAt){}
 public record RecommendationEventView(String eventType,String fromStatus,String toStatus,String actorType,UUID actorUserId,java.time.Instant occurredAt){}
 public static class MerchantNotFoundException extends RuntimeException{public MerchantNotFoundException(UUID id){super("Merchant not found: "+id);}}
 public static class RecommendationNotFoundException extends RuntimeException{public RecommendationNotFoundException(UUID id){super("Recommendation not found: "+id);}}
 public static class InvalidRecommendationTransitionException extends RuntimeException{public InvalidRecommendationTransitionException(RecommendationStatus from,RecommendationStatus to){super("Invalid recommendation transition: "+from+" -> "+to);}}
}

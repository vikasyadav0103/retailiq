package com.innov8labs.retailiq.recommendations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.innov8labs.retailiq.dashboard.*;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {
    @Mock MerchantRepository merchants;
    @Mock DashboardSummaryService summaries;
    @Mock CashFlowForecastService cashFlow;
    @Mock ProductDemandService demand;
    @Mock RecommendationRepository recommendations;
    @Mock RecommendationEventRepository events;
    RecommendationService service;
    UUID merchantId;

    @BeforeEach void setUp() {
        service=new RecommendationService(merchants,summaries,cashFlow,demand,recommendations,events,new ObjectMapper());
        merchantId=UUID.randomUUID();
    }

    @Test void generatesPrioritizedEvidenceBackedRecommendationsAndAuditEvents() {
        when(merchants.existsById(merchantId)).thenReturn(true);
        when(summaries.getSummary(merchantId)).thenReturn(new DashboardSummary(merchantId,"INR",
                new BigDecimal("100"),new BigDecimal("140"),new BigDecimal("-40"),new BigDecimal("75"),
                4,3,2,1,1));
        when(cashFlow.forecast(merchantId)).thenReturn(new CashFlowForecast(merchantId,"INR",LocalDate.now(),
                30,30,new BigDecimal("10"),new BigDecimal("14"),new BigDecimal("75"),List.of(),List.of(),List.of()));
        ProductDemandRecommendation lowStock=new ProductDemandRecommendation(UUID.randomUUID(),"SKU-1","Rice",
                new BigDecimal("2"),new BigDecimal("5"),new BigDecimal("20"),new BigDecimal("0.667"),
                new BigDecimal("3.0"),new BigDecimal("3.000"),"REORDER","Below reorder level.");
        when(demand.analyze(merchantId)).thenReturn(new ProductDemandAnalysis(merchantId,LocalDate.now(),30,7,
                List.of(lowStock),List.of(),List.of()));
        when(recommendations.findByMerchantIdAndRecommendationKey(eq(merchantId),any())).thenReturn(Optional.empty());
        when(recommendations.save(any(Recommendation.class))).thenAnswer(invocation->invocation.getArgument(0));
        when(recommendations.findAllByMerchantIdOrderByPriorityRankAscCreatedAtDesc(merchantId)).thenReturn(List.of());

        List<RecommendationService.RecommendationView> result=service.refresh(merchantId);

        verify(recommendations,times(4)).save(any(Recommendation.class));
        verify(events,times(4)).save(any(RecommendationEvent.class));
        assertThat(result).isEmpty(); // repository list is deliberately mocked as empty
    }

    @Test void refreshIsMerchantScopedAndRejectsUnknownMerchant() {
        when(merchants.existsById(merchantId)).thenReturn(false);
        org.assertj.core.api.Assertions.assertThatThrownBy(()->service.refresh(merchantId))
                .isInstanceOf(RecommendationService.MerchantNotFoundException.class);
        verifyNoInteractions(summaries,cashFlow,demand,recommendations,events);
    }

    @Test void approvalRecordsLifecycleEvent() {
        UUID id=UUID.randomUUID();
        Recommendation recommendation=mock(Recommendation.class);
        when(merchants.existsById(merchantId)).thenReturn(true);
        when(recommendations.findByIdAndMerchantId(id,merchantId)).thenReturn(Optional.of(recommendation));
        when(recommendation.getStatus()).thenReturn(RecommendationStatus.PENDING);
        when(recommendation.getId()).thenReturn(id);
        when(recommendation.getRecommendationKey()).thenReturn("OUTSTANDING_RECEIVABLES");
        when(recommendation.getCategory()).thenReturn("COLLECTIONS");
        when(recommendation.getPriority()).thenReturn("P2");
        when(recommendation.getTitle()).thenReturn("Review receivables");
        when(recommendation.getDescription()).thenReturn("Follow up.");
        when(recommendation.getEvidenceJson()).thenReturn("{}");
        when(recommendation.getCreatedAt()).thenReturn(java.time.Instant.now());
        when(recommendation.getUpdatedAt()).thenReturn(java.time.Instant.now());
        service.transition(merchantId,id,RecommendationStatus.APPROVED);
        verify(recommendation).transition(RecommendationStatus.APPROVED);
        verify(events).save(any(RecommendationEvent.class));
    }

    @Test void invalidTransitionIsRejectedWithoutAuditWrite() {
        UUID id=UUID.randomUUID();
        Recommendation recommendation=mock(Recommendation.class);
        when(merchants.existsById(merchantId)).thenReturn(true);
        when(recommendations.findByIdAndMerchantId(id,merchantId)).thenReturn(Optional.of(recommendation));
        when(recommendation.getStatus()).thenReturn(RecommendationStatus.REJECTED);
        org.assertj.core.api.Assertions.assertThatThrownBy(
                ()->service.transition(merchantId,id,RecommendationStatus.APPROVED))
                .isInstanceOf(RecommendationService.InvalidRecommendationTransitionException.class);
        verify(events,never()).save(any());
        verify(recommendation,never()).transition(any());
    }

}

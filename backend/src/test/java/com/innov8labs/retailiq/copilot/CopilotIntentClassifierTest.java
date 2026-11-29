package com.innov8labs.retailiq.copilot;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import org.junit.jupiter.api.Test;

class CopilotIntentClassifierTest {
    private final CopilotIntentClassifier classifier = new CopilotIntentClassifier();
    private final List<CopilotContext.Fact> facts = List.of(
            new CopilotContext.Fact("recorded_sales_all_time", "100", "dashboard_summary", ""),
            new CopilotContext.Fact("recorded_expenses_all_time", "40", "dashboard_summary", ""),
            new CopilotContext.Fact("recorded_net_all_time", "60", "dashboard_summary", ""),
            new CopilotContext.Fact("outstanding_receivables", "20", "dashboard_summary", ""),
            new CopilotContext.Fact("average_daily_sales_30d", "5", "cash_flow_forecast", ""),
            new CopilotContext.Fact("products_recommended_for_reorder", "2", "product_demand_analysis", ""),
            new CopilotContext.Fact("reorder:SKU-1", "10", "product_demand_analysis", ""));

    @Test void classifiesInventoryAndReturnsRelevantEvidenceKeys() {
        var result = classifier.classify("Which products need reorder?", facts);
        assertThat(result.intent()).isEqualTo(CopilotIntentClassifier.Intent.INVENTORY);
        assertThat(result.evidenceFactKeys()).contains("products_recommended_for_reorder", "reorder:SKU-1")
                .doesNotContain("recorded_sales_all_time");
    }
    @Test void classifiesCashFlowAndSalesQuestions() {
        assertThat(classifier.classify("Explain my cash flow forecast", facts).intent())
                .isEqualTo(CopilotIntentClassifier.Intent.CASH_FLOW);
        assertThat(classifier.classify("How much sales did I make?", facts).intent())
                .isEqualTo(CopilotIntentClassifier.Intent.SALES);
    }
    @Test void fallsBackToGeneralForUnmatchedQuestions() {
        assertThat(classifier.classify("Hello there", facts).intent())
                .isEqualTo(CopilotIntentClassifier.Intent.GENERAL);
    }
}

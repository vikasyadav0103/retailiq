package com.innov8labs.retailiq.copilot;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class CopilotIntentClassifier {
    public Classification classify(String message, List<CopilotContext.Fact> facts) {
        String text = message == null ? "" : message.toLowerCase(Locale.ROOT);
        Intent intent;
        if (has(text, "inventory", "stock", "reorder", "product", "demand")) intent = Intent.INVENTORY;
        else if (has(text, "receivable", "invoice", "customer owes", "collection", "due payment")) intent = Intent.RECEIVABLES;
        else if (has(text, "cash flow", "cashflow", "forecast", "upcoming", "next 30 days")) intent = Intent.CASH_FLOW;
        else if (has(text, "expense", "spending", "cost", "spent")) intent = Intent.EXPENSES;
        else if (has(text, "sales", "revenue", "transactions", "sold")) intent = Intent.SALES;
        else if (has(text, "performance", "summary", "business", "profit", "net")) intent = Intent.PERFORMANCE;
        else intent = Intent.GENERAL;

        List<String> keys = facts.stream().map(CopilotContext.Fact::key).filter(key -> switch (intent) {
            case PERFORMANCE -> List.of("recorded_sales_all_time", "recorded_expenses_all_time",
                    "recorded_net_all_time", "outstanding_receivables").contains(key);
            case SALES -> key.contains("sales");
            case EXPENSES -> key.contains("expenses") || key.contains("net");
            case RECEIVABLES -> key.contains("receivable");
            case CASH_FLOW -> key.contains("30d") || key.contains("receivables");
            case INVENTORY -> key.startsWith("reorder:") || key.contains("demand") || key.contains("reorder");
            case GENERAL -> true;
        }).toList();
        return new Classification(intent, keys);
    }

    private boolean has(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }
    public enum Intent { PERFORMANCE, SALES, EXPENSES, RECEIVABLES, CASH_FLOW, INVENTORY, GENERAL }
    public record Classification(Intent intent, List<String> evidenceFactKeys) {}
}

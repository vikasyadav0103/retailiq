package com.innov8labs.retailiq.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CashFlowForecast(
        UUID merchantId,
        String currencyCode,
        LocalDate generatedOn,
        int historicalWindowDays,
        int forecastHorizonDays,
        BigDecimal averageDailySales,
        BigDecimal averageDailyExpenses,
        BigDecimal expectedReceivables,
        List<DailyProjection> projections,
        List<String> assumptions,
        List<String> limitations) {

    public record DailyProjection(
            LocalDate date,
            BigDecimal expectedSales,
            BigDecimal expectedExpenses,
            BigDecimal receivablesDue,
            BigDecimal projectedNetMovement) {}
}

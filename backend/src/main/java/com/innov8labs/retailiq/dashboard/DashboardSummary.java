package com.innov8labs.retailiq.dashboard;
import java.math.BigDecimal;
import java.util.UUID;
public record DashboardSummary(UUID merchantId,String currencyCode,BigDecimal recordedSales,BigDecimal recordedExpenses,BigDecimal recordedNet,BigDecimal outstandingReceivables,long salesCount,long expenseCount,long openReceivablesCount,long inventoryProductCount,long lowStockProductCount) {}
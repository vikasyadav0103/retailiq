package com.innov8labs.retailiq.dashboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.innov8labs.retailiq.expenses.Expense;
import com.innov8labs.retailiq.expenses.ExpenseRepository;
import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import com.innov8labs.retailiq.receivables.Receivable;
import com.innov8labs.retailiq.receivables.ReceivableRepository;
import com.innov8labs.retailiq.sales.Sale;
import com.innov8labs.retailiq.sales.SaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CashFlowForecastService {
    static final int HISTORICAL_WINDOW_DAYS = 30;
    static final int FORECAST_HORIZON_DAYS = 30;
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final int SCALE = 2;

    private final MerchantRepository merchants;
    private final SaleRepository sales;
    private final ExpenseRepository expenses;
    private final ReceivableRepository receivables;
    private final Clock clock;

    public CashFlowForecastService(MerchantRepository merchants, SaleRepository sales,
            ExpenseRepository expenses, ReceivableRepository receivables, Clock clock) {
        this.merchants = merchants;
        this.sales = sales;
        this.expenses = expenses;
        this.receivables = receivables;
        this.clock = clock;
    }

    public CashFlowForecast forecast(UUID merchantId) {
        if (merchantId == null) throw new IllegalArgumentException("Merchant id is required");
        Merchant merchant = merchants.findById(merchantId)
                .orElseThrow(() -> new MerchantNotFoundException(merchantId));

        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        Instant windowStart = today.minusDays(HISTORICAL_WINDOW_DAYS).atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant windowEnd = today.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        BigDecimal salesTotal = sales.findAllByMerchantIdOrderBySoldAtDesc(merchantId).stream()
                .filter(s -> !s.getSoldAt().isBefore(windowStart) && s.getSoldAt().isBefore(windowEnd))
                .map(Sale::getTotalAmount).reduce(ZERO, BigDecimal::add);
        BigDecimal expenseTotal = expenses.findAllByMerchantIdOrderByIncurredAtDesc(merchantId).stream()
                .filter(e -> !e.getIncurredAt().isBefore(windowStart) && e.getIncurredAt().isBefore(windowEnd))
                .map(Expense::getAmount).reduce(ZERO, BigDecimal::add);

        BigDecimal dailySales = salesTotal.divide(BigDecimal.valueOf(HISTORICAL_WINDOW_DAYS), SCALE, RoundingMode.HALF_UP);
        BigDecimal dailyExpenses = expenseTotal.divide(BigDecimal.valueOf(HISTORICAL_WINDOW_DAYS), SCALE, RoundingMode.HALF_UP);

        Map<LocalDate, BigDecimal> receivablesByDueDate = new HashMap<>();
        BigDecimal expectedReceivables = ZERO;
        for (Receivable receivable : receivables.findAllByMerchantIdOrderByDueDateAsc(merchantId)) {
            if (!"CANCELLED".equalsIgnoreCase(receivable.getStatus())
                    && receivable.getOutstandingAmount() != null
                    && receivable.getOutstandingAmount().signum() > 0
                    && !receivable.getDueDate().isBefore(today)
                    && !receivable.getDueDate().isAfter(today.plusDays(FORECAST_HORIZON_DAYS - 1))) {
                receivablesByDueDate.merge(receivable.getDueDate(), receivable.getOutstandingAmount(), BigDecimal::add);
                expectedReceivables = expectedReceivables.add(receivable.getOutstandingAmount());
            }
        }

        List<CashFlowForecast.DailyProjection> projections = new ArrayList<>();
        for (int day = 0; day < FORECAST_HORIZON_DAYS; day++) {
            LocalDate date = today.plusDays(day);
            BigDecimal due = receivablesByDueDate.getOrDefault(date, ZERO);
            BigDecimal movement = dailySales.subtract(dailyExpenses).add(due);
            projections.add(new CashFlowForecast.DailyProjection(date, dailySales, dailyExpenses, due, movement));
        }

        return new CashFlowForecast(merchantId, merchant.getCurrencyCode(), today,
                HISTORICAL_WINDOW_DAYS, FORECAST_HORIZON_DAYS, dailySales, dailyExpenses,
                expectedReceivables, List.copyOf(projections),
                List.of(
                    "Historical sales and expenses are averaged over the previous 30 complete calendar days, including days with no transactions.",
                    "Recorded sales are assumed to be collected on the sale date; the model does not infer unpaid sale balances.",
                    "Outstanding non-cancelled receivables due within the next 30 days are assumed to be collected in full on their due date.",
                    "No opening bank/cash balance, taxes, fees, financing, owner withdrawals or unrecorded transactions are included."
                ),
                List.of(
                    "This is a directional operating cash movement estimate, not a bank balance or a guarantee of collection.",
                    "If a receivable is also represented in recorded sales, its expected collection may be double-counted.",
                    "A short or sparse transaction history may not represent seasonality, growth or one-off events.",
                    "Receivables overdue before today are excluded from the projection and require separate follow-up."
                ));
    }

    public static class MerchantNotFoundException extends RuntimeException {
        public MerchantNotFoundException(UUID id) { super("Merchant not found: " + id); }
    }
}

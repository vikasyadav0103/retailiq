package com.innov8labs.retailiq.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import com.innov8labs.retailiq.expenses.Expense;
import com.innov8labs.retailiq.expenses.ExpenseRepository;
import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import com.innov8labs.retailiq.receivables.Receivable;
import com.innov8labs.retailiq.receivables.ReceivableRepository;
import com.innov8labs.retailiq.sales.Sale;
import com.innov8labs.retailiq.sales.SaleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CashFlowForecastServiceTest {
    @Autowired CashFlowForecastService forecast;
    @Autowired MerchantRepository merchants;
    @Autowired SaleRepository sales;
    @Autowired ExpenseRepository expenses;
    @Autowired ReceivableRepository receivables;

    @Test
    void projectsThirtyDaysUsingThirtyDayDailyAveragesAndReceivableDueDates() {
        Merchant merchant = merchants.saveAndFlush(new Merchant("Forecast Store", "Owner", "INR"));
        LocalDate today = LocalDate.now(Clock.systemUTC());
        Instant yesterday = today.minusDays(1).atTime(10, 0).toInstant(ZoneOffset.UTC);
        Instant old = today.minusDays(31).atTime(10, 0).toInstant(ZoneOffset.UTC);

        sales.saveAndFlush(new Sale(merchant, "F-SALE-1", yesterday, new BigDecimal("3000.00"), "INR"));
        sales.saveAndFlush(new Sale(merchant, "F-SALE-OLD", old, new BigDecimal("9000.00"), "INR"));
        expenses.saveAndFlush(new Expense(merchant, "RENT", new BigDecimal("1500.00"), "INR", yesterday));
        receivables.saveAndFlush(new Receivable(merchant, "F-INV-DUE", new BigDecimal("600.00"),
                new BigDecimal("400.00"), "INR", today.plusDays(2)));
        receivables.saveAndFlush(new Receivable(merchant, "F-INV-LATE", new BigDecimal("200.00"),
                new BigDecimal("200.00"), "INR", today.minusDays(1)));
        receivables.saveAndFlush(new Receivable(merchant, "F-INV-FAR", new BigDecimal("500.00"),
                new BigDecimal("500.00"), "INR", today.plusDays(40)));

        CashFlowForecast result = forecast.forecast(merchant.getId());
        assertThat(result.projections()).hasSize(30);
        assertThat(result.averageDailySales()).isEqualByComparingTo("100.00");
        assertThat(result.averageDailyExpenses()).isEqualByComparingTo("50.00");
        assertThat(result.expectedReceivables()).isEqualByComparingTo("400.00");
        assertThat(result.projections().get(0).projectedNetMovement()).isEqualByComparingTo("50.00");
        assertThat(result.projections().get(2).receivablesDue()).isEqualByComparingTo("400.00");
        assertThat(result.projections().get(2).projectedNetMovement()).isEqualByComparingTo("450.00");
        assertThat(result.assumptions()).isNotEmpty();
        assertThat(result.limitations()).isNotEmpty();
    }

    @Test
    void returnsZeroMovementForMerchantWithoutHistoryOrReceivables() {
        Merchant merchant = merchants.saveAndFlush(new Merchant("Empty Forecast Store", "Owner", "INR"));
        CashFlowForecast result = forecast.forecast(merchant.getId());
        assertThat(result.averageDailySales()).isEqualByComparingTo("0.00");
        assertThat(result.averageDailyExpenses()).isEqualByComparingTo("0.00");
        assertThat(result.expectedReceivables()).isEqualByComparingTo("0");
        assertThat(result.projections()).allSatisfy(day ->
                assertThat(day.projectedNetMovement()).isEqualByComparingTo("0.00"));
    }

    @Test
    void rejectsUnknownMerchant() {
        assertThatThrownBy(() -> forecast.forecast(UUID.randomUUID()))
                .isInstanceOf(CashFlowForecastService.MerchantNotFoundException.class);
    }
}

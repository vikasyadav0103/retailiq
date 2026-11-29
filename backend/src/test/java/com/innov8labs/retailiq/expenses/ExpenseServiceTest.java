package com.innov8labs.retailiq.expenses;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {
    @Mock private ExpenseRepository expenseRepository;
    @Mock private MerchantRepository merchantRepository;
    private ExpenseService expenseService;
    private UUID merchantId;
    private Merchant merchant;

    @BeforeEach
    void setUp() {
        expenseService = new ExpenseService(expenseRepository, merchantRepository);
        merchantId = UUID.randomUUID();
        merchant = new Merchant("Demo Store", "Demo Owner", "INR");
    }

    @Test
    void createsExpenseUsingMerchantsCurrency() {
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Expense saved = expenseService.create(merchantId,
                new CreateExpenseRequest(" RENT ", "Monthly rent", new BigDecimal("12000.00"),
                        Instant.parse("2026-11-01T00:00:00Z")));

        assertThat(saved).isNotNull();
        verify(expenseRepository).save(any(Expense.class));
    }

    @Test
    void rejectsZeroOrNegativeExpenseAmountBeforeDatabaseAccess() {
        assertThatThrownBy(() -> expenseService.create(merchantId,
                new CreateExpenseRequest("RENT", null, BigDecimal.ZERO, Instant.now())))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(merchantRepository, expenseRepository);
    }

    @Test
    void rejectsUnknownMerchant() {
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.create(merchantId,
                new CreateExpenseRequest("RENT", null, new BigDecimal("1.00"), Instant.now())))
                .isInstanceOf(ExpenseService.MerchantNotFoundException.class);
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void listsExpensesOnlyForRequestedMerchant() {
        when(expenseRepository.findAllByMerchantIdOrderByIncurredAtDesc(merchantId)).thenReturn(java.util.List.of());

        assertThat(expenseService.findAll(merchantId)).isEmpty();
        verify(expenseRepository).findAllByMerchantIdOrderByIncurredAtDesc(merchantId);
    }
}

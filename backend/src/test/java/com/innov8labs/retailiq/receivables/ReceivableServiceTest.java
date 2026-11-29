package com.innov8labs.retailiq.receivables;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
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
class ReceivableServiceTest {
    @Mock private ReceivableRepository receivableRepository;
    @Mock private MerchantRepository merchantRepository;
    private ReceivableService receivableService;
    private UUID merchantId;
    private Merchant merchant;

    @BeforeEach
    void setUp() {
        receivableService = new ReceivableService(receivableRepository, merchantRepository);
        merchantId = UUID.randomUUID();
        merchant = new Merchant("Demo Store", "Demo Owner", "INR");
    }

    @Test
    void createsFullOutstandingInvoiceUsingMerchantCurrency() {
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(receivableRepository.existsByMerchantIdAndInvoiceNumber(merchantId, "INV-100")).thenReturn(false);
        when(receivableRepository.save(any(Receivable.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Receivable saved = receivableService.create(merchantId,
                new CreateReceivableRequest(" INV-100 ", "Local Customer", new BigDecimal("2500.00"),
                        LocalDate.of(2026, 12, 15)));

        assertThat(saved.getOutstandingAmount()).isEqualByComparingTo("2500.00");
        verify(receivableRepository).save(any(Receivable.class));
    }

    @Test
    void rejectsDuplicateInvoiceForMerchant() {
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(receivableRepository.existsByMerchantIdAndInvoiceNumber(merchantId, "INV-100")).thenReturn(true);

        assertThatThrownBy(() -> receivableService.create(merchantId,
                new CreateReceivableRequest("INV-100", null, new BigDecimal("100.00"),
                        LocalDate.of(2026, 12, 15))))
                .isInstanceOf(ReceivableService.DuplicateInvoiceException.class);
        verify(receivableRepository, never()).save(any());
    }

    @Test
    void rejectsNonPositiveAmountBeforeDatabaseAccess() {
        assertThatThrownBy(() -> receivableService.create(merchantId,
                new CreateReceivableRequest("INV-100", null, BigDecimal.ZERO, LocalDate.now())))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(merchantRepository, receivableRepository);
    }

    @Test
    void rejectsUnknownMerchant() {
        when(merchantRepository.findById(merchantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> receivableService.create(merchantId,
                new CreateReceivableRequest("INV-100", null, new BigDecimal("100.00"),
                        LocalDate.of(2026, 12, 15))))
                .isInstanceOf(ReceivableService.MerchantNotFoundException.class);
        verify(receivableRepository, never()).save(any());
    }

    @Test
    void listsReceivablesForRequestedMerchant() {
        when(receivableRepository.findAllByMerchantIdOrderByDueDateAsc(merchantId)).thenReturn(java.util.List.of());

        assertThat(receivableService.findAll(merchantId)).isEmpty();
        verify(receivableRepository).findAllByMerchantIdOrderByDueDateAsc(merchantId);
    }
}

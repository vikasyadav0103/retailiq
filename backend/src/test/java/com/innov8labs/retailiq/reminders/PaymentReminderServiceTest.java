package com.innov8labs.retailiq.reminders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import com.innov8labs.retailiq.receivables.Receivable;
import com.innov8labs.retailiq.receivables.ReceivableRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentReminderServiceTest {
 @Mock MerchantRepository merchants; @Mock ReceivableRepository receivables;
 @Mock PaymentReminderRepository reminders; @Mock PaymentReminderEventRepository events;
 PaymentReminderService service; UUID merchantId; Clock clock=Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"),ZoneOffset.UTC);
 @BeforeEach void setUp(){merchantId=UUID.randomUUID();service=new PaymentReminderService(merchants,receivables,reminders,events,clock);}
 @Test void generatesOverdueAndDueSoonDraftsIdempotently(){
  when(merchants.existsById(merchantId)).thenReturn(true);
  Receivable overdue=receivable(UUID.randomUUID(),"INV-OLD",LocalDate.of(2026,11,20));
  Receivable dueSoon=receivable(UUID.randomUUID(),"INV-SOON",LocalDate.of(2026,12,2));
  when(receivables.findAllByMerchantIdOrderByDueDateAsc(merchantId)).thenReturn(List.of(overdue,dueSoon));
  when(reminders.findByMerchantIdAndReceivableIdAndReminderType(eq(merchantId),any(),any())).thenReturn(Optional.empty());
  when(reminders.save(any(PaymentReminder.class))).thenAnswer(i->i.getArgument(0));
  when(reminders.findAllByMerchantIdOrderByDueDateAscCreatedAtDesc(merchantId)).thenReturn(List.of());
  assertThat(service.refresh(merchantId)).isEmpty();
  verify(reminders,times(2)).save(any(PaymentReminder.class));
  verify(events,times(2)).save(any(PaymentReminderEvent.class));
 }
 @Test void invalidTransitionIsRejected(){
  UUID id=UUID.randomUUID();PaymentReminder reminder=mock(PaymentReminder.class);
  when(merchants.existsById(merchantId)).thenReturn(true);
  when(reminders.findByIdAndMerchantId(id,merchantId)).thenReturn(Optional.of(reminder));
  when(reminder.getStatus()).thenReturn(ReminderStatus.APPROVED);
  org.assertj.core.api.Assertions.assertThatThrownBy(()->service.transition(merchantId,id,ReminderStatus.REJECTED))
    .isInstanceOf(PaymentReminderService.InvalidReminderTransitionException.class);
  verify(events,never()).save(any());
 }
 @Test void unknownMerchantIsRejectedBeforeReadingReceivables(){
  when(merchants.existsById(merchantId)).thenReturn(false);
  org.assertj.core.api.Assertions.assertThatThrownBy(()->service.refresh(merchantId))
    .isInstanceOf(PaymentReminderService.ReminderMerchantNotFoundException.class);
  verifyNoInteractions(receivables,reminders,events);
 }
 private Receivable receivable(UUID id,String invoice,LocalDate due){
  Receivable r=mock(Receivable.class);when(r.getId()).thenReturn(id);when(r.getInvoiceNumber()).thenReturn(invoice);
  when(r.getCustomerName()).thenReturn("Customer");when(r.getOutstandingAmount()).thenReturn(new BigDecimal("1250.00"));
  when(r.getCurrencyCode()).thenReturn("INR");when(r.getDueDate()).thenReturn(due);when(r.getStatus()).thenReturn("OPEN");return r;
 }
}

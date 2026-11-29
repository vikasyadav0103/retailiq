package com.innov8labs.retailiq.reminders;
import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface PaymentReminderEventRepository extends JpaRepository<PaymentReminderEvent,UUID>{
 List<PaymentReminderEvent> findAllByMerchantIdAndReminderIdOrderByOccurredAtAsc(UUID merchantId,UUID reminderId);
}

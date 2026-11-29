package com.innov8labs.retailiq.reminders;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentReminderRepository extends JpaRepository<PaymentReminder, UUID> {
    List<PaymentReminder> findAllByMerchantIdOrderByDueDateAscCreatedAtDesc(UUID merchantId);
    Optional<PaymentReminder> findByIdAndMerchantId(UUID id, UUID merchantId);
    Optional<PaymentReminder> findByMerchantIdAndReceivableIdAndReminderType(
            UUID merchantId, UUID receivableId, ReminderType type);
}

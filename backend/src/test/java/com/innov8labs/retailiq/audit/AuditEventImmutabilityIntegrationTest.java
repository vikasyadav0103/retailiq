package com.innov8labs.retailiq.audit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import com.innov8labs.retailiq.merchant.Merchant;
import com.innov8labs.retailiq.merchant.MerchantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuditEventImmutabilityIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired MerchantRepository merchants;

    @Test
    void recommendationAuditEventsCannotBeUpdatedOrDeleted() {
        UUID merchantId = createMerchant();
        UUID recommendationId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO retailiq.recommendations
                (id, merchant_id, recommendation_key, category, priority, priority_rank,
                 title, description, evidence_json, status)
                VALUES (?, ?, 'AUDIT_TEST', 'TEST', 'P2', 2, 'Audit test',
                        'Synthetic audit immutability test', '{}', 'PENDING')
                """, recommendationId, merchantId);
        jdbc.update("""
                INSERT INTO retailiq.recommendation_events
                (id, merchant_id, recommendation_id, event_type, from_status, to_status, actor_type)
                VALUES (?, ?, ?, 'GENERATED', NULL, 'PENDING', 'TEST')
                """, eventId, merchantId, recommendationId);

        assertThatThrownBy(() -> jdbc.update(
                "UPDATE retailiq.recommendation_events SET event_type='TAMPERED' WHERE id=?", eventId))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update(
                "DELETE FROM retailiq.recommendation_events WHERE id=?", eventId))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void paymentReminderAuditEventsCannotBeUpdatedOrDeleted() {
        UUID merchantId = createMerchant();
        UUID receivableId = UUID.randomUUID();
        UUID reminderId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO retailiq.receivables
                (id, merchant_id, invoice_number, customer_name, amount, outstanding_amount,
                 currency_code, due_date, status)
                VALUES (?, ?, 'AUDIT-REM-1', 'Synthetic Customer', 100, 100,
                        'INR', CURRENT_DATE, 'OPEN')
                """, receivableId, merchantId);
        jdbc.update("""
                INSERT INTO retailiq.payment_reminders
                (id, merchant_id, receivable_id, invoice_number, customer_name,
                 outstanding_amount, currency_code, due_date, reminder_type, subject, message_body, status)
                VALUES (?, ?, ?, 'AUDIT-REM-1', 'Synthetic Customer', 100,
                        'INR', CURRENT_DATE, 'DUE_SOON', 'Test', 'Synthetic test', 'PENDING')
                """, reminderId, merchantId, receivableId);
        jdbc.update("""
                INSERT INTO retailiq.payment_reminder_events
                (id, merchant_id, reminder_id, event_type, from_status, to_status, actor_type)
                VALUES (?, ?, ?, 'DRAFT_GENERATED_TEST', NULL, 'PENDING', 'TEST')
                """, eventId, merchantId, reminderId);

        assertThatThrownBy(() -> jdbc.update(
                "UPDATE retailiq.payment_reminder_events SET event_type='TAMPERED' WHERE id=?", eventId))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update(
                "DELETE FROM retailiq.payment_reminder_events WHERE id=?", eventId))
                .isInstanceOf(DataAccessException.class);
    }

    private UUID createMerchant() {
        return merchants.saveAndFlush(new Merchant("Audit Test Store", "Test Owner", "INR")).getId();
    }
}

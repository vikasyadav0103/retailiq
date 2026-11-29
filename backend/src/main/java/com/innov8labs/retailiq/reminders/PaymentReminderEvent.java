package com.innov8labs.retailiq.reminders;
import java.time.Instant; import java.util.UUID; import jakarta.persistence.*; import com.innov8labs.retailiq.security.AuditActor;
@Entity @Table(name="payment_reminder_events",schema="retailiq")
public class PaymentReminderEvent {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="merchant_id",nullable=false) private UUID merchantId;
 @Column(name="reminder_id",nullable=false) private UUID reminderId;
 @Column(name="event_type",nullable=false,length=30) private String eventType;
 @Column(name="from_status",length=20) private String fromStatus;
 @Column(name="to_status",nullable=false,length=20) private String toStatus;
 @Column(name="actor_type",nullable=false,length=30) private String actorType;
 @Column(name="actor_user_id") private UUID actorUserId;
 @Column(name="occurred_at",nullable=false) private Instant occurredAt=Instant.now();
 protected PaymentReminderEvent(){}
 public PaymentReminderEvent(UUID merchantId,UUID reminderId,String type,String from,String to){this.merchantId=merchantId;this.reminderId=reminderId;eventType=type;fromStatus=from;toStatus=to;this.actorUserId=AuditActor.currentUserId();this.actorType=AuditActor.actorType();}
 public UUID getId(){return id;} public UUID getMerchantId(){return merchantId;} public UUID getReminderId(){return reminderId;}
 public String getEventType(){return eventType;} public String getFromStatus(){return fromStatus;} public String getToStatus(){return toStatus;}
 public String getActorType(){return actorType;} public UUID getActorUserId(){return actorUserId;} public Instant getOccurredAt(){return occurredAt;}
}

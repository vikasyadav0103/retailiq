package com.innov8labs.retailiq.recommendations;
import java.time.Instant; import java.util.UUID; import jakarta.persistence.*; import com.innov8labs.retailiq.security.AuditActor;
@Entity @Table(name="recommendation_events",schema="retailiq")
public class RecommendationEvent {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="merchant_id",nullable=false) private UUID merchantId;
 @Column(name="recommendation_id",nullable=false) private UUID recommendationId;
 @Column(name="event_type",nullable=false,length=30) private String eventType;
 @Column(name="from_status",length=20) private String fromStatus;
 @Column(name="to_status",nullable=false,length=20) private String toStatus;
 @Column(name="actor_type",nullable=false,length=30) private String actorType;
 @Column(name="actor_user_id") private UUID actorUserId;
 @Column(name="occurred_at",nullable=false) private Instant occurredAt=Instant.now();
 protected RecommendationEvent(){}
 public RecommendationEvent(UUID merchantId,UUID recommendationId,String eventType,String fromStatus,String toStatus){this.merchantId=merchantId;this.recommendationId=recommendationId;this.eventType=eventType;this.fromStatus=fromStatus;this.toStatus=toStatus;this.actorUserId=AuditActor.currentUserId();this.actorType=AuditActor.actorType();}
 public UUID getId(){return id;} public UUID getMerchantId(){return merchantId;} public UUID getRecommendationId(){return recommendationId;}
 public String getEventType(){return eventType;} public String getFromStatus(){return fromStatus;} public String getToStatus(){return toStatus;}
 public String getActorType(){return actorType;} public UUID getActorUserId(){return actorUserId;} public Instant getOccurredAt(){return occurredAt;}
}

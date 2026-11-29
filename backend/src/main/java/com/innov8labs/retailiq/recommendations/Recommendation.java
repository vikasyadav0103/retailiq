package com.innov8labs.retailiq.recommendations;
import java.time.Instant; import java.util.UUID; import jakarta.persistence.*;
@Entity @Table(name="recommendations",schema="retailiq",uniqueConstraints=@UniqueConstraint(name="uk_recommendations_merchant_key",columnNames={"merchant_id","recommendation_key"}))
public class Recommendation {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="merchant_id",nullable=false) private UUID merchantId;
 @Column(name="recommendation_key",nullable=false,length=180) private String recommendationKey;
 @Column(nullable=false,length=40) private String category;
 @Column(nullable=false,length=12) private String priority;
 @Column(name="priority_rank",nullable=false) private int priorityRank;
 @Column(nullable=false,length=180) private String title;
 @Column(nullable=false,length=2000) private String description;
 @Column(name="evidence_json",nullable=false,columnDefinition="TEXT") private String evidenceJson;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private RecommendationStatus status=RecommendationStatus.PENDING;
 @Column(name="created_at",nullable=false) private Instant createdAt=Instant.now();
 @Column(name="updated_at",nullable=false) private Instant updatedAt=Instant.now();
 protected Recommendation(){}
 public Recommendation(UUID merchantId,String key,String category,String priority,int rank,String title,String description,String evidence){
  this.merchantId=merchantId;this.recommendationKey=key;this.category=category;this.priority=priority;this.priorityRank=rank;this.title=title;this.description=description;this.evidenceJson=evidence;
 }
 public void refresh(String category,String priority,int rank,String title,String description,String evidence){this.category=category;this.priority=priority;this.priorityRank=rank;this.title=title;this.description=description;this.evidenceJson=evidence;this.updatedAt=Instant.now();}
 public void transition(RecommendationStatus next){this.status=next;this.updatedAt=Instant.now();}
 public UUID getId(){return id;} public UUID getMerchantId(){return merchantId;} public String getRecommendationKey(){return recommendationKey;}
 public String getCategory(){return category;} public String getPriority(){return priority;} public int getPriorityRank(){return priorityRank;}
 public String getTitle(){return title;} public String getDescription(){return description;} public String getEvidenceJson(){return evidenceJson;}
 public RecommendationStatus getStatus(){return status;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}

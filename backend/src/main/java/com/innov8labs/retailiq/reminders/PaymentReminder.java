package com.innov8labs.retailiq.reminders;

import java.time.*;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "payment_reminders", schema = "retailiq",
        uniqueConstraints = @UniqueConstraint(name = "uk_payment_reminders_merchant_receivable_type",
                columnNames = {"merchant_id", "receivable_id", "reminder_type"}))
public class PaymentReminder {
 @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
 @Column(name="merchant_id",nullable=false) private UUID merchantId;
 @Column(name="receivable_id",nullable=false) private UUID receivableId;
 @Column(name="invoice_number",nullable=false,length=80) private String invoiceNumber;
 @Column(name="customer_name",length=160) private String customerName;
 @Column(name="outstanding_amount",nullable=false,precision=19,scale=4) private java.math.BigDecimal outstandingAmount;
 @Column(name="currency_code",nullable=false,length=3) private String currencyCode;
 @Column(name="due_date",nullable=false) private LocalDate dueDate;
 @Enumerated(EnumType.STRING) @Column(name="reminder_type",nullable=false,length=20) private ReminderType reminderType;
 @Column(name="subject",nullable=false,length=180) private String subject;
 @Column(name="message_body",nullable=false,length=3000) private String messageBody;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ReminderStatus status=ReminderStatus.PENDING;
 @Column(name="created_at",nullable=false) private Instant createdAt=Instant.now();
 @Column(name="updated_at",nullable=false) private Instant updatedAt=Instant.now();
 @Column(name="generation_mode",nullable=false,length=12) private String generationMode="TEMPLATE";
 protected PaymentReminder(){}
 public PaymentReminder(UUID merchantId,UUID receivableId,String invoiceNumber,String customerName,java.math.BigDecimal amount,String currency,LocalDate dueDate,ReminderType type,String subject,String body){
  this.merchantId=merchantId;this.receivableId=receivableId;this.invoiceNumber=invoiceNumber;this.customerName=customerName;this.outstandingAmount=amount;this.currencyCode=currency;this.dueDate=dueDate;this.reminderType=type;this.subject=subject;this.messageBody=body;
 }
 public void refresh(String customerName,java.math.BigDecimal amount,LocalDate dueDate,String subject,String body){this.customerName=customerName;this.outstandingAmount=amount;this.dueDate=dueDate;this.subject=subject;this.messageBody=body;this.updatedAt=Instant.now();}
 public void editDraft(String subject,String body){this.subject=subject;this.messageBody=body;this.updatedAt=Instant.now();}
 public void setGeneratedCopy(String subject,String body,String mode){this.subject=subject;this.messageBody=body;this.generationMode=mode;this.updatedAt=Instant.now();}
 public void transition(ReminderStatus next){this.status=next;this.updatedAt=Instant.now();}
 public UUID getId(){return id;} public UUID getMerchantId(){return merchantId;} public UUID getReceivableId(){return receivableId;}
 public String getInvoiceNumber(){return invoiceNumber;} public String getCustomerName(){return customerName;} public java.math.BigDecimal getOutstandingAmount(){return outstandingAmount;}
 public String getCurrencyCode(){return currencyCode;} public LocalDate getDueDate(){return dueDate;} public ReminderType getReminderType(){return reminderType;}
 public String getSubject(){return subject;} public String getMessageBody(){return messageBody;} public String getGenerationMode(){return generationMode;} public ReminderStatus getStatus(){return status;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}

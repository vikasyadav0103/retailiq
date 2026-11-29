package com.innov8labs.retailiq.reminders;
import java.time.*; import java.time.temporal.ChronoUnit; import java.util.*;
import com.innov8labs.retailiq.merchant.MerchantRepository; import com.innov8labs.retailiq.receivables.*;
import org.springframework.stereotype.Service; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.transaction.annotation.Transactional;
@Service @Transactional
public class PaymentReminderService {
 private final MerchantRepository merchants; private final ReceivableRepository receivables; private final PaymentReminderRepository reminders; private final PaymentReminderEventRepository events; private final Clock clock; private final ReminderCopyGenerator copyGenerator;
 @Autowired public PaymentReminderService(MerchantRepository m,ReceivableRepository r,PaymentReminderRepository p,PaymentReminderEventRepository e,ReminderCopyGenerator g){this(m,r,p,e,Clock.systemUTC(),g);}
 PaymentReminderService(MerchantRepository m,ReceivableRepository r,PaymentReminderRepository p,PaymentReminderEventRepository e,Clock c){this(m,r,p,e,c,new ReminderCopyGenerator(new com.innov8labs.retailiq.copilot.DisabledLlmProvider()));}
 PaymentReminderService(MerchantRepository m,ReceivableRepository r,PaymentReminderRepository p,PaymentReminderEventRepository e,Clock c,ReminderCopyGenerator g){merchants=m;receivables=r;reminders=p;events=e;clock=c;copyGenerator=g;}
 @Transactional(readOnly=true) public List<ReminderView> list(UUID merchantId){requireMerchant(merchantId);return reminders.findAllByMerchantIdOrderByDueDateAscCreatedAtDesc(merchantId).stream().map(this::view).toList();}
 public List<ReminderView> refresh(UUID merchantId){
  requireMerchant(merchantId);LocalDate today=LocalDate.now(clock);
  for(Receivable r:receivables.findAllByMerchantIdOrderByDueDateAsc(merchantId)){
   if(r.getOutstandingAmount()==null||r.getOutstandingAmount().signum()<=0||"CANCELLED".equals(r.getStatus())||"PAID".equals(r.getStatus()))continue;
   ReminderType type=r.getDueDate().isBefore(today)?ReminderType.OVERDUE:
     (!r.getDueDate().isAfter(today.plusDays(3))?ReminderType.DUE_SOON:null);
   if(type==null)continue;
   String customer= r.getCustomerName()==null||r.getCustomerName().isBlank()?"there":r.getCustomerName().trim();
   String amount=java.text.NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(r.getOutstandingAmount())+" "+r.getCurrencyCode();
   long days=ChronoUnit.DAYS.between(today,r.getDueDate());
   String subject=type==ReminderType.OVERDUE?"Payment follow-up for invoice "+r.getInvoiceNumber():"Upcoming payment due for invoice "+r.getInvoiceNumber();
   String body=type==ReminderType.OVERDUE
     ?"Hello "+customer+",\n\nThis is a polite follow-up regarding invoice "+r.getInvoiceNumber()+" for "+amount+", which was due on "+r.getDueDate()+". Our records show this amount is still outstanding. If payment has already been made, please disregard this message or share the payment reference so we can update our records.\n\nThank you."
     :"Hello "+customer+",\n\nA friendly reminder that invoice "+r.getInvoiceNumber()+" for "+amount+" is due on "+r.getDueDate()+" (in "+days+" day"+(days==1?"":"s")+"). Please let us know if you need a copy of the invoice.\n\nThank you.";
   PaymentReminder existing=reminders.findByMerchantIdAndReceivableIdAndReminderType(merchantId,r.getId(),type).orElse(null);
   if(existing==null){
    ReminderCopyGenerator.Copy copy=copyGenerator.generate(new ReminderCopyGenerator.Facts(r.getInvoiceNumber(),r.getCustomerName(),r.getOutstandingAmount(),r.getCurrencyCode(),r.getDueDate(),type),subject,body);
    PaymentReminder saved=reminders.save(new PaymentReminder(merchantId,r.getId(),r.getInvoiceNumber(),r.getCustomerName(),r.getOutstandingAmount(),r.getCurrencyCode(),r.getDueDate(),type,copy.subject(),copy.body()));
    saved.setGeneratedCopy(copy.subject(),copy.body(),copy.generationMode());
    events.save(new PaymentReminderEvent(merchantId,saved.getId(),"DRAFT_GENERATED_"+copy.generationMode(),null,ReminderStatus.PENDING.name()));
   } else if(existing.getStatus()==ReminderStatus.PENDING){
    ReminderCopyGenerator.Copy copy=copyGenerator.generate(new ReminderCopyGenerator.Facts(r.getInvoiceNumber(),r.getCustomerName(),r.getOutstandingAmount(),r.getCurrencyCode(),r.getDueDate(),type),subject,body);
    existing.refresh(r.getCustomerName(),r.getOutstandingAmount(),r.getDueDate(),copy.subject(),copy.body());
    existing.setGeneratedCopy(copy.subject(),copy.body(),copy.generationMode());
    events.save(new PaymentReminderEvent(merchantId,existing.getId(),"DRAFT_REFRESHED_"+copy.generationMode(),"PENDING","PENDING"));
   }
  }
  return list(merchantId);
 }
 public ReminderView editDraft(UUID merchantId,UUID id,String subject,String body){
  requireMerchant(merchantId);PaymentReminder r=reminders.findByIdAndMerchantId(id,merchantId).orElseThrow(()->new ReminderNotFoundException(id));
  if(r.getStatus()!=ReminderStatus.PENDING)throw new InvalidReminderTransitionException(r.getStatus(),ReminderStatus.APPROVED);
  if(subject==null||subject.isBlank()||subject.length()>180)throw new IllegalArgumentException("Subject must contain 1 to 180 characters");
  if(body==null||body.isBlank()||body.length()>3000)throw new IllegalArgumentException("Message must contain 1 to 3000 characters");
  r.editDraft(subject.trim(),body.trim());events.save(new PaymentReminderEvent(merchantId,id,"DRAFT_EDITED","PENDING","PENDING"));return view(r);
 }
 public ReminderView transition(UUID merchantId,UUID id,ReminderStatus next){
  requireMerchant(merchantId);PaymentReminder r=reminders.findByIdAndMerchantId(id,merchantId).orElseThrow(()->new ReminderNotFoundException(id));
  if(r.getStatus()!=ReminderStatus.PENDING||(next!=ReminderStatus.APPROVED&&next!=ReminderStatus.REJECTED))throw new InvalidReminderTransitionException(r.getStatus(),next);
  ReminderStatus old=r.getStatus();r.transition(next);events.save(new PaymentReminderEvent(merchantId,id,next.name(),old.name(),next.name()));return view(r);
 }
 @Transactional(readOnly=true) public List<ReminderEventView> history(UUID merchantId,UUID id){requireMerchant(merchantId);reminders.findByIdAndMerchantId(id,merchantId).orElseThrow(()->new ReminderNotFoundException(id));return events.findAllByMerchantIdAndReminderIdOrderByOccurredAtAsc(merchantId,id).stream().map(e->new ReminderEventView(e.getEventType(),e.getFromStatus(),e.getToStatus(),e.getActorType(),e.getActorUserId(),e.getOccurredAt())).toList();}
 private ReminderView view(PaymentReminder r){return new ReminderView(r.getId(),r.getReceivableId(),r.getInvoiceNumber(),r.getCustomerName(),r.getOutstandingAmount(),r.getCurrencyCode(),r.getDueDate(),r.getReminderType(),r.getSubject(),r.getMessageBody(),r.getGenerationMode(),r.getStatus(),r.getCreatedAt(),r.getUpdatedAt());}
 private void requireMerchant(UUID id){if(id==null)throw new IllegalArgumentException("Merchant id is required");if(!merchants.existsById(id))throw new ReminderMerchantNotFoundException(id);}
 public record ReminderView(UUID id,UUID receivableId,String invoiceNumber,String customerName,java.math.BigDecimal outstandingAmount,String currencyCode,LocalDate dueDate,ReminderType reminderType,String subject,String messageBody,String generationMode,ReminderStatus status,Instant createdAt,Instant updatedAt){}
 public record ReminderEventView(String eventType,String fromStatus,String toStatus,String actorType,UUID actorUserId,Instant occurredAt){}
 public static class ReminderMerchantNotFoundException extends RuntimeException{public ReminderMerchantNotFoundException(UUID id){super("Merchant not found: "+id);}}
 public static class ReminderNotFoundException extends RuntimeException{public ReminderNotFoundException(UUID id){super("Payment reminder not found: "+id);}}
 public static class InvalidReminderTransitionException extends RuntimeException{public InvalidReminderTransitionException(ReminderStatus from,ReminderStatus to){super("Invalid reminder transition: "+from+" -> "+to);}}
}

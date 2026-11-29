package com.innov8labs.retailiq.reminders;
import java.util.*; import jakarta.validation.Valid; import jakarta.validation.constraints.*; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/merchants/{merchantId}/payment-reminders") @CrossOrigin(origins="${retailiq.frontend-origin:http://localhost:5173}")
public class PaymentReminderApiController{
 private final PaymentReminderService service; public PaymentReminderApiController(PaymentReminderService s){service=s;}
 @GetMapping public List<PaymentReminderService.ReminderView> list(@PathVariable UUID merchantId){return service.list(merchantId);}
 @PostMapping("/refresh") public List<PaymentReminderService.ReminderView> refresh(@PathVariable UUID merchantId){return service.refresh(merchantId);}
 @PatchMapping("/{reminderId}") public PaymentReminderService.ReminderView edit(@PathVariable UUID merchantId,@PathVariable UUID reminderId,@Valid @RequestBody EditReminderRequest request){return service.editDraft(merchantId,reminderId,request.subject(),request.messageBody());}
 @PostMapping("/{reminderId}/approve") public PaymentReminderService.ReminderView approve(@PathVariable UUID merchantId,@PathVariable UUID reminderId){return service.transition(merchantId,reminderId,ReminderStatus.APPROVED);}
 @PostMapping("/{reminderId}/reject") public PaymentReminderService.ReminderView reject(@PathVariable UUID merchantId,@PathVariable UUID reminderId){return service.transition(merchantId,reminderId,ReminderStatus.REJECTED);}
 @GetMapping("/{reminderId}/history") public List<PaymentReminderService.ReminderEventView> history(@PathVariable UUID merchantId,@PathVariable UUID reminderId){return service.history(merchantId,reminderId);}
 public record EditReminderRequest(@NotBlank @Size(max=180) String subject,@NotBlank @Size(max=3000) String messageBody){}
}

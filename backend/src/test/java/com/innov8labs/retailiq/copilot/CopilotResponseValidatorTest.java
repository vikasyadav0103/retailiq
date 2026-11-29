package com.innov8labs.retailiq.copilot;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
class CopilotResponseValidatorTest {
 private final CopilotResponseValidator validator=new CopilotResponseValidator();
 @Test void acceptsBoundedExplanatoryAnswer(){assertThat(validator.validate("Recorded sales exceeded expenses.").accepted()).isTrue();}
 @Test void rejectsClaimsThatExternalActionWasExecuted(){assertThat(validator.validate("I have sent the payment reminder.").reason()).isEqualTo("UNAPPROVED_ACTION_CLAIM");}
 @Test void rejectsPassiveClaimsThatExternalActionWasExecuted(){
  for(String answer : new String[]{"The reminder was sent.","The payment has been transferred.","Inventory was updated."})
   assertThat(validator.validate(answer).reason()).as(answer).isEqualTo("UNAPPROVED_ACTION_CLAIM");
 }
 @Test void rejectsUnsupportedBalanceClaims(){assertThat(validator.validate("Your current bank balance is INR 50,000.").reason()).isEqualTo("UNSUPPORTED_BALANCE_CLAIM");}
 @Test void rejectsEmptyAndOversizedResponses(){assertThat(validator.validate(" ").reason()).isEqualTo("EMPTY_RESPONSE");assertThat(validator.validate("x".repeat(8001)).reason()).isEqualTo("RESPONSE_TOO_LONG");}
}
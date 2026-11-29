package com.innov8labs.retailiq.reminders;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.innov8labs.retailiq.copilot.LlmProvider;
import org.junit.jupiter.api.Test;
class ReminderCopyGeneratorTest {
 @Test void acceptsGeneratedCopyOnlyWhenVerifiedInvoiceFactsAreIncluded(){
  LlmProvider provider=mock(LlmProvider.class);
  when(provider.generate(any())).thenReturn(new LlmProvider.ProviderResponse(true,"openai",
   "{\"subject\":\"Payment reminder INV-900\",\"messageBody\":\"Please arrange INR 1250.00 for invoice INV-900 by 2026-12-02.\"}",null));
  ReminderCopyGenerator generator=new ReminderCopyGenerator(provider);
  var copy=generator.generate(facts(),"Fallback subject","Fallback body");
  assertThat(copy.generationMode()).isEqualTo("LLM");
  assertThat(copy.body()).contains("1250.00","INR","2026-12-02","INV-900");
 }
 @Test void fallsBackWhenModelOmitsAnImmutableInvoiceFact(){
  LlmProvider provider=mock(LlmProvider.class);
  when(provider.generate(any())).thenReturn(new LlmProvider.ProviderResponse(true,"openai",
   "{\"subject\":\"Payment reminder\",\"messageBody\":\"Please pay the invoice soon.\"}",null));
  var copy=new ReminderCopyGenerator(provider).generate(facts(),"Fallback subject","Fallback body");
  assertThat(copy.generationMode()).isEqualTo("TEMPLATE");
  assertThat(copy.body()).isEqualTo("Fallback body");
 }
 @Test void fallsBackWhenProviderIsDisabled(){
  LlmProvider provider=mock(LlmProvider.class);
  when(provider.generate(any())).thenReturn(new LlmProvider.ProviderResponse(false,"none",null,"disabled"));
  var copy=new ReminderCopyGenerator(provider).generate(facts(),"Fallback subject","Fallback body");
  assertThat(copy.generationMode()).isEqualTo("TEMPLATE");
 }
 private ReminderCopyGenerator.Facts facts(){return new ReminderCopyGenerator.Facts("INV-900","Customer",new BigDecimal("1250.00"),"INR",LocalDate.of(2026,12,2),ReminderType.DUE_SOON);}
}

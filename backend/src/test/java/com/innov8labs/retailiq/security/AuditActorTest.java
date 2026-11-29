package com.innov8labs.retailiq.security;
import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
class AuditActorTest {
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 @Test void resolvesUserIdFromAuthenticatedMerchantDetails(){
  UUID expected=UUID.randomUUID();
  var auth=new UsernamePasswordAuthenticationToken("owner@example.test",null,List.of());
  auth.setDetails(new JwtAuthenticationFilter.AuthenticatedMerchant(expected,UUID.randomUUID()));
  SecurityContextHolder.getContext().setAuthentication(auth);
  assertThat(AuditActor.currentUserId()).isEqualTo(expected);
  assertThat(AuditActor.actorType()).isEqualTo("MERCHANT_USER");
 }
 @Test void usesDemoFallbackWithoutAuthenticatedMerchant(){
  assertThat(AuditActor.currentUserId()).isNull();
  assertThat(AuditActor.actorType()).isEqualTo("SYSTEM_OR_DEMO");
 }
}
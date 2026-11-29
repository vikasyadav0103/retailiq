package com.innov8labs.retailiq.security;

import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Resolves the authenticated user identity for audit events; null is reserved for test/demo contexts. */
public final class AuditActor {
 private AuditActor(){}
 public static UUID currentUserId(){
  Authentication authentication=SecurityContextHolder.getContext().getAuthentication();
  if(authentication==null||!(authentication.getDetails() instanceof JwtAuthenticationFilter.AuthenticatedMerchant actor))return null;
  return actor.userId();
 }
 public static String actorType(){return currentUserId()==null?"SYSTEM_OR_DEMO":"MERCHANT_USER";}
}

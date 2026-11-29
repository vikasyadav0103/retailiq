package com.innov8labs.retailiq.copilot;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
/** Conservative post-generation checks; not proof every statement is grounded. */
@Component
public class CopilotResponseValidator {
 private static final Pattern ACTION=Pattern.compile("\\b(i|we)\\s+(have\\s+)?(sent|transferred|paid|purchased|updated|changed|initiated|executed|placed)\\b",Pattern.CASE_INSENSITIVE);
 private static final Pattern PASSIVE_ACTION=Pattern.compile("\\b(reminder|message|payment|transfer|purchase|order|inventory|stock)\\s+(has been|was|were)\\s+(sent|transferred|paid|purchased|updated|changed|initiated|executed|placed)\\b",Pattern.CASE_INSENSITIVE);
 private static final Pattern BALANCE=Pattern.compile("\\b(your|the)\\s+(current\\s+)?(bank|cash)\\s+balance\\s+is\\b",Pattern.CASE_INSENSITIVE);
 public Validation validate(String answer){
  if(answer==null||answer.isBlank())return new Validation(false,"EMPTY_RESPONSE");
  if(answer.length()>8000)return new Validation(false,"RESPONSE_TOO_LONG");
  if(ACTION.matcher(answer).find()||PASSIVE_ACTION.matcher(answer).find())return new Validation(false,"UNAPPROVED_ACTION_CLAIM");
  if(BALANCE.matcher(answer).find())return new Validation(false,"UNSUPPORTED_BALANCE_CLAIM");
  return new Validation(true,null);
 }
 public record Validation(boolean accepted,String reason){}
}
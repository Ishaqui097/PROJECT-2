package com.forza.crm.mail;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
@Service
public class MailAccessTokenService {
 private final MailProviderRegistry providers;private final MailTokenCipher cipher;private final MailAccountRepository accounts;private final MailConnectionRecoveryService recovery;
 public MailAccessTokenService(MailProviderRegistry p,MailTokenCipher c,MailAccountRepository a,MailConnectionRecoveryService recovery){providers=p;cipher=c;accounts=a;this.recovery=recovery;}
 @Transactional public String accessToken(MailAccount account){
  try {MailProviderClient.MailOAuthGrant grant=providers.get(account.getProvider()).refresh(cipher.decrypt(account.getRefreshTokenCiphertext()));if(grant.refreshToken()!=null&&!grant.refreshToken().isBlank())account.updateTokens(cipher.encrypt(grant.refreshToken()),grant.scopes());accounts.save(account);return grant.accessToken();}
  catch(RestClientResponseException e){if(e.getStatusCode().value()==400||e.getStatusCode().value()==401){recovery.markReconnectRequired(account.getId());throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Your connected email account needs to be reconnected.");}throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"The email provider is temporarily unavailable.");}
  catch(ResponseStatusException e){if(e.getStatusCode().value()==401)recovery.markReconnectRequired(account.getId());throw e;}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Could not refresh the email provider session.");}
 }
}

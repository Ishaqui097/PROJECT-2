package com.forza.crm.mail;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import com.forza.crm.organization.OrganizationMembershipRepository;
import com.forza.crm.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
public class MailConnectionService {
 private final MailAccountRepository accounts; private final MailOAuthStateRepository states; private final MailProviderRegistry providers; private final MailTokenCipher cipher; private final OrganizationMembershipRepository memberships; private final MailAuditService audit; private final SecureRandom random=new SecureRandom(); private final int stateTtlMinutes;
 public MailConnectionService(MailAccountRepository a,MailOAuthStateRepository s,MailProviderRegistry p,MailTokenCipher c,OrganizationMembershipRepository m,MailAuditService audit,@Value("${app.mail.oauth-state-ttl-minutes:10}") int ttl){accounts=a;states=s;providers=p;cipher=c;memberships=m;this.audit=audit;stateTtlMinutes=Math.min(15,Math.max(3,ttl));}
 public String begin(TenantContext tenant,MailProvider provider){
  if(!cipher.configured())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Mail token encryption is not configured.");
  byte[] bytes=new byte[32];random.nextBytes(bytes);String state=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  states.deleteByExpiresAtBefore(Instant.now());states.save(new MailOAuthState(hash(state),tenant.organizationId(),tenant.subject(),provider,Instant.now().plus(stateTtlMinutes,ChronoUnit.MINUTES)));
  return providers.get(provider).authorizationUrl(state);
 }
 @Transactional public MailDtos.AccountResponse complete(MailProvider provider,String code,String rawState){
  if(code==null||code.isBlank()||rawState==null||rawState.length()>256)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"The provider authorization response is invalid.");
  String stateHash=hash(rawState);MailOAuthState state=states.findByStateHashAndProvider(stateHash,provider).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mail authorization expired or was already used."));
  states.deleteByStateHash(stateHash);
  if(state.getExpiresAt().isBefore(Instant.now())||!memberships.existsActiveMembership(state.getOrganizationId(),state.getUserSubject()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"The workspace membership is no longer active.");
  MailProviderClient client=providers.get(provider);MailProviderClient.MailOAuthGrant grant=client.exchange(code);
  if(grant.refreshToken()==null||grant.refreshToken().isBlank())throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"The provider did not return a refresh token. Revoke FORZA Mail access and reconnect.");
  MailProviderClient.MailProviderIdentity identity=client.identity(grant.accessToken());if(identity.email()==null||identity.email().isBlank())throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"The provider did not return an email address.");
  MailAccount account=accounts.findByOrganizationIdAndUserSubjectAndProviderAndProviderAccountId(state.getOrganizationId(),state.getUserSubject(),provider,identity.id()).orElse(null);
  if(account==null)account=new MailAccount(UUID.randomUUID(),state.getOrganizationId(),state.getUserSubject(),provider,identity.id(),identity.email(),identity.displayName(),cipher.encrypt(grant.refreshToken()),grant.scopes());else account.updateTokens(cipher.encrypt(grant.refreshToken()),grant.scopes());
  account=accounts.save(account);audit.record(new TenantContext(state.getOrganizationId(),state.getUserSubject(),"MAIL"),account.getId(),"ACCOUNT_CONNECTED","SUCCESS");return MailDtos.AccountResponse.from(account);
 }
 public List<MailDtos.AccountResponse> list(TenantContext tenant){return accounts.findByOrganizationIdAndUserSubjectAndStatusNotOrderByCreatedAtAsc(tenant.organizationId(),tenant.subject(),"DISCONNECTED").stream().map(MailDtos.AccountResponse::from).toList();}
 @Transactional public void disconnect(TenantContext tenant,UUID id){MailAccount a=accounts.findByIdAndOrganizationIdAndUserSubject(id,tenant.organizationId(),tenant.subject()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Mail account not found."));accounts.delete(a);}
 private String hash(String value){try{return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}

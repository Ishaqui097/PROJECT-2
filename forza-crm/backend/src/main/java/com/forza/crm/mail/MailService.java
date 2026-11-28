package com.forza.crm.mail;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.forza.crm.common.PageResponse;
import com.forza.crm.common.PageableFactory;
import com.forza.crm.contact.Contact;
import com.forza.crm.contact.ContactRepository;
import com.forza.crm.contact.ContactTimelineEvent;
import com.forza.crm.contact.ContactTimelineEventRepository;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly=true)
public class MailService {
    private static final Set<String> SORT_FIELDS=Set.of("receivedAt","subject","senderEmail");
    private final MailAccountRepository accounts;private final MailMessageRepository messages;private final MailProviderRegistry providers;
    private final MailAccessTokenService tokens;private final MailConnectionService connections;private final TenantAccessService tenantAccess;
    private final PageableFactory pages;private final ObjectMapper json;private final ContactRepository contacts;private final ContactTimelineEventRepository timeline;private final JdbcTemplate jdbc;private final MailAuditService audit;
    public MailService(MailAccountRepository a,MailMessageRepository m,MailProviderRegistry p,MailAccessTokenService t,MailConnectionService c,
        TenantAccessService access,PageableFactory pages,ObjectMapper json,ContactRepository contacts,ContactTimelineEventRepository timeline,JdbcTemplate jdbc,MailAuditService audit){
        accounts=a;messages=m;providers=p;tokens=t;connections=c;tenantAccess=access;this.pages=pages;this.json=json;this.contacts=contacts;this.timeline=timeline;this.jdbc=jdbc;this.audit=audit;
    }
    public List<MailDtos.AccountResponse> accounts(TenantContext tenant){return connections.list(tenant);}
    public String beginConnection(TenantContext tenant,MailProvider provider){tenantAccess.requireWrite(tenant);return connections.begin(tenant,provider);}
    @Transactional public void disconnect(TenantContext tenant,UUID id){tenantAccess.requireWrite(tenant);MailAccount a=requireAccount(tenant,id);audit.record(tenant,id,"ACCOUNT_DISCONNECTED","SUCCESS");messages.deleteByAccountIdAndOrganizationIdAndUserSubject(id,tenant.organizationId(),tenant.subject());connections.disconnect(tenant,id);}
    public PageResponse<MailDtos.MessageResponse> list(TenantContext tenant,MailFolder folder,String query,UUID accountId,int page,int size,String sort,String direction){
        if(query!=null&&query.length()>250)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Search text is too long.");
        if(accountId!=null)requireAccount(tenant,accountId);
        PageRequest pageable=(PageRequest)pages.create(page,size,sort,direction,SORT_FIELDS);
        Page<MailMessage> result=messages.search(tenant.organizationId(),tenant.subject(),folder,folder==MailFolder.STARRED,accountId,clean(query),pageable);
        return PageResponse.from(result.map(m->response(m,tenant)));
    }
    public MailDtos.MessageResponse get(TenantContext tenant,UUID id){return response(requireMessage(tenant,id),tenant);}
    @Transactional public int sync(TenantContext tenant,UUID accountId,MailFolder folder,String query){
        List<MailAccount> owned=accountId==null?accounts.findByOrganizationIdAndUserSubjectAndStatusNotOrderByCreatedAtAsc(tenant.organizationId(),tenant.subject(),"DISCONNECTED"):List.of(requireAccount(tenant,accountId));
        if(owned.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Connect a Google or Microsoft email account before syncing.");
        int count=0;for(MailAccount a:owned){String access=tokens.accessToken(a);List<MailProviderClient.RemoteMailMessage> remote=providers.get(a.getProvider()).list(access,folder,query);for(var r:remote){upsert(tenant,a,r);count++;}a.synced(Instant.now(),a.getSyncCursor());accounts.save(a);}return count;
    }
    @Transactional public void send(TenantContext tenant,MailDtos.SendRequest request){
        tenantAccess.requireWrite(tenant);MailAccount account=request.accountId()==null?chooseAccount(tenant):requireAccount(tenant,request.accountId());
        long bytes=0;for(MailDtos.Attachment a:request.attachments()==null?List.<MailDtos.Attachment>of():request.attachments()){try{int fileBytes=Base64.getDecoder().decode(stripPrefix(a.contentBase64())).length;if(account.getProvider()==MailProvider.MICROSOFT&&fileBytes>2_500_000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Microsoft attachments are limited to 2.5 MB per file until upload-session support is configured.");bytes+=fileBytes;}catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"An attachment is not valid Base64 data.");}}
        if(bytes>15L*1024*1024)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Attachments must total 15 MB or less.");
        String inReplyTo=null,threadId=null;if(request.inReplyToMessageId()!=null){MailMessage original=requireMessage(tenant,request.inReplyToMessageId());if(!original.getAccountId().equals(account.getId()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Reply and sender must use the same connected account.");inReplyTo=original.getProviderMessageId();threadId=original.getThreadId();}
        UUID auditId=audit.attempt(tenant,account.getId(),"MESSAGE_SEND");
        try{providers.get(account.getProvider()).send(tokens.accessToken(account),request,account.getEmailAddress(),inReplyTo,threadId);audit.outcome(auditId,"PROVIDER_ACCEPTED");}
        catch(ResponseStatusException e){audit.outcome(auditId,"FAILED");throw e;}catch(Exception e){audit.outcome(auditId,"DELIVERY_UNKNOWN");throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"The email provider did not confirm the message was sent.");}
    }
    @Transactional public MailDtos.MessageResponse update(TenantContext tenant,UUID id,MailDtos.UpdateRequest request){
        tenantAccess.requireWrite(tenant);MailMessage message=requireMessage(tenant,id);MailAccount account=requireAccount(tenant,message.getAccountId());
        UUID contactId=request.contactId(),companyId=request.companyId(),leadId=request.leadId(),dealId=request.dealId();
        if(contactId!=null&&!exists("contacts",contactId,tenant))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Contact not found in this workspace.");
        if(companyId!=null&&!exists("companies",companyId,tenant))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Company not found in this workspace.");
        if(leadId!=null&&!exists("leads",leadId,tenant))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Lead not found in this workspace.");
        if(dealId!=null&&!exists("deals",dealId,tenant))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Deal not found in this workspace.");
        if(request.read()!=null||request.starred()!=null||request.folder()!=null){providers.get(account.getProvider()).update(tokens.accessToken(account),message.getProviderMessageId(),message.getFolder(),request);audit.record(tenant,account.getId(),"MESSAGE_UPDATED","PROVIDER_CONFIRMED");}
        if(request.read()!=null)message.setRead(request.read());if(request.starred()!=null)message.setStarred(request.starred());if(request.folder()!=null)message.setFolder(request.folder());
        if(request.contactId()!=null||request.companyId()!=null||request.leadId()!=null||request.dealId()!=null){message.associate(contactId==null?message.getContactId():contactId,companyId==null?message.getCompanyId():companyId,leadId==null?message.getLeadId():leadId,dealId==null?message.getDealId():dealId);audit.record(tenant,account.getId(),"CRM_LINK_UPDATED","SUCCESS");}
        return response(messages.save(message),tenant);
    }
    private void upsert(TenantContext tenant,MailAccount a,MailProviderClient.RemoteMailMessage r){
        MailMessage m=messages.findByAccountIdAndProviderMessageId(a.getId(),r.id()).orElse(null);boolean isNew=m==null;
        MailMessage remote=new MailMessage(isNew?UUID.randomUUID():m.getId(),tenant.organizationId(),tenant.subject(),a.getId(),r.id(),r.threadId(),r.folder(),r.subject(),r.senderName(),r.senderEmail(),r.toJson(),r.ccJson(),r.receivedAt(),r.bodyText(),r.bodyHtml(),r.read(),r.starred(),r.attachments());
        if(!isNew)remote.setFolder(m.getFolder());if(isNew)m=remote;else m.updateFrom(remote);
        String match=r.senderEmail();if(match==null||!match.contains("@"))match=firstRecipient(r.toJson());
        if(match!=null){Contact contact=contacts.findFirstByOrganizationIdAndEmailIgnoreCase(tenant.organizationId(),match).orElse(null);if(contact!=null){UUID companyId=contact.getCompany()==null?null:contact.getCompany().getId();m.associate(contact.getId(),companyId,null,null);if(isNew){String eventType=r.folder()==MailFolder.SENT?"EMAIL_SENT":"EMAIL_RECEIVED";timeline.save(new ContactTimelineEvent(UUID.randomUUID(),tenant.organizationId(),contact.getId(),eventType,"Email: "+shorten(r.subject(),200),tenant.subject()));}}}
        messages.save(m);
    }
    private MailAccount chooseAccount(TenantContext tenant){List<MailAccount> list=accounts.findByOrganizationIdAndUserSubjectAndStatusNotOrderByCreatedAtAsc(tenant.organizationId(),tenant.subject(),"DISCONNECTED");if(list.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Connect an email account before sending.");if(list.size()>1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose which connected account to send from.");return list.get(0);}
    private MailAccount requireAccount(TenantContext t,UUID id){return accounts.findByIdAndOrganizationIdAndUserSubject(id,t.organizationId(),t.subject()).filter(a->!"DISCONNECTED".equals(a.getStatus())).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Connected email account not found."));}
    private MailMessage requireMessage(TenantContext t,UUID id){return messages.findByIdAndOrganizationIdAndUserSubject(id,t.organizationId(),t.subject()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Email not found."));}
    private MailDtos.MessageResponse response(MailMessage m,TenantContext t){MailAccount a=requireAccount(t,m.getAccountId());return new MailDtos.MessageResponse(m.getId(),m.getAccountId(),a.getEmailAddress(),m.getProviderMessageId(),m.getThreadId(),m.getFolder(),m.getSubject(),m.getSenderName(),m.getSenderEmail(),recipients(m.getToRecipients()),recipients(m.getCcRecipients()),m.getReceivedAt(),m.getBodyText(),m.isRead(),m.isStarred(),m.isHasAttachments(),m.getContactId(),m.getCompanyId(),m.getLeadId(),m.getDealId());}
    private List<MailDtos.Recipient> recipients(String value){try{return json.readValue(value,new TypeReference<List<MailDtos.Recipient>>(){});}catch(Exception e){return List.of();}}
    private String firstRecipient(String value){try{List<MailDtos.Recipient> list=recipients(value);return list.isEmpty()?null:list.get(0).email();}catch(Exception e){return null;}}
    private boolean exists(String table,UUID id,TenantContext t){return Set.of("contacts","companies","leads","deals").contains(table)&&Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from "+table+" where id=? and organization_id=?)",Boolean.class,id,t.organizationId()));}
    private String stripPrefix(String value){int i=value.indexOf(',');return value.startsWith("data:")&&i>=0?value.substring(i+1):value;}
    private String clean(String s){return s==null||s.isBlank()?null:s.trim();}private String shorten(String s,int max){if(s==null)return "(no subject)";return s.length()>max?s.substring(0,max):s;}
}

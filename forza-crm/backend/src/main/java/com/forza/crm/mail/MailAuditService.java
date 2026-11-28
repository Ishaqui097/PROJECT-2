package com.forza.crm.mail;
import java.util.UUID;
import com.forza.crm.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
@Service
public class MailAuditService {
 private final MailAuditEventRepository events;
 public MailAuditService(MailAuditEventRepository events){this.events=events;}
 @Transactional(propagation=Propagation.REQUIRES_NEW) public UUID attempt(TenantContext tenant,UUID accountId,String action){return events.save(new MailAuditEvent(tenant.organizationId(),tenant.subject(),accountId,action,"PENDING")).getId();}
 @Transactional(propagation=Propagation.REQUIRES_NEW) public void outcome(UUID eventId,String outcome){MailAuditEvent event=events.findById(eventId).orElseThrow();event.setOutcome(outcome);events.save(event);}
 @Transactional public void record(TenantContext tenant,UUID accountId,String action,String outcome){events.save(new MailAuditEvent(tenant.organizationId(),tenant.subject(),accountId,action,outcome));}
}

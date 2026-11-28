package com.forza.crm.mail;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
@Entity @Table(name="mail_audit_events")
public class MailAuditEvent {
 @Id private UUID id;
 @Column(name="organization_id",nullable=false) private UUID organizationId;
 @Column(name="user_subject",nullable=false) private String userSubject;
 @Column(name="account_id") private UUID accountId;
 @Column(nullable=false) private String action;
 @Column(nullable=false) private String outcome;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 protected MailAuditEvent(){}
 public MailAuditEvent(UUID organizationId,String userSubject,UUID accountId,String action,String outcome){this.id=UUID.randomUUID();this.organizationId=organizationId;this.userSubject=userSubject;this.accountId=accountId;this.action=action;this.outcome=outcome;}
 @PrePersist void create(){if(createdAt==null)createdAt=Instant.now();}
 public UUID getId(){return id;} public String getOutcome(){return outcome;} public void setOutcome(String value){outcome=value;}
}

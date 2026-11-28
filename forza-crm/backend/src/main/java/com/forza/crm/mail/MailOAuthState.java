package com.forza.crm.mail;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
@Entity @Table(name="mail_oauth_states")
public class MailOAuthState {
 @Id private UUID id;
 @Column(name="state_hash",nullable=false,unique=true) private String stateHash;
 @Column(name="organization_id",nullable=false) private UUID organizationId;
 @Column(name="user_subject",nullable=false) private String userSubject;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private MailProvider provider;
 @Column(name="expires_at",nullable=false) private Instant expiresAt;
 protected MailOAuthState(){}
 public MailOAuthState(String hash,UUID org,String user,MailProvider p,Instant expiry){id=UUID.randomUUID();stateHash=hash;organizationId=org;userSubject=user;provider=p;expiresAt=expiry;}
 public UUID getOrganizationId(){return organizationId;} public String getUserSubject(){return userSubject;} public MailProvider getProvider(){return provider;} public Instant getExpiresAt(){return expiresAt;}
}

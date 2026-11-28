package com.forza.crm.mail;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "mail_accounts")
public class MailAccount {
    @Id private UUID id;
    @Column(name="organization_id", nullable=false) private UUID organizationId;
    @Column(name="user_subject", nullable=false) private String userSubject;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private MailProvider provider;
    @Column(name="provider_account_id", nullable=false) private String providerAccountId;
    @Column(name="email_address", nullable=false) private String emailAddress;
    @Column(name="display_name") private String displayName;
    @Column(name="refresh_token_ciphertext", nullable=false, columnDefinition="text") private String refreshTokenCiphertext;
    @Column(nullable=false, columnDefinition="text") private String scopes;
    @Column(nullable=false) private String status = "CONNECTED";
    @Column(name="last_synced_at") private Instant lastSyncedAt;
    @Column(name="sync_cursor", columnDefinition="text") private String syncCursor;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected MailAccount() {}
    public MailAccount(UUID id, UUID organizationId, String userSubject, MailProvider provider, String providerAccountId,
            String emailAddress, String displayName, String encryptedRefreshToken, String scopes) {
        this.id=id; this.organizationId=organizationId; this.userSubject=userSubject; this.provider=provider;
        this.providerAccountId=providerAccountId; this.emailAddress=emailAddress; this.displayName=displayName;
        this.refreshTokenCiphertext=encryptedRefreshToken; this.scopes=scopes; this.status="CONNECTED";
    }
    @PrePersist void create() { Instant now=Instant.now(); if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=now; updatedAt=now; }
    @PreUpdate void updateTimestamp() { updatedAt=Instant.now(); }
    public void updateTokens(String encryptedRefreshToken, String value) { if(encryptedRefreshToken!=null) refreshTokenCiphertext=encryptedRefreshToken; scopes=value; status="CONNECTED"; }
    public void synced(Instant at, String cursor) { lastSyncedAt=at; syncCursor=cursor; }
    public void reconnectRequired() { status="RECONNECT_REQUIRED"; }
    public UUID getId(){return id;} public UUID getOrganizationId(){return organizationId;} public String getUserSubject(){return userSubject;}
    public MailProvider getProvider(){return provider;} public String getProviderAccountId(){return providerAccountId;} public String getEmailAddress(){return emailAddress;}
    public String getDisplayName(){return displayName;} public String getRefreshTokenCiphertext(){return refreshTokenCiphertext;} public String getScopes(){return scopes;}
    public String getStatus(){return status;} public Instant getLastSyncedAt(){return lastSyncedAt;} public String getSyncCursor(){return syncCursor;}
}

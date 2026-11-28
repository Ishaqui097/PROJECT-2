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
@Table(name="mail_messages")
public class MailMessage {
    @Id private UUID id;
    @Column(name="organization_id",nullable=false) private UUID organizationId;
    @Column(name="user_subject",nullable=false) private String userSubject;
    @Column(name="account_id",nullable=false) private UUID accountId;
    @Column(name="provider_message_id",nullable=false) private String providerMessageId;
    @Column(name="thread_id") private String threadId;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private MailFolder folder;
    @Column(nullable=false,length=998) private String subject="";
    @Column(name="sender_name") private String senderName;
    @Column(name="sender_email") private String senderEmail;
    @Column(name="to_recipients",nullable=false,columnDefinition="text") private String toRecipients="[]";
    @Column(name="cc_recipients",nullable=false,columnDefinition="text") private String ccRecipients="[]";
    @Column(name="received_at",nullable=false) private Instant receivedAt;
    @Column(name="body_text",nullable=false,columnDefinition="text") private String bodyText="";
    @Column(name="body_html",nullable=false,columnDefinition="text") private String bodyHtml="";
    @Column(name="is_read",nullable=false) private boolean read;
    @Column(name="is_starred",nullable=false) private boolean starred;
    @Column(name="has_attachments",nullable=false) private boolean hasAttachments;
    @Column(name="crm_contact_id") private UUID contactId;
    @Column(name="crm_company_id") private UUID companyId;
    @Column(name="crm_lead_id") private UUID leadId;
    @Column(name="crm_deal_id") private UUID dealId;
    @Column(name="synced_at",nullable=false) private Instant syncedAt;
    protected MailMessage() {}
    public MailMessage(UUID id, UUID org, String subjectUser, UUID account, String remoteId, String threadId, MailFolder folder,
        String subject, String senderName, String senderEmail, String to, String cc, Instant received, String text, String html,
        boolean read, boolean starred, boolean attachments) {
        this.id=id; organizationId=org; userSubject=subjectUser; accountId=account; providerMessageId=remoteId; this.threadId=threadId;
        this.folder=folder; this.subject=subject==null?"":subject; this.senderName=senderName; this.senderEmail=senderEmail;
        toRecipients=to==null?"[]":to; ccRecipients=cc==null?"[]":cc; receivedAt=received==null?Instant.now():received;
        bodyText=text==null?"":text; bodyHtml=html==null?"":html; this.read=read; this.starred=starred; hasAttachments=attachments;
    }
    @PrePersist void create(){if(id==null)id=UUID.randomUUID(); if(syncedAt==null)syncedAt=Instant.now();}
    @PreUpdate void touch(){syncedAt=Instant.now();}
    public void updateFrom(MailMessage m){threadId=m.threadId;folder=m.folder;subject=m.subject;senderName=m.senderName;senderEmail=m.senderEmail;toRecipients=m.toRecipients;ccRecipients=m.ccRecipients;receivedAt=m.receivedAt;bodyText=m.bodyText;bodyHtml=m.bodyHtml;read=m.read;starred=m.starred;hasAttachments=m.hasAttachments;}
    public void setRead(boolean value){read=value;} public void setStarred(boolean value){starred=value;} public void setFolder(MailFolder value){folder=value;}
    public void associate(UUID contact,UUID company,UUID lead,UUID deal){contactId=contact;companyId=company;leadId=lead;dealId=deal;}
    public UUID getId(){return id;} public UUID getOrganizationId(){return organizationId;} public String getUserSubject(){return userSubject;} public UUID getAccountId(){return accountId;}
    public String getProviderMessageId(){return providerMessageId;} public String getThreadId(){return threadId;} public MailFolder getFolder(){return folder;}
    public String getSubject(){return subject;} public String getSenderName(){return senderName;} public String getSenderEmail(){return senderEmail;}
    public String getToRecipients(){return toRecipients;} public String getCcRecipients(){return ccRecipients;} public Instant getReceivedAt(){return receivedAt;}
    public String getBodyText(){return bodyText;} public String getBodyHtml(){return bodyHtml;} public boolean isRead(){return read;} public boolean isStarred(){return starred;}
    public boolean isHasAttachments(){return hasAttachments;} public UUID getContactId(){return contactId;} public UUID getCompanyId(){return companyId;}
    public UUID getLeadId(){return leadId;} public UUID getDealId(){return dealId;}
}

package com.forza.crm.mail;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public final class MailDtos {
    private MailDtos() {}
    public record AccountResponse(UUID id, MailProvider provider, String emailAddress, String displayName, String status, Instant lastSyncedAt) {
        public static AccountResponse from(MailAccount a){return new AccountResponse(a.getId(),a.getProvider(),a.getEmailAddress(),a.getDisplayName(),a.getStatus(),a.getLastSyncedAt());}
    }
    public record Recipient(@Email @NotBlank @Size(max=320) String email, @Size(max=240) String name) {}
    public record Attachment(@NotBlank @Size(max=180) String fileName,@NotBlank @Size(max=120) String contentType,@NotBlank @Size(max=12000000) String contentBase64) {}
    public record SendRequest(@NotEmpty @Size(max=50) List<@Valid Recipient> to,@Size(max=50) List<@Valid Recipient> cc,
        @Size(max=50) List<@Valid Recipient> bcc,@Size(max=998) String subject,@Size(max=100000) String body,
        @Size(max=10) List<@Valid Attachment> attachments,UUID accountId,UUID inReplyToMessageId) {}
    public record UpdateRequest(Boolean read,Boolean starred,MailFolder folder,UUID contactId,UUID companyId,UUID leadId,UUID dealId) {}
    public record MessageResponse(UUID id,UUID accountId,String accountEmail,String providerMessageId,String threadId,MailFolder folder,
        String subject,String senderName,String senderEmail,List<Recipient> to,List<Recipient> cc,Instant receivedAt,String bodyText,
        boolean read,boolean starred,boolean hasAttachments,UUID contactId,UUID companyId,UUID leadId,UUID dealId) {}
    public enum AiAction { SUMMARY, DRAFT_REPLY, SALES_INSIGHT, NEXT_ACTION }
    public record AiRequest(@jakarta.validation.constraints.NotNull UUID messageId,
        @jakarta.validation.constraints.NotNull AiAction action) {}
    public record AiResponse(AiAction action,String content,boolean configured) {}
}

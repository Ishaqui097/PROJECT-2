package com.forza.crm.mail;

import java.util.List;
import java.util.UUID;

public interface MailProviderClient {
    MailProvider provider();
    String authorizationUrl(String state);
    MailOAuthGrant exchange(String code);
    MailOAuthGrant refresh(String refreshToken);
    MailProviderIdentity identity(String accessToken);
    List<RemoteMailMessage> list(String accessToken,MailFolder folder,String query);
    String send(String accessToken,MailDtos.SendRequest request,String senderEmail,String inReplyTo,String threadId);
    void update(String accessToken,String remoteMessageId,MailFolder current,MailDtos.UpdateRequest request);
    record MailOAuthGrant(String accessToken,String refreshToken,String scopes,long expiresIn){}
    record MailProviderIdentity(String id,String email,String displayName){}
    record RemoteMailMessage(String id,String threadId,MailFolder folder,String subject,String senderName,String senderEmail,
        String toJson,String ccJson,java.time.Instant receivedAt,String bodyText,String bodyHtml,boolean read,boolean starred,boolean attachments){}
}

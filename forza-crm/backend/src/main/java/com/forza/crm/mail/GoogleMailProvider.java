package com.forza.crm.mail;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class GoogleMailProvider implements MailProviderClient {
    private static final String API="https://gmail.googleapis.com/gmail/v1/users/me";
    private final RestClient http=RestClient.create(); private final ObjectMapper json;
    private final String clientId,clientSecret,redirectUri;
    public GoogleMailProvider(ObjectMapper json,@Value("${app.mail.google.client-id:}") String clientId,@Value("${app.mail.google.client-secret:}") String clientSecret,@Value("${app.mail.google.redirect-uri:}") String redirectUri){this.json=json;this.clientId=clientId;this.clientSecret=clientSecret;this.redirectUri=redirectUri;}
    public MailProvider provider(){return MailProvider.GOOGLE;}
    public String authorizationUrl(String state){requireConfig(); return UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth").queryParam("client_id",clientId).queryParam("redirect_uri",redirectUri).queryParam("response_type","code").queryParam("scope","openid email profile https://www.googleapis.com/auth/gmail.modify https://www.googleapis.com/auth/gmail.send").queryParam("access_type","offline").queryParam("prompt","consent").queryParam("state",state).build().encode().toUriString();}
    public MailOAuthGrant exchange(String code){return token(Map.of("code",code,"grant_type","authorization_code","client_id",clientId,"client_secret",clientSecret,"redirect_uri",redirectUri));}
    public MailOAuthGrant refresh(String refresh){return token(Map.of("refresh_token",refresh,"grant_type","refresh_token","client_id",clientId,"client_secret",clientSecret));}
    private MailOAuthGrant token(Map<String,String> form){try{LinkedMultiValueMap<String,String> body=new LinkedMultiValueMap<>();form.forEach(body::add);JsonNode r=http.post().uri("https://oauth2.googleapis.com/token").contentType(MediaType.APPLICATION_FORM_URLENCODED).body(body).retrieve().body(JsonNode.class);return new MailOAuthGrant(r.path("access_token").asText(),r.path("refresh_token").asText(null),r.path("scope").asText(""),r.path("expires_in").asLong(3600));}catch(RestClientResponseException e){if(e.getStatusCode().value()==400||e.getStatusCode().value()==401)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Google Mail authorization needs to be renewed.");throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Google authorization failed.");}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Google authorization failed.");}}
    public MailProviderIdentity identity(String token){JsonNode r=get("https://www.googleapis.com/oauth2/v2/userinfo",token);return new MailProviderIdentity(r.path("id").asText(),r.path("email").asText(),r.path("name").asText(""));}
    public List<RemoteMailMessage> list(String token,MailFolder folder,String query){
        String q=switch(folder){case INBOX->"in:inbox";case SENT->"in:sent";case SPAM->"in:spam";case TRASH->"in:trash";case DRAFT->"in:drafts";case STARRED->"is:starred";case ARCHIVE->"-in:inbox -in:sent -in:spam -in:trash -in:drafts";};
        if(query!=null&&!query.isBlank())q+=" "+query.trim();
        JsonNode list=http.get().uri(UriComponentsBuilder.fromUriString(API+"/messages").queryParam("maxResults",100).queryParam("q",q).build().encode().toUri()).header("Authorization","Bearer "+token).retrieve().body(JsonNode.class);
        List<RemoteMailMessage> result=new ArrayList<>(); for(JsonNode item:list.path("messages")){JsonNode m=get(API+"/messages/"+item.path("id").asText()+"?format=full",token);result.add(parse(m,folder));} return result;
    }
    private RemoteMailMessage parse(JsonNode m,MailFolder folder){JsonNode payload=m.path("payload");String from=header(payload,"From"),name="",email=from;int lt=from.lastIndexOf('<');if(lt>=0){name=from.substring(0,lt).replace("\"","").trim();email=from.substring(lt+1).replace(">","").trim();} String to=recipients(header(payload,"To")),cc=recipients(header(payload,"Cc"));StringBuilder plain=new StringBuilder(),html=new StringBuilder();body(payload,plain,html);long millis=m.path("internalDate").asLong(System.currentTimeMillis());boolean starred=false;for(JsonNode l:m.path("labelIds"))if("STARRED".equals(l.asText()))starred=true;boolean read=true;for(JsonNode l:m.path("labelIds"))if("UNREAD".equals(l.asText()))read=false;return new RemoteMailMessage(m.path("id").asText(),m.path("threadId").asText(),folder,header(payload,"Subject"),name,email,to,cc,Instant.ofEpochMilli(millis),plain.toString(),html.toString(),read,starred,hasAttachment(payload));}
    private void body(JsonNode node,StringBuilder text,StringBuilder html){String mime=node.path("mimeType").asText();String data=node.path("body").path("data").asText("");if(!data.isBlank())try{String decoded=new String(Base64.getUrlDecoder().decode(data),StandardCharsets.UTF_8);if("text/plain".equals(mime))text.append(decoded);if("text/html".equals(mime))html.append(decoded);}catch(IllegalArgumentException ignored){} for(JsonNode p:node.path("parts"))body(p,text,html);}
    private boolean hasAttachment(JsonNode n){if(!n.path("filename").asText("").isBlank())return true;for(JsonNode p:n.path("parts"))if(hasAttachment(p))return true;return false;}
    private String header(JsonNode p,String name){for(JsonNode h:p.path("headers"))if(name.equalsIgnoreCase(h.path("name").asText()))return h.path("value").asText("");return "";}
    private String recipients(String raw){List<String> list=new ArrayList<>();for(String v:raw.split(",")){String x=v.trim();int l=x.lastIndexOf('<');if(l>=0)x=x.substring(l+1).replace(">","").trim();if(!x.isBlank())list.add(x);}try{return json.writeValueAsString(list.stream().map(e->Map.of("email",e)).toList());}catch(Exception e){return "[]";}}
    public String send(String token,MailDtos.SendRequest r,String sender,String inReplyTo,String threadId){String boundary="forza-"+java.util.UUID.randomUUID();StringBuilder mime=new StringBuilder();mime.append("From: ").append(sender).append("\r\n");appendRecipients(mime,"To",r.to());appendRecipients(mime,"Cc",r.cc());appendRecipients(mime,"Bcc",r.bcc());mime.append("Subject: ").append(clean(r.subject())).append("\r\nMIME-Version: 1.0\r\n");if(inReplyTo!=null){String rfcMessageId=header(get(API+"/messages/"+inReplyTo+"?format=metadata&metadataHeaders=Message-ID",token).path("payload"),"Message-ID");if(!rfcMessageId.isBlank())mime.append("In-Reply-To: ").append(clean(rfcMessageId)).append("\r\nReferences: ").append(clean(rfcMessageId)).append("\r\n");}
        List<MailDtos.Attachment> files=r.attachments()==null?List.of():r.attachments();if(files.isEmpty())mime.append("Content-Type: text/plain; charset=UTF-8\r\n\r\n").append(r.body()==null?"":r.body());else{mime.append("Content-Type: multipart/mixed; boundary=\"").append(boundary).append("\"\r\n\r\n--").append(boundary).append("\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\n").append(r.body()==null?"":r.body());for(MailDtos.Attachment a:files){mime.append("\r\n--").append(boundary).append("\r\nContent-Type: ").append(clean(a.contentType())).append("\r\nContent-Disposition: attachment; filename=\"").append(clean(a.fileName())).append("\"\r\nContent-Transfer-Encoding: base64\r\n\r\n").append(a.contentBase64());}mime.append("\r\n--").append(boundary).append("--");}
        String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(mime.toString().getBytes(StandardCharsets.UTF_8));Map<String,Object> payload=new java.util.LinkedHashMap<>();payload.put("raw",raw);if(threadId!=null&&!threadId.isBlank())payload.put("threadId",threadId);JsonNode result=http.post().uri(API+"/messages/send").header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().body(JsonNode.class);return result.path("id").asText();}
    private void appendRecipients(StringBuilder b,String label,List<MailDtos.Recipient> recipients){if(recipients!=null&&!recipients.isEmpty()){b.append(label).append(": ");b.append(String.join(", ",recipients.stream().map(x->x.name()==null||x.name().isBlank()?x.email():"\""+clean(x.name())+"\" <"+x.email()+">").toList()));b.append("\r\n");}}
    public void update(String token,String id,MailFolder current,MailDtos.UpdateRequest r){List<String> add=new ArrayList<>(),remove=new ArrayList<>();if(r.read()!=null){if(r.read())remove.add("UNREAD");else add.add("UNREAD");}if(r.starred()!=null){if(r.starred())add.add("STARRED");else remove.add("STARRED");}if(r.folder()!=null&&r.folder()!=current){String label=switch(r.folder()){case INBOX->"INBOX";case SENT->"SENT";case DRAFT->"DRAFT";case ARCHIVE->null;case SPAM->"SPAM";case TRASH->"TRASH";case STARRED->"STARRED";};if(label==null)remove.add("INBOX");else add.add(label);if(r.folder()==MailFolder.SPAM||r.folder()==MailFolder.TRASH||r.folder()==MailFolder.ARCHIVE)remove.add("INBOX");}http.post().uri(API+"/messages/"+id+"/modify").header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON).body(Map.of("addLabelIds",add,"removeLabelIds",remove)).retrieve().toBodilessEntity();}
    private JsonNode get(String url,String token){return http.get().uri(URI.create(url)).header("Authorization","Bearer "+token).retrieve().body(JsonNode.class);}
    private String clean(String value){return value==null?"":value.replace("\r","").replace("\n","").replace("\"","_").replace("\\","_");}
    private void requireConfig(){if(clientId.isBlank()||clientSecret.isBlank())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Google Mail OAuth credentials are not configured.");}
}

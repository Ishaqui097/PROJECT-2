package com.forza.crm.mail;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.forza.crm.common.PageResponse;
import com.forza.crm.security.TenantAccessService;
import com.forza.crm.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Validated
@RestController
@RequestMapping("/api/v1/mail")
public class MailController {
    private final MailService mail;private final MailConnectionService connections;private final MailAiService mailAi;private final TenantAccessService tenantAccess;private final String frontendBase;
    public MailController(MailService mail,MailConnectionService connections,MailAiService mailAi,TenantAccessService tenantAccess,@Value("${app.mail.frontend-base-url:http://localhost:3000}") String frontendBase){this.mail=mail;this.connections=connections;this.mailAi=mailAi;this.tenantAccess=tenantAccess;this.frontendBase=frontendBase;}
    @GetMapping("/accounts") public List<MailDtos.AccountResponse> accounts(@AuthenticationPrincipal Jwt jwt){return mail.accounts(tenantAccess.require(jwt));}
    @PostMapping("/connections/{provider}/authorize") public Map<String,String> authorize(@AuthenticationPrincipal Jwt jwt,@PathVariable MailProvider provider){TenantContext tenant=tenantAccess.require(jwt);return Map.of("authorizationUrl",mail.beginConnection(tenant,provider));}
    @GetMapping("/oauth/callback/{provider}") public ResponseEntity<Void> callback(@PathVariable MailProvider provider,@RequestParam(required=false) String code,@RequestParam(required=false) String state,@RequestParam(required=false) String error){
        String status="connected";try{if(error!=null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Provider authorization was declined.");connections.complete(provider,code,state);}catch(Exception exception){status="error";}
        URI target=UriComponentsBuilder.fromUriString(frontendBase).path("/mail").queryParam("connection",status).queryParam("provider",provider.name().toLowerCase()).build().encode().toUri();return ResponseEntity.status(HttpStatus.FOUND).location(target).build();
    }
    @GetMapping("/messages") public PageResponse<MailDtos.MessageResponse> list(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="INBOX") MailFolder folder,
        @RequestParam(required=false) @Size(max=250) String q,@RequestParam(required=false) UUID accountId,@RequestParam(defaultValue="0") @Min(0) int page,
        @RequestParam(defaultValue="30") @Min(1) @Max(100) int size,@RequestParam(defaultValue="receivedAt") String sort,@RequestParam(defaultValue="desc") String direction){return mail.list(tenantAccess.require(jwt),folder,q,accountId,page,size,sort,direction);}
    @GetMapping("/messages/{id}") public MailDtos.MessageResponse get(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){return mail.get(tenantAccess.require(jwt),id);}
    @PostMapping("/sync") public Map<String,Integer> sync(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody SyncRequest request){return Map.of("synced",mail.sync(tenantAccess.require(jwt),request.accountId(),request.folder(),request.query()));}
    @PostMapping("/send") public ResponseEntity<Void> send(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody MailDtos.SendRequest request){mail.send(tenantAccess.require(jwt),request);return ResponseEntity.accepted().build();}
    @PatchMapping("/messages/{id}") public MailDtos.MessageResponse update(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @RequestBody MailDtos.UpdateRequest request){return mail.update(tenantAccess.require(jwt),id,request);}
    @PostMapping("/ai") public MailDtos.AiResponse ai(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody MailDtos.AiRequest request){return mailAi.assist(tenantAccess.require(jwt),request);}
    @DeleteMapping("/accounts/{id}") public ResponseEntity<Void> disconnect(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){mail.disconnect(tenantAccess.require(jwt),id);return ResponseEntity.noContent().build();}
    public record SyncRequest(UUID accountId,MailFolder folder,@Size(max=250) String query){public SyncRequest{if(folder==null)folder=MailFolder.INBOX;}}
}

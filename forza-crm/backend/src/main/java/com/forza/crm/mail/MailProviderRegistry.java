package com.forza.crm.mail;
import java.util.List;
import org.springframework.stereotype.Component;
@Component
public class MailProviderRegistry {
 private final List<MailProviderClient> clients;
 public MailProviderRegistry(List<MailProviderClient> clients){this.clients=clients;}
 public MailProviderClient get(MailProvider provider){return clients.stream().filter(c->c.provider()==provider).findFirst().orElseThrow(()->new IllegalArgumentException("Unsupported email provider."));}
}

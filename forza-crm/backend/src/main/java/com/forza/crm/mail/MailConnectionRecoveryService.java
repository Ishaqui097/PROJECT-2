package com.forza.crm.mail;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
@Service
public class MailConnectionRecoveryService {
 private final MailAccountRepository accounts;
 public MailConnectionRecoveryService(MailAccountRepository accounts){this.accounts=accounts;}
 @Transactional(propagation=Propagation.REQUIRES_NEW) public void markReconnectRequired(UUID accountId){accounts.findById(accountId).ifPresent(account->{account.reconnectRequired();accounts.save(account);});}
}

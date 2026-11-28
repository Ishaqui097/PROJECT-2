package com.forza.crm.mail;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MailOAuthStateRepository extends JpaRepository<MailOAuthState,UUID> {
 Optional<MailOAuthState> findByStateHashAndProvider(String stateHash,MailProvider provider);
 void deleteByStateHash(String stateHash);
 void deleteByExpiresAtBefore(Instant instant);
}

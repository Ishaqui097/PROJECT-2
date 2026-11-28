package com.forza.crm.mail;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MailAccountRepository extends JpaRepository<MailAccount,UUID> {
 List<MailAccount> findByOrganizationIdAndUserSubjectAndStatusNotOrderByCreatedAtAsc(UUID organizationId,String userSubject,String status);
 Optional<MailAccount> findByIdAndOrganizationIdAndUserSubject(UUID id,UUID organizationId,String userSubject);
 Optional<MailAccount> findByOrganizationIdAndUserSubjectAndProviderAndProviderAccountId(UUID organizationId,String userSubject,MailProvider provider,String providerAccountId);
}

package com.forza.crm.mail;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface MailMessageRepository extends JpaRepository<MailMessage,UUID> {
 Page<MailMessage> findByOrganizationIdAndUserSubjectAndFolder(UUID organizationId,String userSubject,MailFolder folder,Pageable pageable);
 Page<MailMessage> findByOrganizationIdAndUserSubjectAndAccountIdAndFolder(UUID organizationId,String userSubject,UUID accountId,MailFolder folder,Pageable pageable);
 Optional<MailMessage> findByIdAndOrganizationIdAndUserSubject(UUID id,UUID organizationId,String userSubject);
 Optional<MailMessage> findByAccountIdAndProviderMessageId(UUID accountId,String providerMessageId);
 @Query("select m from MailMessage m where m.organizationId=:org and m.userSubject=:user and (:accountId is null or m.accountId=:accountId) and ((:starred=true and m.starred=true) or (:starred=false and m.folder=:folder)) and (:q is null or lower(m.subject) like lower(concat('%',:q,'%')) or lower(m.senderEmail) like lower(concat('%',:q,'%')) or lower(m.bodyText) like lower(concat('%',:q,'%')))")
 Page<MailMessage> search(@Param("org") UUID organizationId,@Param("user") String userSubject,@Param("folder") MailFolder folder,@Param("starred") boolean starred,@Param("accountId") UUID accountId,@Param("q") String query,Pageable pageable);
 void deleteByAccountIdAndOrganizationIdAndUserSubject(UUID accountId,UUID organizationId,String userSubject);
}

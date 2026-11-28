package com.forza.crm.mail;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MailAuditEventRepository extends JpaRepository<MailAuditEvent,UUID> {}

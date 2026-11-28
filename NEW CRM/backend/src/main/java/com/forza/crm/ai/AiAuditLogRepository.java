package com.forza.crm.ai;

import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AiAuditLogRepository extends Repository<AiAuditLog, UUID> {
    AiAuditLog save(AiAuditLog log);
}

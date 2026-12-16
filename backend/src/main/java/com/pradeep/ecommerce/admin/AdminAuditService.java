package com.pradeep.ecommerce.admin;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAuditService {

    private final AdminAuditLogRepository repository;

    public AdminAuditService(AdminAuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String actorEmail, String action, String targetType, Long targetId) {
        repository.save(new AdminAuditLog(actorEmail, action, targetType, targetId));
    }
}

package com.int_solutions.sys.service.auditService;

import com.int_solutions.sys.repository.mongo.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.int_solutions.sys.entity.audit.AuditLog;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuditLogWriter {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void saveAsync(AuditLog auditLog) {
        try {
            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("No se pudo guardar el log de auditoría en MongoDB: {}", e.getMessage());
        }
    }
}

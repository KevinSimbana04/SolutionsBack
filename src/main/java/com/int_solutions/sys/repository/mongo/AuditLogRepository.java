package com.int_solutions.sys.repository.mongo;

import com.int_solutions.sys.entity.audit.AuditLog;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditLogRepository extends MongoRepository<AuditLog, String> {
}
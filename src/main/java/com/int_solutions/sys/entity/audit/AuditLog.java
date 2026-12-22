package com.int_solutions.sys.entity.audit;

import jakarta.persistence.Id;
import lombok.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "audit_log")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {
    @Id
    private String id;

    private LocalDateTime fecha;
    private String usuario;
    private String rol;
    private String modulo;
    private String accion;
}

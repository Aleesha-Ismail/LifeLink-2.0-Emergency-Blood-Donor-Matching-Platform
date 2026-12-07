package com.lifelink.service;

import com.lifelink.model.AuditLog;
import com.lifelink.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Central service for writing immutable audit-trail entries.
 *
 * <p>Records are persisted in their own transaction ({@link Propagation#REQUIRES_NEW})
 * so that an audit entry is never lost because the surrounding business transaction
 * was rolled back. Failures while writing an audit entry are swallowed so that
 * auditing can never break the primary business operation.</p>
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private static final String SYSTEM_ACTOR = "system";

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AuditLog record(String actor, String action, String entityType, Long entityId) {
        try {
            AuditLog entry = AuditLog.builder()
                    .actor(actor != null ? actor : SYSTEM_ACTOR)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .build();
            return auditLogRepository.save(entry);
        } catch (RuntimeException ex) {
            // Auditing must never break the primary operation.
            return null;
        }
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> findPage(Pageable pageable) {
        return auditLogRepository.findAll(pageable);
    }

    /**
     * Resolve the current authenticated principal's name, falling back to
     * {@code system} when no authentication is present (e.g. during login).
     */
    public String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getName() != null) {
            return authentication.getName();
        }
        return SYSTEM_ACTOR;
    }
}

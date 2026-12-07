package com.lifelink.audit;

import com.lifelink.dto.Identifiable;
import com.lifelink.service.AuditService;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Writes an audit entry after an {@link Auditable} method returns normally.
 * Runs outside the business transaction (the audit service opens its own), so
 * failed operations are never audited as successes.
 */
@Aspect
@Component
@Order
public class AuditAspect {

    private final AuditService auditService;

    public AuditAspect(AuditService auditService) {
        this.auditService = auditService;
    }

    @AfterReturning(pointcut = "@annotation(auditable)", returning = "result")
    public void audit(JoinPoint joinPoint, Auditable auditable, Object result) {
        auditService.record(
                auditService.currentActor(),
                auditable.action(),
                auditable.entityType(),
                resolveEntityId(joinPoint, result));
    }

    private Long resolveEntityId(JoinPoint joinPoint, Object result) {
        if (result instanceof Identifiable identifiable) {
            return identifiable.id();
        }
        if (result instanceof Long id) {
            return id;
        }
        if (result instanceof Optional<?> optional && optional.orElse(null) instanceof Identifiable nested) {
            return nested.id();
        }
        for (Object arg : joinPoint.getArgs()) {
            if (arg instanceof Long id) {
                return id;
            }
        }
        return null;
    }
}

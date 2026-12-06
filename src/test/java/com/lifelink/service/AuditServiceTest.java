package com.lifelink.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lifelink.model.AuditLog;
import com.lifelink.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditService auditService;

    @Test
    void recordPersistsAuditEntryWithSuppliedFields() {
        AuditLog saved = AuditLog.builder()
                .id(1L)
                .actor("donor@lifelink.test")
                .action("LOGIN")
                .entityType("User")
                .entityId(42L)
                .build();
        when(auditLogRepository.save(any(AuditLog.class))).thenReturn(saved);

        AuditLog result = auditService.record("donor@lifelink.test", "LOGIN", "User", 42L);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog passed = captor.getValue();
        assertThat(passed.getActor()).isEqualTo("donor@lifelink.test");
        assertThat(passed.getAction()).isEqualTo("LOGIN");
        assertThat(passed.getEntityType()).isEqualTo("User");
        assertThat(passed.getEntityId()).isEqualTo(42L);
        assertThat(result).isSameAs(saved);
    }

    @Test
    void recordFallsBackToSystemWhenActorIsNull() {
        when(auditLogRepository.save(any(AuditLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        auditService.record(null, "SYSTEM_ACTION", "System", null);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertThat(captor.getValue().getActor()).isEqualTo("system");
    }

    @Test
    void recordSwallowsRepositoryFailures() {
        when(auditLogRepository.save(any(AuditLog.class)))
                .thenThrow(new RuntimeException("db down"));

        AuditLog result = auditService.record("a@b.test", "LOGIN", "User", 1L);

        assertThat(result).isNull();
    }

    @Test
    void currentActorReturnsAuthenticationNameWhenPresent() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("hospital@lifelink.test", null, java.util.List.of()));

        assertThat(auditService.currentActor()).isEqualTo("hospital@lifelink.test");

        SecurityContextHolder.clearContext();
    }

    @Test
    void currentActorReturnsSystemWhenNoAuthentication() {
        SecurityContextHolder.clearContext();

        assertThat(auditService.currentActor()).isEqualTo("system");
    }
}
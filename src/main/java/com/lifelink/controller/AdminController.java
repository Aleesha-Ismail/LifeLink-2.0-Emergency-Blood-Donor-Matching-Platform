package com.lifelink.controller;

import com.lifelink.dto.ApiMessage;
import com.lifelink.model.AuditLog;
import com.lifelink.model.User;
import com.lifelink.repository.AuditLogRepository;
import com.lifelink.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Administrative operations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    @GetMapping("/users")
    @Operation(summary = "List all registered users")
    public ResponseEntity<List<User>> listUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "List audit log entries")
    public ResponseEntity<List<AuditLog>> listAuditLogs() {
        return ResponseEntity.ok(auditLogRepository.findAll());
    }

    @GetMapping("/ping")
    @Operation(summary = "Admin health check")
    public ResponseEntity<ApiMessage> ping() {
        return ResponseEntity.ok(ApiMessage.builder().message("admin pong").build());
    }
}

package com.lifelink.controller;

import com.lifelink.dto.AdminUserResponse;
import com.lifelink.dto.AnalyticsResponse;
import com.lifelink.dto.ApiMessage;
import com.lifelink.model.AuditLog;
import com.lifelink.repository.UserRepository;
import com.lifelink.service.AnalyticsService;
import com.lifelink.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Administrative operations")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final AuditService auditService;
    private final AnalyticsService analyticsService;

    public AdminController(UserRepository userRepository,
                           AuditService auditService,
                           AnalyticsService analyticsService) {
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.analyticsService = analyticsService;
    }

    @GetMapping("/users")
    @Operation(summary = "List registered users (paged, never exposes password hashes)")
    public ResponseEntity<Page<AdminUserResponse>> listUsers(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(userRepository.findAll(pageable).map(user ->
                new AdminUserResponse(
                        user.getId(), user.getEmail(), user.getFullName(),
                        user.getRole(), user.getEnabled(), user.getCreatedAt())));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "List audit log entries (paged)")
    public ResponseEntity<Page<AuditLog>> listAuditLogs(
            @PageableDefault(size = 50, sort = "id",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(auditService.findPage(pageable));
    }

    @GetMapping("/analytics")
    @Operation(summary = "Platform-wide analytics")
    public ResponseEntity<AnalyticsResponse> analytics() {
        return ResponseEntity.ok(analyticsService.overview());
    }

    @GetMapping("/ping")
    @Operation(summary = "Admin health check")
    public ResponseEntity<ApiMessage> ping() {
        return ResponseEntity.ok(new ApiMessage("admin pong"));
    }
}

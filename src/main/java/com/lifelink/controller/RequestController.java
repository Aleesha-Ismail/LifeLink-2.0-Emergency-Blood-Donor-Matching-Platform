package com.lifelink.controller;

import com.lifelink.dto.BloodRequestRequest;
import com.lifelink.dto.BloodRequestResponse;
import com.lifelink.dto.ApiMessage;
import com.lifelink.service.RequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@Tag(name = "Blood Requests", description = "Emergency blood requests from hospitals")
@RequiredArgsConstructor
public class RequestController {

    private final RequestService requestService;

    @GetMapping
    @Operation(summary = "List all blood requests")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<List<BloodRequestResponse>> listAll() {
        return ResponseEntity.ok(requestService.findAll());
    }

    @PostMapping
    @Operation(summary = "Create a new blood request")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<BloodRequestResponse> create(@Valid @RequestBody BloodRequestRequest request) {
        return ResponseEntity.ok(requestService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a blood request by id")
    @Parameter(name = "id", description = "Request id")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<BloodRequestResponse> getById(@PathVariable Long id) {
        return requestService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel a blood request")
    @Parameter(name = "id", description = "Request id")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<ApiMessage> cancel(@PathVariable Long id) {
        requestService.cancel(id);
        return ResponseEntity.ok(ApiMessage.builder().message("Request cancelled").build());
    }
}

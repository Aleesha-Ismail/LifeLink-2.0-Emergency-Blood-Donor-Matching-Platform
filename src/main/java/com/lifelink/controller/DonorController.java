package com.lifelink.controller;

import com.lifelink.dto.DonorRequest;
import com.lifelink.dto.DonorResponse;
import com.lifelink.service.DonorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/donors")
@Tag(name = "Donors", description = "Blood donor profiles")
@RequiredArgsConstructor
public class DonorController {

    private final DonorService donorService;

    @GetMapping
    @Operation(summary = "List all available donors")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<List<DonorResponse>> listAvailable() {
        return ResponseEntity.ok(donorService.findAvailable());
    }

    @PostMapping
    @Operation(summary = "Create or update the authenticated user's donor profile")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<DonorResponse> create(@Valid @RequestBody DonorRequest request) {
        return ResponseEntity.ok(donorService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a donor by id")
    @Parameter(name = "id", description = "Donor id")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<DonorResponse> getById(@PathVariable Long id) {
        return donorService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}

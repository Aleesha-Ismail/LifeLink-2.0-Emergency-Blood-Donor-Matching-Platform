package com.lifelink.controller;

import com.lifelink.dto.DonorRequest;
import com.lifelink.dto.DonorResponse;
import com.lifelink.model.BloodType;
import com.lifelink.service.DonorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/donors")
@Tag(name = "Donors", description = "Blood donor profiles")
public class DonorController {

    private final DonorService donorService;

    public DonorController(DonorService donorService) {
        this.donorService = donorService;
    }

    @GetMapping
    @Operation(summary = "List available donors (paged, optional blood-type filter)")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<Page<DonorResponse>> listAvailable(
            @RequestParam(required = false) BloodType bloodType,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(donorService.findAvailable(bloodType, pageable));
    }

    @PostMapping
    @Operation(summary = "Create or update the authenticated user's donor profile")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<DonorResponse> upsert(@Valid @RequestBody DonorRequest request) {
        return ResponseEntity.ok(donorService.upsert(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's donor profile")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<DonorResponse> mine() {
        return donorService.findMine()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PatchMapping("/me/availability")
    @Operation(summary = "Toggle availability for donating")
    @PreAuthorize("hasRole('DONOR')")
    public ResponseEntity<DonorResponse> setAvailability(@RequestParam boolean available) {
        return ResponseEntity.ok(donorService.setAvailability(available));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a donor by id")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<DonorResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(donorService.findById(id));
    }
}

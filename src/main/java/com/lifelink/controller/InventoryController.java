package com.lifelink.controller;

import com.lifelink.dto.InventoryRequest;
import com.lifelink.dto.InventoryResponse;
import com.lifelink.model.BloodType;
import com.lifelink.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Inventory", description = "Hospital blood inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @Operation(summary = "List the authenticated hospital's inventory")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<List<InventoryResponse>> mine() {
        return ResponseEntity.ok(inventoryService.findMine());
    }

    @GetMapping("/totals")
    @Operation(summary = "Total units per blood type across all hospitals")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN', 'DONOR')")
    public ResponseEntity<Map<BloodType, Long>> totals() {
        return ResponseEntity.ok(inventoryService.totals());
    }

    @PutMapping
    @Operation(summary = "Set the units stocked for a blood type")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<InventoryResponse> setUnits(@Valid @RequestBody InventoryRequest request) {
        return ResponseEntity.ok(inventoryService.setUnits(request));
    }
}

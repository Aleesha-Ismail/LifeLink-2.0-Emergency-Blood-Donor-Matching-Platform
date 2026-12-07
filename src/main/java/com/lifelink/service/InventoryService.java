package com.lifelink.service;

import com.lifelink.audit.Auditable;
import com.lifelink.dto.InventoryRequest;
import com.lifelink.dto.InventoryResponse;
import com.lifelink.model.BloodInventory;
import com.lifelink.model.BloodType;
import com.lifelink.model.User;
import com.lifelink.repository.BloodInventoryRepository;
import com.lifelink.repository.UserRepository;
import com.lifelink.exception.NotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class InventoryService {

    private final BloodInventoryRepository inventoryRepository;
    private final UserRepository userRepository;

    public InventoryService(BloodInventoryRepository inventoryRepository,
                            UserRepository userRepository) {
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> findMine() {
        return inventoryRepository.findByHospital(currentUser()).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Map<BloodType, Long> totals() {
        Map<BloodType, Long> totals = new EnumMap<>(BloodType.class);
        for (BloodType type : BloodType.values()) {
            totals.put(type, inventoryRepository.totalUnitsByBloodType(type));
        }
        return totals;
    }

    @Auditable(action = "UPDATE", entityType = "BloodInventory")
    @Transactional
    public InventoryResponse setUnits(InventoryRequest request) {
        User hospital = currentUser();
        BloodInventory inventory = inventoryRepository
                .findByHospitalAndBloodType(hospital, request.bloodType())
                .orElseGet(() -> BloodInventory.builder()
                        .hospital(hospital)
                        .bloodType(request.bloodType())
                        .build());
        inventory.setUnits(request.units());
        return toResponse(inventoryRepository.save(inventory));
    }

    private InventoryResponse toResponse(BloodInventory inventory) {
        return new InventoryResponse(
                inventory.getId(),
                inventory.getHospital().getId(),
                inventory.getHospital().getEmail(),
                inventory.getBloodType(),
                inventory.getUnits(),
                inventory.getUpdatedAt());
    }

    private User currentUser() {
        return userRepository.findByEmail(
                        SecurityContextHolder.getContext().getAuthentication().getName())
                .orElseThrow(() -> new NotFoundException("Authenticated user not found"));
    }
}

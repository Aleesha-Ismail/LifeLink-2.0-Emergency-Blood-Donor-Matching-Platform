package com.lifelink.service;

import com.lifelink.dto.BloodRequestRequest;
import com.lifelink.dto.BloodRequestResponse;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.User;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RequestService {

    private final BloodRequestRepository bloodRequestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Transactional
    public BloodRequestResponse create(BloodRequestRequest request) {
        User requester = currentUser();
        BloodRequest bloodRequest = BloodRequest.builder()
                .requester(requester)
                .bloodType(request.getBloodType())
                .quantity(request.getQuantity())
                .urgency(request.getUrgency())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .status(BloodRequest.Status.OPEN)
                .build();
        bloodRequest = bloodRequestRepository.save(bloodRequest);
        notificationService.notifyNewRequest(bloodRequest);
        auditService.record(requester.getEmail(), "CREATE", "BloodRequest", bloodRequest.getId());
        return toResponse(bloodRequest);
    }

    @Transactional(readOnly = true)
    public List<BloodRequestResponse> findAll() {
        return bloodRequestRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<BloodRequestResponse> findById(Long id) {
        return bloodRequestRepository.findById(id).map(this::toResponse);
    }

    @Transactional
    public BloodRequestResponse cancel(Long id) {
        BloodRequest request = bloodRequestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Request not found"));
        request.setStatus(BloodRequest.Status.CANCELLED);
        BloodRequest saved = bloodRequestRepository.save(request);
        auditService.record(auditService.currentActor(), "CANCEL", "BloodRequest", saved.getId());
        return toResponse(saved);
    }

    private BloodRequestResponse toResponse(BloodRequest request) {
        return BloodRequestResponse.builder()
                .id(request.getId())
                .requesterEmail(request.getRequester().getEmail())
                .bloodType(request.getBloodType())
                .quantity(request.getQuantity())
                .urgency(request.getUrgency())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .status(request.getStatus())
                .createdAt(request.getCreatedAt())
                .build();
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found: " + email));
    }
}

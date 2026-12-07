package com.lifelink.service;

import com.lifelink.audit.Auditable;
import com.lifelink.dto.BloodRequestRequest;
import com.lifelink.dto.BloodRequestResponse;
import com.lifelink.exception.ConflictException;
import com.lifelink.exception.ForbiddenException;
import com.lifelink.exception.NotFoundException;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class RequestService {

    private final BloodRequestRepository bloodRequestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public RequestService(BloodRequestRepository bloodRequestRepository,
                          UserRepository userRepository,
                          NotificationService notificationService) {
        this.bloodRequestRepository = bloodRequestRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Auditable(action = "CREATE", entityType = "BloodRequest")
    @Transactional
    public BloodRequestResponse create(BloodRequestRequest request) {
        User requester = currentUser();
        BloodRequest bloodRequest = bloodRequestRepository.save(BloodRequest.builder()
                .requester(requester)
                .bloodType(request.bloodType())
                .quantity(request.quantity())
                .urgency(request.urgency())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .status(BloodRequest.Status.OPEN)
                .build());
        notificationService.notifyNewRequest(bloodRequest);
        return toResponse(bloodRequest);
    }

    @Transactional(readOnly = true)
    public Page<BloodRequestResponse> search(BloodRequest.Status status,
                                             BloodRequest.Urgency urgency,
                                             BloodType bloodType,
                                             Pageable pageable) {
        return bloodRequestRepository.search(status, urgency, bloodType, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public BloodRequestResponse findById(Long id) {
        return bloodRequestRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Blood request not found: " + id));
    }

    @Auditable(action = "CANCEL", entityType = "BloodRequest")
    @Transactional
    public BloodRequestResponse cancel(Long id) {
        BloodRequest request = requireOwnedOpenRequest(id);
        request.setStatus(BloodRequest.Status.CANCELLED);
        return toResponse(bloodRequestRepository.save(request));
    }

    @Auditable(action = "FULFILL", entityType = "BloodRequest")
    @Transactional
    public BloodRequestResponse fulfill(Long id) {
        BloodRequest request = requireOwnedOpenRequest(id);
        markFulfilled(request);
        return toResponse(bloodRequestRepository.save(request));
    }

    void markFulfilled(BloodRequest request) {
        request.setStatus(BloodRequest.Status.FULFILLED);
        request.setFulfilledAt(Instant.now());
    }

    private BloodRequest requireOwnedOpenRequest(Long id) {
        BloodRequest request = bloodRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Blood request not found: " + id));
        User current = currentUser();
        boolean isAdmin = current.getRole() == Role.ADMIN;
        if (!isAdmin && !request.getRequester().getId().equals(current.getId())) {
            throw new ForbiddenException("Only the requesting hospital can modify this request");
        }
        if (request.getStatus() != BloodRequest.Status.OPEN) {
            throw new ConflictException("Request is no longer open");
        }
        return request;
    }

    public BloodRequestResponse toResponse(BloodRequest request) {
        return new BloodRequestResponse(
                request.getId(),
                request.getRequester().getEmail(),
                request.getBloodType(),
                request.getQuantity(),
                request.getUrgency(),
                request.getLatitude(),
                request.getLongitude(),
                request.getStatus(),
                request.getCreatedAt(),
                request.getFulfilledAt());
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new NotFoundException("Authenticated user not found"));
    }
}

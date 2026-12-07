package com.lifelink.service;

import com.lifelink.audit.Auditable;
import com.lifelink.config.AppProperties;
import com.lifelink.dto.DonorRequest;
import com.lifelink.dto.DonorResponse;
import com.lifelink.exception.BadRequestException;
import com.lifelink.exception.NotFoundException;
import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import com.lifelink.model.User;
import com.lifelink.repository.DonorRepository;
import com.lifelink.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
public class DonorService {

    private final DonorRepository donorRepository;
    private final UserRepository userRepository;
    private final AppProperties properties;

    public DonorService(DonorRepository donorRepository,
                        UserRepository userRepository,
                        AppProperties properties) {
        this.donorRepository = donorRepository;
        this.userRepository = userRepository;
        this.properties = properties;
    }

    @Auditable(action = "UPSERT", entityType = "Donor")
    @Transactional
    public DonorResponse upsert(DonorRequest request) {
        User user = currentUser();
        Donor donor = donorRepository.findByUser(user).orElseGet(() ->
                Donor.builder().user(user).build());
        donor.setBloodType(request.bloodType());
        donor.setLatitude(request.latitude());
        donor.setLongitude(request.longitude());
        donor.setAvailable(request.available() == null || request.available());
        return toResponse(donorRepository.save(donor));
    }

    @Transactional(readOnly = true)
    public Page<DonorResponse> findAvailable(BloodType bloodType, Pageable pageable) {
        Page<Donor> page = bloodType == null
                ? donorRepository.findByAvailableTrue(pageable)
                : donorRepository.findByAvailableTrueAndBloodType(bloodType, pageable);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public DonorResponse findById(Long id) {
        return donorRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Donor not found: " + id));
    }

    @Transactional(readOnly = true)
    public Optional<DonorResponse> findMine() {
        return userRepository.findByEmail(currentEmail())
                .flatMap(donorRepository::findByUser)
                .map(this::toResponse);
    }

    @Auditable(action = "SET_AVAILABILITY", entityType = "Donor")
    @Transactional
    public DonorResponse setAvailability(boolean available) {
        Donor donor = donorRepository.findByUser(currentUser())
                .orElseThrow(() -> new NotFoundException("Create your donor profile first"));
        if (available && !isEligible(donor)) {
            throw new BadRequestException("Donation cooldown is still active");
        }
        donor.setAvailable(available);
        return toResponse(donorRepository.save(donor));
    }

    public DonorResponse toResponse(Donor donor) {
        Instant eligibleFrom = eligibleFrom(donor);
        boolean eligible = eligibleFrom == null || !eligibleFrom.isAfter(Instant.now());
        return new DonorResponse(
                donor.getId(),
                donor.getUser().getEmail(),
                donor.getUser().getFullName(),
                donor.getBloodType(),
                donor.getLatitude(),
                donor.getLongitude(),
                donor.getAvailable(),
                donor.getLastDonated(),
                eligibleFrom,
                eligible);
    }

    public boolean isEligible(Donor donor) {
        Instant eligibleFrom = eligibleFrom(donor);
        return eligibleFrom == null || !eligibleFrom.isAfter(Instant.now());
    }

    private Instant eligibleFrom(Donor donor) {
        if (donor.getLastDonated() == null || properties.donor().cooldownDays() == 0) {
            return null;
        }
        return donor.getLastDonated().plus(properties.donor().cooldownDays(), ChronoUnit.DAYS);
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new BadRequestException("No authenticated user");
        }
        return auth.getName();
    }

    private User currentUser() {
        return userRepository.findByEmail(currentEmail())
                .orElseThrow(() -> new NotFoundException("Authenticated user not found"));
    }
}

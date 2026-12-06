package com.lifelink.service;

import com.lifelink.dto.DonorRequest;
import com.lifelink.dto.DonorResponse;
import com.lifelink.model.Donor;
import com.lifelink.model.User;
import com.lifelink.repository.DonorRepository;
import com.lifelink.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DonorService {

    private final DonorRepository donorRepository;
    private final UserRepository userRepository;

    @Transactional
    public DonorResponse create(DonorRequest request) {
        User user = currentUser();
        if (donorRepository.findByUser(user).isPresent()) {
            throw new IllegalArgumentException("Donor profile already exists");
        }
        Donor donor = Donor.builder()
                .user(user)
                .bloodType(request.getBloodType())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .available(request.getAvailable() != null && request.getAvailable())
                .build();
        donor = donorRepository.save(donor);
        return toResponse(donor);
    }

    @Transactional(readOnly = true)
    public List<DonorResponse> findAvailable() {
        return donorRepository.findByAvailableTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<DonorResponse> findById(Long id) {
        return donorRepository.findById(id).map(this::toResponse);
    }

    private DonorResponse toResponse(Donor donor) {
        return DonorResponse.builder()
                .id(donor.getId())
                .email(donor.getUser().getEmail())
                .bloodType(donor.getBloodType())
                .latitude(donor.getLatitude())
                .longitude(donor.getLongitude())
                .available(donor.getAvailable())
                .lastDonated(donor.getLastDonated())
                .build();
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found: " + email));
    }
}

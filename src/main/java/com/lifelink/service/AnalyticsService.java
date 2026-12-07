package com.lifelink.service;

import com.lifelink.dto.AnalyticsResponse;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.Match;
import com.lifelink.model.Role;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.DonorRepository;
import com.lifelink.repository.MatchRepository;
import com.lifelink.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private final UserRepository userRepository;
    private final DonorRepository donorRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final MatchRepository matchRepository;
    private final InventoryService inventoryService;

    public AnalyticsService(UserRepository userRepository,
                            DonorRepository donorRepository,
                            BloodRequestRepository bloodRequestRepository,
                            MatchRepository matchRepository,
                            InventoryService inventoryService) {
        this.userRepository = userRepository;
        this.donorRepository = donorRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.matchRepository = matchRepository;
        this.inventoryService = inventoryService;
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse overview() {
        return new AnalyticsResponse(
                userRepository.count(),
                donorRepository.count(),
                donorRepository.countByAvailableTrue(),
                userRepository.countByRole(Role.HOSPITAL),
                bloodRequestRepository.countByStatus(BloodRequest.Status.OPEN),
                bloodRequestRepository.countByStatus(BloodRequest.Status.FULFILLED),
                matchRepository.countByStatus(Match.Status.PROPOSED),
                matchRepository.countByStatus(Match.Status.COMPLETED),
                inventoryService.totals());
    }
}

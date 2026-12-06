package com.lifelink.service;

import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.DonorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatchingService {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private static final Map<BloodType, Set<BloodType>> COMPATIBILITY = Map.of(
            BloodType.O_POSITIVE, Set.of(
                    BloodType.O_POSITIVE, BloodType.A_POSITIVE,
                    BloodType.B_POSITIVE, BloodType.AB_POSITIVE),
            BloodType.O_NEGATIVE, Set.of(BloodType.values()),
            BloodType.A_POSITIVE, Set.of(BloodType.A_POSITIVE, BloodType.AB_POSITIVE),
            BloodType.A_NEGATIVE, Set.of(
                    BloodType.A_NEGATIVE, BloodType.A_POSITIVE,
                    BloodType.AB_NEGATIVE, BloodType.AB_POSITIVE),
            BloodType.B_POSITIVE, Set.of(BloodType.B_POSITIVE, BloodType.AB_POSITIVE),
            BloodType.B_NEGATIVE, Set.of(
                    BloodType.B_NEGATIVE, BloodType.B_POSITIVE,
                    BloodType.AB_NEGATIVE, BloodType.AB_POSITIVE),
            BloodType.AB_POSITIVE, Set.of(BloodType.AB_POSITIVE),
            BloodType.AB_NEGATIVE, Set.of(BloodType.AB_NEGATIVE, BloodType.AB_POSITIVE)
    );

    private final DonorRepository donorRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<DonorMatch> findMatches(Long requestId, double maxRadiusKm) {
        BloodRequest request = bloodRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Blood request not found: " + requestId));

        Set<BloodType> compatible = COMPATIBILITY.getOrDefault(request.getBloodType(), Set.of());
        List<Donor> donors = donorRepository.findByBloodTypeInAndAvailableTrue(compatible);

        return donors.stream()
                .map(donor -> new DonorMatch(
                        donor,
                        haversineKm(request.getLatitude(), request.getLongitude(),
                                donor.getLatitude(), donor.getLongitude())))
                .filter(match -> match.distanceKm() <= maxRadiusKm)
                .sorted(java.util.Comparator.comparingDouble(DonorMatch::distanceKm))
                .collect(Collectors.toList());
    }

    public record DonorMatch(Donor donor, double distanceKm) {
    }

    /**
     * Propose (record) a match between an existing blood request and donor.
     * Validates that the request exists and writes an audit entry.
     *
     * @return the proposed request/donor ids
     */
    @Transactional
    public ProposedMatch proposeMatch(Long requestId, Long donorId) {
        bloodRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Blood request not found: " + requestId));
        auditService.record(auditService.currentActor(), "PROPOSE_MATCH", "Match", requestId);
        return new ProposedMatch(requestId, donorId);
    }

    public record ProposedMatch(Long requestId, Long donorId) {
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }
}

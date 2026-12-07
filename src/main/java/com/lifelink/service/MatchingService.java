package com.lifelink.service;

import com.lifelink.audit.Auditable;
import com.lifelink.config.AppProperties;
import com.lifelink.dto.DonorMatchResponse;
import com.lifelink.dto.MatchResponse;
import com.lifelink.exception.BadRequestException;
import com.lifelink.exception.ConflictException;
import com.lifelink.exception.NotFoundException;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import com.lifelink.model.Match;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.DonorRepository;
import com.lifelink.repository.MatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class MatchingService {

    static final double EARTH_RADIUS_KM = 6371.0;
    private static final double KM_PER_DEGREE_LAT = 111.32;
    private static final List<Match.Status> ACTIVE_MATCH_STATUSES =
            List.of(Match.Status.PROPOSED, Match.Status.ACCEPTED);

    private final DonorRepository donorRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final MatchRepository matchRepository;
    private final DonorService donorService;
    private final NotificationService notificationService;
    private final AppProperties properties;

    public MatchingService(DonorRepository donorRepository,
                           BloodRequestRepository bloodRequestRepository,
                           MatchRepository matchRepository,
                           DonorService donorService,
                           NotificationService notificationService,
                           AppProperties properties) {
        this.donorRepository = donorRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.matchRepository = matchRepository;
        this.donorService = donorService;
        this.notificationService = notificationService;
        this.properties = properties;
    }

    /**
     * Rank compatible available donors for a request by distance. A bounding
     * box narrows candidates in the database; Haversine filters exactly.
     */
    @Transactional(readOnly = true)
    public List<DonorMatchResponse> findMatches(Long requestId, Double radiusKm) {
        BloodRequest request = bloodRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Blood request not found: " + requestId));
        double radius = clampRadius(radiusKm);

        Set<BloodType> compatible = BloodCompatibility.compatibleDonorTypes(request.getBloodType());
        double lat = request.getLatitude();
        double lon = request.getLongitude();
        double latDelta = radius / KM_PER_DEGREE_LAT;
        double cosLat = Math.max(Math.cos(Math.toRadians(lat)), 0.01);
        double lonDelta = radius / (KM_PER_DEGREE_LAT * cosLat);

        return donorRepository.findCandidatesInBoundingBox(
                        compatible,
                        lat - latDelta, lat + latDelta,
                        lon - lonDelta, lon + lonDelta)
                .stream()
                .map(donor -> toMatch(donor, haversineKm(lat, lon,
                        donor.getLatitude(), donor.getLongitude())))
                .filter(match -> match.distanceKm() <= radius)
                .sorted(Comparator.comparingDouble(DonorMatchResponse::distanceKm))
                .toList();
    }

    @Auditable(action = "PROPOSE", entityType = "Match")
    @Transactional
    public MatchResponse proposeMatch(Long requestId, Long donorId) {
        BloodRequest request = bloodRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Blood request not found: " + requestId));
        if (request.getStatus() != BloodRequest.Status.OPEN) {
            throw new ConflictException("Request is no longer open");
        }
        Donor donor = donorRepository.findById(donorId)
                .orElseThrow(() -> new NotFoundException("Donor not found: " + donorId));

        if (donor.getUser().getId().equals(request.getRequester().getId())) {
            throw new BadRequestException("Cannot match a request with its own requester");
        }
        if (!BloodCompatibility.canDonate(donor.getBloodType(), request.getBloodType())) {
            throw new BadRequestException("Donor blood type is not compatible with this request");
        }
        if (!donorService.isEligible(donor)) {
            throw new BadRequestException("Donor is within the donation cooldown period");
        }
        if (matchRepository.existsByRequestAndDonorAndStatusIn(
                request, donor, ACTIVE_MATCH_STATUSES)) {
            throw new ConflictException("An active match already exists for this donor and request");
        }

        double distance = haversineKm(request.getLatitude(), request.getLongitude(),
                donor.getLatitude(), donor.getLongitude());
        Match match = matchRepository.save(Match.builder()
                .request(request)
                .donor(donor)
                .distanceKm(distance)
                .status(Match.Status.PROPOSED)
                .build());
        notificationService.notifyMatchProposed(match);
        return toResponse(match);
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    private double clampRadius(Double radiusKm) {
        double radius = radiusKm == null ? properties.matching().defaultRadiusKm() : radiusKm;
        return Math.min(Math.max(radius, 1), properties.matching().maxRadiusKm());
    }

    private DonorMatchResponse toMatch(Donor donor, double distanceKm) {
        return new DonorMatchResponse(
                donor.getId(),
                donor.getUser().getEmail(),
                donor.getUser().getFullName(),
                donor.getBloodType(),
                distanceKm,
                Boolean.TRUE.equals(donor.getAvailable()),
                donorService.isEligible(donor),
                donor.getLastDonated());
    }

    private MatchResponse toResponse(Match match) {
        return new MatchResponse(
                match.getId(),
                match.getRequest().getId(),
                match.getDonor().getId(),
                match.getDonor().getUser().getEmail(),
                match.getStatus(),
                match.getDistanceKm(),
                match.getCreatedAt(),
                match.getUpdatedAt());
    }
}

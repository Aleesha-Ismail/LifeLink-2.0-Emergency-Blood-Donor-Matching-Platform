package com.lifelink.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lifelink.config.AppProperties;
import com.lifelink.dto.DonorMatchResponse;
import com.lifelink.exception.NotFoundException;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.DonorRepository;
import com.lifelink.repository.MatchRepository;
import com.lifelink.support.TestProperties;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock private DonorRepository donorRepository;
    @Mock private BloodRequestRepository bloodRequestRepository;
    @Mock private MatchRepository matchRepository;
    @Mock private DonorService donorService;
    @Mock private NotificationService notificationService;

    private MatchingService matchingService;

    @BeforeEach
    void setUp() {
        AppProperties properties = TestProperties.defaults();
        matchingService = new MatchingService(
                donorRepository, bloodRequestRepository, matchRepository,
                donorService, notificationService, properties);
    }

    private User user(Long id, String email) {
        return User.builder().id(id).email(email).password("pw").role(Role.DONOR).build();
    }

    private Donor donor(Long id, BloodType bloodType, double lat, double lon) {
        return Donor.builder()
                .id(id).user(user(id, "d" + id + "@lifelink.test"))
                .bloodType(bloodType).latitude(lat).longitude(lon).available(true)
                .build();
    }

    private BloodRequest request(BloodType bloodType, double lat, double lon) {
        return BloodRequest.builder()
                .id(10L).requester(user(99L, "hospital@lifelink.test"))
                .bloodType(bloodType).quantity(2)
                .urgency(BloodRequest.Urgency.CRITICAL)
                .latitude(lat).longitude(lon).status(BloodRequest.Status.OPEN)
                .build();
    }

    @Test
    void haversineComputesKnownDistance() {
        // New York -> London is roughly 5570 km.
        double km = MatchingService.haversineKm(40.7128, -74.0060, 51.5074, -0.1278);
        assertThat(km).isBetween(5500.0, 5650.0);
    }

    @Test
    void haversineIsZeroForSamePoint() {
        assertThat(MatchingService.haversineKm(24.86, 67.0, 24.86, 67.0)).isZero();
    }

    @Test
    void matchesAreRankedByDistanceAndFilteredByRadius() {
        BloodRequest req = request(BloodType.O_POSITIVE, 24.8607, 67.0011);
        Donor near = donor(1L, BloodType.O_NEGATIVE, 24.8610, 67.0015);
        Donor mid = donor(2L, BloodType.O_POSITIVE, 24.8800, 67.0200);
        Donor far = donor(3L, BloodType.O_POSITIVE, 31.5204, 74.3587); // Lahore, ~1000 km

        when(bloodRequestRepository.findById(10L)).thenReturn(Optional.of(req));
        when(donorRepository.findCandidatesInBoundingBox(anySet(), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of(mid, far, near));
        when(donorService.isEligible(any())).thenReturn(true);

        List<DonorMatchResponse> matches = matchingService.findMatches(10L, 50.0);

        assertThat(matches).extracting(DonorMatchResponse::donorId).containsExactly(1L, 2L);
        assertThat(matches.get(0).distanceKm()).isLessThan(matches.get(1).distanceKm());
    }

    @Test
    void boundingBoxUsesCompatibleDonorTypesForRecipient() {
        BloodRequest req = request(BloodType.A_POSITIVE, 24.8607, 67.0011);
        when(bloodRequestRepository.findById(10L)).thenReturn(Optional.of(req));
        when(donorRepository.findCandidatesInBoundingBox(anySet(), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of());

        matchingService.findMatches(10L, 50.0);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<BloodType>> types = ArgumentCaptor.forClass(Set.class);
        verify(donorRepository).findCandidatesInBoundingBox(
                types.capture(), anyDouble(), anyDouble(), anyDouble(), anyDouble());
        assertThat(types.getValue()).containsExactlyInAnyOrder(
                BloodType.A_POSITIVE, BloodType.A_NEGATIVE,
                BloodType.O_POSITIVE, BloodType.O_NEGATIVE);
    }

    @Test
    void radiusIsClampedToConfiguredMaximum() {
        BloodRequest req = request(BloodType.O_POSITIVE, 24.8607, 67.0011);
        when(bloodRequestRepository.findById(10L)).thenReturn(Optional.of(req));
        when(donorRepository.findCandidatesInBoundingBox(anySet(), anyDouble(), anyDouble(),
                anyDouble(), anyDouble())).thenReturn(List.of());

        matchingService.findMatches(10L, 10_000.0);

        // max radius is 500 km: latitude delta must be 500/111.32 degrees
        verify(donorRepository).findCandidatesInBoundingBox(
                anySet(), eq(24.8607 - 500.0 / 111.32), eq(24.8607 + 500.0 / 111.32),
                anyDouble(), anyDouble());
    }

    @Test
    void missingRequestThrowsNotFound() {
        when(bloodRequestRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> matchingService.findMatches(404L, 50.0))
                .isInstanceOf(NotFoundException.class);
    }
}

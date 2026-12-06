package com.lifelink.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.when;

import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.DonorRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock
    private DonorRepository donorRepository;

    @Mock
    private BloodRequestRepository bloodRequestRepository;

    @InjectMocks
    private MatchingService matchingService;

    private User user(String email) {
        return User.builder()
                .id(1L)
                .email(email)
                .password("pw")
                .role(Role.DONOR)
                .build();
    }

    private Donor donor(Long id, String email, BloodType bloodType, double lat, double lon) {
        return Donor.builder()
                .id(id)
                .user(user(email))
                .bloodType(bloodType)
                .latitude(lat)
                .longitude(lon)
                .available(true)
                .build();
    }

    private BloodRequest request(Long id, BloodType bloodType, double lat, double lon) {
        return BloodRequest.builder()
                .id(id)
                .requester(user("requester@lifelink.test"))
                .bloodType(bloodType)
                .quantity(2)
                .urgency(BloodRequest.Urgency.CRITICAL)
                .latitude(lat)
                .longitude(lon)
                .status(BloodRequest.Status.OPEN)
                .build();
    }

    @Test
    void oNegativeDonorIsCompatibleWithEveryRequestType() {
        Donor donor = donor(1L, "o-@lifelink.test", BloodType.O_NEGATIVE, 40.7128, -74.0060);
        BloodRequest req = request(10L, BloodType.AB_POSITIVE, 40.7128, -74.0060);

        when(bloodRequestRepository.findById(10L)).thenReturn(Optional.of(req));
        when(donorRepository.findByBloodTypeInAndAvailableTrue(anySet()))
                .thenReturn(List.of(donor));

        List<MatchingService.DonorMatch> matches = matchingService.findMatches(10L, 100);

        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).donor().getBloodType()).isEqualTo(BloodType.O_NEGATIVE);
        assertThat(matches.get(0).distanceKm()).isLessThan(1.0);
    }

    @Test
    void abPositiveDonorOnlyMatchesAbPositiveRequest() {
        Donor donor = donor(2L, "ab+@lifelink.test", BloodType.AB_POSITIVE, 40.7128, -74.0060);
        BloodRequest req = request(11L, BloodType.O_POSITIVE, 40.7128, -74.0060);

        when(bloodRequestRepository.findById(11L)).thenReturn(Optional.of(req));
        when(donorRepository.findByBloodTypeInAndAvailableTrue(anySet()))
                .thenReturn(List.of(donor));

        List<MatchingService.DonorMatch> matches = matchingService.findMatches(11L, 100);

        assertThat(matches).isEmpty();
    }

    @Test
    void donorsOutsideRadiusAreFiltered() {
        Donor donor = donor(3L, "far@lifelink.test", BloodType.O_POSITIVE, 51.5074, -0.1278); // London
        BloodRequest req = request(12L, BloodType.O_POSITIVE, 40.7128, -74.0060); // NYC

        when(bloodRequestRepository.findById(12L)).thenReturn(Optional.of(req));
        when(donorRepository.findByBloodTypeInAndAvailableTrue(anySet()))
                .thenReturn(List.of(donor));

        List<MatchingService.DonorMatch> matches = matchingService.findMatches(12L, 100);

        assertThat(matches).isEmpty();
    }

    @Test
    void matchesAreRankedByDistanceAscending() {
        Donor near = donor(4L, "near@lifelink.test", BloodType.O_POSITIVE, 40.7128, -74.0060);
        Donor mid = donor(5L, "mid@lifelink.test", BloodType.O_POSITIVE, 40.75, -73.98);
        BloodRequest req = request(13L, BloodType.O_POSITIVE, 40.7128, -74.0060);

        when(bloodRequestRepository.findById(13L)).thenReturn(Optional.of(req));
        when(donorRepository.findByBloodTypeInAndAvailableTrue(anySet()))
                .thenReturn(List.of(mid, near));

        List<MatchingService.DonorMatch> matches = matchingService.findMatches(13L, 200);

        assertThat(matches).hasSize(2);
        assertThat(matches.get(0).donor().getId()).isEqualTo(4L);
        assertThat(matches.get(1).donor().getId()).isEqualTo(5L);
        assertThat(matches.get(0).distanceKm()).isLessThan(matches.get(1).distanceKm());
    }
}

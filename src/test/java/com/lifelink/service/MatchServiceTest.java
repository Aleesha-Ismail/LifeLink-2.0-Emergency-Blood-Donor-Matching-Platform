package com.lifelink.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lifelink.dto.MatchResponse;
import com.lifelink.exception.ConflictException;
import com.lifelink.exception.ForbiddenException;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import com.lifelink.model.Match;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.DonorRepository;
import com.lifelink.repository.MatchRepository;
import com.lifelink.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock private MatchRepository matchRepository;
    @Mock private BloodRequestRepository bloodRequestRepository;
    @Mock private DonorRepository donorRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notificationService;
    @Mock private RequestService requestService;

    private MatchService matchService;

    private User hospital;
    private User donorUser;
    private Donor donor;
    private BloodRequest request;
    private Match match;

    @BeforeEach
    void setUp() {
        matchService = new MatchService(matchRepository, bloodRequestRepository,
                donorRepository, userRepository, notificationService, requestService);

        hospital = User.builder().id(1L).email("hospital@lifelink.test")
                .password("x").role(Role.HOSPITAL).build();
        donorUser = User.builder().id(2L).email("donor@lifelink.test")
                .password("x").role(Role.DONOR).build();
        donor = Donor.builder().id(10L).user(donorUser)
                .bloodType(BloodType.O_NEGATIVE).latitude(24.86).longitude(67.0)
                .available(true).build();
        request = BloodRequest.builder().id(20L).requester(hospital)
                .bloodType(BloodType.O_POSITIVE).quantity(1)
                .urgency(BloodRequest.Urgency.CRITICAL)
                .latitude(24.86).longitude(67.0)
                .status(BloodRequest.Status.OPEN).build();
        match = Match.builder().id(30L).request(request).donor(donor)
                .status(Match.Status.PROPOSED).distanceKm(1.2).build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(User user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of()));
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    @Test
    void donorCanAcceptProposedMatch() {
        loginAs(donorUser);
        when(matchRepository.findById(30L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(inv -> inv.getArgument(0));

        MatchResponse response = matchService.accept(30L);

        assertThat(response.status()).isEqualTo(Match.Status.ACCEPTED);
        verify(notificationService).notifyMatchUpdate(any(Match.class));
    }

    @Test
    void requesterCannotAcceptOnBehalfOfDonor() {
        loginAs(hospital);
        when(matchRepository.findById(30L)).thenReturn(Optional.of(match));

        assertThatThrownBy(() -> matchService.accept(30L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void cannotCompleteProposedMatch() {
        loginAs(hospital);
        when(matchRepository.findById(30L)).thenReturn(Optional.of(match));

        assertThatThrownBy(() -> matchService.transitionComplete(30L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void completingMatchRecordsDonationAndFulfillsRequest() {
        match.setStatus(Match.Status.ACCEPTED);
        loginAs(hospital);
        when(matchRepository.findById(30L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(inv -> inv.getArgument(0));
        when(matchRepository.findByRequest(request)).thenReturn(List.of(match));

        matchService.transitionComplete(30L);

        assertThat(donor.getAvailable()).isFalse();
        assertThat(donor.getLastDonated()).isNotNull();
        verify(donorRepository).save(donor);
        verify(requestService).markFulfilled(request);
        verify(bloodRequestRepository).save(request);
    }

    @Test
    void completingOneOfSeveralUnitsKeepsRequestOpen() {
        request.setQuantity(3);
        match.setStatus(Match.Status.ACCEPTED);
        loginAs(hospital);
        when(matchRepository.findById(30L)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(inv -> inv.getArgument(0));
        when(matchRepository.findByRequest(request)).thenReturn(List.of(match));

        matchService.transitionComplete(30L);

        verify(requestService, never()).markFulfilled(any());
    }

    @Test
    void completedMatchCannotBeCancelled() {
        match.setStatus(Match.Status.COMPLETED);
        loginAs(hospital);
        when(matchRepository.findById(30L)).thenReturn(Optional.of(match));

        assertThatThrownBy(() -> matchService.cancel(30L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void outsiderCannotViewRequestMatches() {
        User outsider = User.builder().id(3L).email("other@lifelink.test")
                .password("x").role(Role.HOSPITAL).build();
        loginAs(outsider);
        when(bloodRequestRepository.findById(20L)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> matchService.findByRequest(20L))
                .isInstanceOf(ForbiddenException.class);
    }
}

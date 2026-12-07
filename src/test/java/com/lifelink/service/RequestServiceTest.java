package com.lifelink.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lifelink.dto.BloodRequestRequest;
import com.lifelink.dto.BloodRequestResponse;
import com.lifelink.exception.ConflictException;
import com.lifelink.exception.ForbiddenException;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.BloodRequestRepository;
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
class RequestServiceTest {

    @Mock private BloodRequestRepository bloodRequestRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notificationService;

    private RequestService requestService;

    private User hospital;
    private BloodRequest request;

    @BeforeEach
    void setUp() {
        requestService = new RequestService(bloodRequestRepository, userRepository,
                notificationService);
        hospital = User.builder().id(1L).email("hospital@lifelink.test")
                .password("x").role(Role.HOSPITAL).build();
        request = BloodRequest.builder().id(20L).requester(hospital)
                .bloodType(BloodType.O_POSITIVE).quantity(2)
                .urgency(BloodRequest.Urgency.HIGH)
                .latitude(24.86).longitude(67.0)
                .status(BloodRequest.Status.OPEN).build();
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
    void createPersistsAndNotifies() {
        loginAs(hospital);
        when(bloodRequestRepository.save(any(BloodRequest.class))).thenAnswer(inv -> {
            BloodRequest saved = inv.getArgument(0);
            saved.setId(21L);
            return saved;
        });

        BloodRequestResponse response = requestService.create(new BloodRequestRequest(
                BloodType.A_POSITIVE, 2, BloodRequest.Urgency.CRITICAL, 24.9, 67.1));

        assertThat(response.id()).isEqualTo(21L);
        assertThat(response.requesterEmail()).isEqualTo("hospital@lifelink.test");
        assertThat(response.status()).isEqualTo(BloodRequest.Status.OPEN);
        verify(notificationService).notifyNewRequest(any(BloodRequest.class));
    }

    @Test
    void requesterCanCancelOpenRequest() {
        loginAs(hospital);
        when(bloodRequestRepository.findById(20L)).thenReturn(Optional.of(request));
        when(bloodRequestRepository.save(any(BloodRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        BloodRequestResponse response = requestService.cancel(20L);

        assertThat(response.status()).isEqualTo(BloodRequest.Status.CANCELLED);
    }

    @Test
    void otherHospitalCannotCancelRequest() {
        User other = User.builder().id(2L).email("other@lifelink.test")
                .password("x").role(Role.HOSPITAL).build();
        loginAs(other);
        when(bloodRequestRepository.findById(20L)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> requestService.cancel(20L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void adminCanCancelAnyRequest() {
        User admin = User.builder().id(3L).email("admin@lifelink.test")
                .password("x").role(Role.ADMIN).build();
        loginAs(admin);
        when(bloodRequestRepository.findById(20L)).thenReturn(Optional.of(request));
        when(bloodRequestRepository.save(any(BloodRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(requestService.cancel(20L).status())
                .isEqualTo(BloodRequest.Status.CANCELLED);
    }

    @Test
    void cannotCancelNonOpenRequest() {
        request.setStatus(BloodRequest.Status.FULFILLED);
        loginAs(hospital);
        when(bloodRequestRepository.findById(20L)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> requestService.cancel(20L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void fulfillMarksRequestAndTimestamp() {
        loginAs(hospital);
        when(bloodRequestRepository.findById(20L)).thenReturn(Optional.of(request));
        when(bloodRequestRepository.save(any(BloodRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        BloodRequestResponse response = requestService.fulfill(20L);

        assertThat(response.status()).isEqualTo(BloodRequest.Status.FULFILLED);
        assertThat(response.fulfilledAt()).isNotNull();
    }
}

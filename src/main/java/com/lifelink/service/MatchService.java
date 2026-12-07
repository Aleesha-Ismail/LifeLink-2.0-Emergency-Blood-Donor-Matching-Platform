package com.lifelink.service;

import com.lifelink.audit.Auditable;
import com.lifelink.dto.MatchResponse;
import com.lifelink.exception.ConflictException;
import com.lifelink.exception.ForbiddenException;
import com.lifelink.exception.NotFoundException;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.Donor;
import com.lifelink.model.Match;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.DonorRepository;
import com.lifelink.repository.MatchRepository;
import com.lifelink.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Match lifecycle state machine:
 * <pre>
 * PROPOSED -> ACCEPTED -> COMPLETED
 *    |  \         |
 *    |   \        v
 *    v    \---> CANCELLED
 * DECLINED
 * </pre>
 */
@Service
public class MatchService {

    private static final Map<Match.Status, Set<Match.Status>> ALLOWED_TRANSITIONS = Map.of(
            Match.Status.PROPOSED, EnumSet.of(Match.Status.ACCEPTED, Match.Status.DECLINED,
                    Match.Status.CANCELLED),
            Match.Status.ACCEPTED, EnumSet.of(Match.Status.COMPLETED, Match.Status.CANCELLED),
            Match.Status.DECLINED, EnumSet.noneOf(Match.Status.class),
            Match.Status.COMPLETED, EnumSet.noneOf(Match.Status.class),
            Match.Status.CANCELLED, EnumSet.noneOf(Match.Status.class));

    private final MatchRepository matchRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final DonorRepository donorRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final RequestService requestService;

    public MatchService(MatchRepository matchRepository,
                        BloodRequestRepository bloodRequestRepository,
                        DonorRepository donorRepository,
                        UserRepository userRepository,
                        NotificationService notificationService,
                        RequestService requestService) {
        this.matchRepository = matchRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.donorRepository = donorRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.requestService = requestService;
    }

    @Transactional(readOnly = true)
    public MatchResponse findById(Long id) {
        return toResponse(requireMatch(id));
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> findByRequest(Long requestId) {
        BloodRequest request = bloodRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Blood request not found: " + requestId));
        User current = currentUser();
        boolean involved = isRequester(current, request) || current.getRole() == Role.ADMIN;
        if (!involved) {
            throw new ForbiddenException("Only the requesting hospital can view its matches");
        }
        return matchRepository.findByRequest(request).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> findMine() {
        return matchRepository.findByDonor_User_Id(currentUser().getId())
                .stream().map(this::toResponse).toList();
    }

    @Auditable(action = "ACCEPT", entityType = "Match")
    @Transactional
    public MatchResponse accept(Long id) {
        Match match = requireMatch(id);
        User current = currentUser();
        boolean isDonor = match.getDonor().getUser().getId().equals(current.getId());
        if (!isDonor && current.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only the matched donor can accept this match");
        }
        return transition(match, Match.Status.ACCEPTED);
    }

    @Auditable(action = "DECLINE", entityType = "Match")
    @Transactional
    public MatchResponse decline(Long id) {
        Match match = requireMatch(id);
        requireDonorRequesterOrAdmin(match);
        return transition(match, Match.Status.DECLINED);
    }

    @Auditable(action = "COMPLETE", entityType = "Match")
    @Transactional
    public MatchResponse transitionComplete(Long id) {
        Match match = requireMatch(id);
        User current = currentUser();
        boolean isRequester = isRequester(current, match.getRequest());
        if (!isRequester && current.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only the requesting hospital can complete this match");
        }
        if (match.getStatus() != Match.Status.ACCEPTED) {
            throw new ConflictException("Only accepted matches can be completed");
        }
        MatchResponse response = transition(match, Match.Status.COMPLETED);

        Donor donor = match.getDonor();
        donor.setLastDonated(Instant.now());
        donor.setAvailable(false);
        donorRepository.save(donor);

        BloodRequest request = match.getRequest();
        long completed = matchRepository.findByRequest(request).stream()
                .filter(m -> m.getStatus() == Match.Status.COMPLETED)
                .count();
        if (completed >= request.getQuantity()
                && request.getStatus() == BloodRequest.Status.OPEN) {
            requestService.markFulfilled(request);
            bloodRequestRepository.save(request);
        }
        return response;
    }

    @Auditable(action = "CANCEL", entityType = "Match")
    @Transactional
    public MatchResponse cancel(Long id) {
        Match match = requireMatch(id);
        requireDonorRequesterOrAdmin(match);
        return transition(match, Match.Status.CANCELLED);
    }

    private MatchResponse transition(Match match, Match.Status target) {
        Set<Match.Status> allowed = ALLOWED_TRANSITIONS.getOrDefault(
                match.getStatus(), Set.of());
        if (!allowed.contains(target)) {
            throw new ConflictException(
                    "Cannot change match from %s to %s".formatted(match.getStatus(), target));
        }
        match.setStatus(target);
        Match saved = matchRepository.save(match);
        notificationService.notifyMatchUpdate(saved);
        return toResponse(saved);
    }

    private Match requireMatch(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Match not found: " + id));
    }

    private void requireDonorRequesterOrAdmin(Match match) {
        User current = currentUser();
        boolean involved = match.getDonor().getUser().getId().equals(current.getId())
                || isRequester(current, match.getRequest());
        if (!involved && current.getRole() != Role.ADMIN) {
            throw new ForbiddenException("You are not part of this match");
        }
    }

    private boolean isRequester(User user, BloodRequest request) {
        return request.getRequester().getId().equals(user.getId());
    }

    private User currentUser() {
        return userRepository.findByEmail(
                        SecurityContextHolder.getContext().getAuthentication().getName())
                .orElseThrow(() -> new NotFoundException("Authenticated user not found"));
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

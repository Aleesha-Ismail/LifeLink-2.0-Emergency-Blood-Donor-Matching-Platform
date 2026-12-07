package com.lifelink.controller;

import com.lifelink.dto.DonorMatchResponse;
import com.lifelink.dto.MatchRequest;
import com.lifelink.dto.MatchResponse;
import com.lifelink.service.MatchService;
import com.lifelink.service.MatchingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@Tag(name = "Matches", description = "Donor-to-request matching and match lifecycle")
public class MatchController {

    private final MatchingService matchingService;
    private final MatchService matchService;

    public MatchController(MatchingService matchingService, MatchService matchService) {
        this.matchingService = matchingService;
        this.matchService = matchService;
    }

    @GetMapping("/requests/{requestId}/candidates")
    @Operation(summary = "Find compatible, distance-ranked donors for a blood request")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<List<DonorMatchResponse>> findCandidates(
            @PathVariable Long requestId,
            @RequestParam(required = false) Double radiusKm) {
        return ResponseEntity.ok(matchingService.findMatches(requestId, radiusKm));
    }

    @PostMapping
    @Operation(summary = "Propose a match between a request and a donor")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<MatchResponse> propose(@Valid @RequestBody MatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(matchingService.proposeMatch(request.requestId(), request.donorId()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a match by id")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<MatchResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.findById(id));
    }

    @GetMapping("/mine")
    @Operation(summary = "List matches where the authenticated user is the donor")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<List<MatchResponse>> mine() {
        return ResponseEntity.ok(matchService.findMine());
    }

    @GetMapping("/request/{requestId}")
    @Operation(summary = "List matches for a request (requesting hospital or admin)")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<List<MatchResponse>> byRequest(@PathVariable Long requestId) {
        return ResponseEntity.ok(matchService.findByRequest(requestId));
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Accept a proposed match (matched donor)")
    @PreAuthorize("hasAnyRole('DONOR', 'ADMIN')")
    public ResponseEntity<MatchResponse> accept(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.accept(id));
    }

    @PostMapping("/{id}/decline")
    @Operation(summary = "Decline a proposed match")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<MatchResponse> decline(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.decline(id));
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Complete an accepted match after donation (requesting hospital or admin)")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<MatchResponse> complete(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.transitionComplete(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a match")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<MatchResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.cancel(id));
    }
}

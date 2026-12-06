package com.lifelink.controller;

import com.lifelink.dto.MatchRequest;
import com.lifelink.dto.MatchResponse;
import com.lifelink.dto.ApiMessage;
import com.lifelink.service.MatchingService;
import com.lifelink.service.RequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
@Tag(name = "Matches", description = "Donor-to-request matching")
@RequiredArgsConstructor
public class MatchController {

    private final MatchingService matchingService;
    private final RequestService requestService;

    @GetMapping("/requests/{requestId}")
    @Operation(summary = "Find compatible, ranked donors for a blood request")
    @Parameter(name = "requestId", description = "Blood request id")
    @Parameter(name = "radiusKm", description = "Search radius in kilometers (default 50)")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<List<MatchingService.DonorMatch>> findMatches(
            @PathVariable Long requestId,
            @RequestParam(defaultValue = "50") double radiusKm) {
        return ResponseEntity.ok(matchingService.findMatches(requestId, radiusKm));
    }

    @PostMapping
    @Operation(summary = "Propose a match between a request and a donor")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<MatchResponse> create(@Valid @RequestBody MatchRequest request) {
        MatchingService.ProposedMatch proposed =
                matchingService.proposeMatch(request.getRequestId(), request.getDonorId());
        return ResponseEntity.ok(MatchResponse.builder()
                .requestId(proposed.requestId())
                .donorId(proposed.donorId())
                .build());
    }
}

package com.lifelink.controller;

import com.lifelink.dto.BloodRequestRequest;
import com.lifelink.dto.BloodRequestResponse;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.service.RequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requests")
@Tag(name = "Blood Requests", description = "Emergency blood requests from hospitals")
public class RequestController {

    private final RequestService requestService;

    public RequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    @Operation(summary = "List blood requests (paged, filterable)")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<Page<BloodRequestResponse>> search(
            @RequestParam(required = false) BloodRequest.Status status,
            @RequestParam(required = false) BloodRequest.Urgency urgency,
            @RequestParam(required = false) BloodType bloodType,
            @PageableDefault(size = 20, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(requestService.search(status, urgency, bloodType, pageable));
    }

    @PostMapping
    @Operation(summary = "Create a new blood request")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<BloodRequestResponse> create(
            @Valid @RequestBody BloodRequestRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a blood request by id")
    @PreAuthorize("hasAnyRole('DONOR', 'HOSPITAL', 'ADMIN')")
    public ResponseEntity<BloodRequestResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.findById(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel a blood request (requester or admin)")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<BloodRequestResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.cancel(id));
    }

    @PostMapping("/{id}/fulfill")
    @Operation(summary = "Mark a blood request as fulfilled (requester or admin)")
    @PreAuthorize("hasAnyRole('HOSPITAL', 'ADMIN')")
    public ResponseEntity<BloodRequestResponse> fulfill(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.fulfill(id));
    }
}

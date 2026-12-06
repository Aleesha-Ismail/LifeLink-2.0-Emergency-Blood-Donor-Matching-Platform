package com.lifelink.repository;

import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodRequest.Status;
import com.lifelink.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {

    List<BloodRequest> findByRequester(User requester);

    List<BloodRequest> findByStatus(Status status);

    Optional<BloodRequest> findByIdAndRequester(Long id, User requester);
}

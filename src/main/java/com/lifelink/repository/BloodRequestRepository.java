package com.lifelink.repository;

import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodRequest.Status;
import com.lifelink.model.BloodType;
import com.lifelink.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {

    List<BloodRequest> findByRequester(User requester);

    List<BloodRequest> findByStatus(Status status);

    Optional<BloodRequest> findByIdAndRequester(Long id, User requester);

    long countByStatus(Status status);

    @Query("""
            select r from BloodRequest r
            where (:status is null or r.status = :status)
              and (:urgency is null or r.urgency = :urgency)
              and (:bloodType is null or r.bloodType = :bloodType)
            """)
    Page<BloodRequest> search(
            @Param("status") Status status,
            @Param("urgency") BloodRequest.Urgency urgency,
            @Param("bloodType") BloodType bloodType,
            Pageable pageable);
}

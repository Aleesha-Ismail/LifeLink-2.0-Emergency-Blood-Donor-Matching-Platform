package com.lifelink.repository;

import com.lifelink.model.BloodRequest;
import com.lifelink.model.Donor;
import com.lifelink.model.Match;
import com.lifelink.model.Match.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findByRequest(BloodRequest request);

    List<Match> findByDonor(Donor donor);

    List<Match> findByDonor_User_Id(Long userId);

    Optional<Match> findByRequestAndDonor(BloodRequest request, Donor donor);

    List<Match> findByStatus(Status status);

    long countByStatus(Status status);

    boolean existsByRequestAndDonorAndStatusIn(
            BloodRequest request, Donor donor, List<Status> statuses);
}

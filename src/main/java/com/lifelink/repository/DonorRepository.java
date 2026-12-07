package com.lifelink.repository;

import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import com.lifelink.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface DonorRepository extends JpaRepository<Donor, Long> {

    Optional<Donor> findByUser(User user);

    Optional<Donor> findByUserId(Long userId);

    Page<Donor> findByAvailableTrue(Pageable pageable);

    Page<Donor> findByAvailableTrueAndBloodType(BloodType bloodType, Pageable pageable);

    long countByAvailableTrue();

    /**
     * Bounding-box pre-filter so the database only returns donors that could
     * possibly be inside the requested radius. Exact distance is computed in
     * memory with the Haversine formula afterwards.
     */
    @Query("""
            select d from Donor d
            where d.available = true
              and d.bloodType in :bloodTypes
              and d.latitude between :minLat and :maxLat
              and d.longitude between :minLon and :maxLon
            """)
    List<Donor> findCandidatesInBoundingBox(
            @Param("bloodTypes") Set<BloodType> bloodTypes,
            @Param("minLat") double minLat,
            @Param("maxLat") double maxLat,
            @Param("minLon") double minLon,
            @Param("maxLon") double maxLon);
}

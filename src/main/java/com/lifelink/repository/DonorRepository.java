package com.lifelink.repository;

import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface DonorRepository extends JpaRepository<Donor, Long> {

    Optional<Donor> findByUser(User user);

    List<Donor> findByAvailableTrue();

    List<Donor> findByBloodTypeInAndAvailableTrue(Set<BloodType> bloodTypes);
}

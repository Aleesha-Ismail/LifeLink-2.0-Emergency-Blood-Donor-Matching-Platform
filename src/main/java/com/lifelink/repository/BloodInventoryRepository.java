package com.lifelink.repository;

import com.lifelink.model.BloodInventory;
import com.lifelink.model.BloodType;
import com.lifelink.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BloodInventoryRepository extends JpaRepository<BloodInventory, Long> {

    List<BloodInventory> findByHospital(User hospital);

    Optional<BloodInventory> findByHospitalAndBloodType(User hospital, BloodType bloodType);

    @Query("select coalesce(sum(i.units), 0) from BloodInventory i where i.bloodType = :bloodType")
    long totalUnitsByBloodType(BloodType bloodType);

    @Query("""
            select i from BloodInventory i
            where i.units <= :threshold
            order by i.units asc
            """)
    List<BloodInventory> findLowStock(int threshold);
}

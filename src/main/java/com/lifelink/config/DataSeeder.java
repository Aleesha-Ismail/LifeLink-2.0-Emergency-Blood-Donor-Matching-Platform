package com.lifelink.config;

import com.lifelink.model.BloodInventory;
import com.lifelink.model.BloodRequest;
import com.lifelink.model.BloodType;
import com.lifelink.model.Donor;
import com.lifelink.model.Role;
import com.lifelink.model.User;
import com.lifelink.repository.BloodInventoryRepository;
import com.lifelink.repository.BloodRequestRepository;
import com.lifelink.repository.DonorRepository;
import com.lifelink.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds demo accounts and data for local development. Never runs in production
 * (only active with the {@code dev} profile) and is idempotent.
 */
@Component
@Profile("dev")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String DEMO_PASSWORD = "Password123!";

    private final UserRepository userRepository;
    private final DonorRepository donorRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final BloodInventoryRepository inventoryRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      DonorRepository donorRepository,
                      BloodRequestRepository bloodRequestRepository,
                      BloodInventoryRepository inventoryRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.donorRepository = donorRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.inventoryRepository = inventoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmail("admin@lifelink.test")) {
            log.info("Demo data already present, skipping seeding");
            return;
        }
        User admin = user("admin@lifelink.test", "LifeLink Admin", Role.ADMIN);
        User hospital = user("hospital@lifelink.test", "City General Hospital", Role.HOSPITAL);
        User donorUser = user("donor@lifelink.test", "Ayesha Khan", Role.DONOR);
        User donor2 = user("donor2@lifelink.test", "Bilal Ahmed", Role.DONOR);
        userRepository.saveAll(java.util.List.of(admin, hospital, donorUser, donor2));

        Donor donor = donorRepository.save(Donor.builder()
                .user(donorUser).bloodType(BloodType.O_NEGATIVE)
                .latitude(24.8607).longitude(67.0011).available(true).build());
        donorRepository.save(Donor.builder()
                .user(donor2).bloodType(BloodType.A_POSITIVE)
                .latitude(24.8712).longitude(67.0301).available(true).build());

        bloodRequestRepository.save(BloodRequest.builder()
                .requester(hospital).bloodType(BloodType.O_POSITIVE)
                .quantity(2).urgency(BloodRequest.Urgency.CRITICAL)
                .latitude(24.8607).longitude(67.0011)
                .status(BloodRequest.Status.OPEN).build());

        inventoryRepository.save(BloodInventory.builder()
                .hospital(hospital).bloodType(BloodType.O_POSITIVE).units(4).build());
        inventoryRepository.save(BloodInventory.builder()
                .hospital(hospital).bloodType(BloodType.A_POSITIVE).units(12).build());

        log.info("Seeded demo data. Login with {} / {} (admin, hospital, donor@lifelink.test, donor2@lifelink.test). Donor id: {}",
                "admin@lifelink.test", DEMO_PASSWORD, donor.getId());
    }

    private User user(String email, String fullName, Role role) {
        return User.builder()
                .email(email)
                .fullName(fullName)
                .password(passwordEncoder.encode(DEMO_PASSWORD))
                .role(role)
                .build();
    }
}

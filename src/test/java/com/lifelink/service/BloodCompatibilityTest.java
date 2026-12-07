package com.lifelink.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.lifelink.model.BloodType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BloodCompatibilityTest {

    @Test
    void oNegativeIsUniversalDonor() {
        for (BloodType recipient : BloodType.values()) {
            assertThat(BloodCompatibility.canDonate(BloodType.O_NEGATIVE, recipient))
                    .as("O- can donate to " + recipient)
                    .isTrue();
        }
    }

    @Test
    void abPositiveIsUniversalRecipient() {
        assertThat(BloodCompatibility.compatibleDonorTypes(BloodType.AB_POSITIVE))
                .containsExactlyInAnyOrder(BloodType.values());
    }

    @Test
    void aPositiveRecipientAcceptsExpectedDonors() {
        assertThat(BloodCompatibility.compatibleDonorTypes(BloodType.A_POSITIVE))
                .containsExactlyInAnyOrder(
                        BloodType.A_POSITIVE, BloodType.A_NEGATIVE,
                        BloodType.O_POSITIVE, BloodType.O_NEGATIVE);
    }

    @Test
    void bPositiveDonorCannotGiveToAPositiveRecipient() {
        assertThat(BloodCompatibility.canDonate(BloodType.B_POSITIVE, BloodType.A_POSITIVE)).isFalse();
    }

    @Test
    void abPositiveDonorCanOnlyGiveToAbPositive() {
        assertThat(BloodCompatibility.canDonate(BloodType.AB_POSITIVE, BloodType.AB_POSITIVE)).isTrue();
        assertThat(BloodCompatibility.canDonate(BloodType.AB_POSITIVE, BloodType.A_POSITIVE)).isFalse();
        assertThat(BloodCompatibility.canDonate(BloodType.AB_POSITIVE, BloodType.O_POSITIVE)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(BloodType.class)
    void everyRecipientTypeHasAtLeastItselfCompatible(BloodType recipient) {
        assertThat(BloodCompatibility.compatibleDonorTypes(recipient))
                .as("recipient " + recipient)
                .isNotEmpty()
                .contains(recipient);
    }
}

package com.lifelink.service;

import com.lifelink.model.BloodType;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Blood-type compatibility rules.
 *
 * <p>For a recipient type, {@link #compatibleDonorTypes(BloodType)} returns the
 * donor types whose red cells can safely be transfused. O-negative is the
 * universal donor; AB-positive is the universal recipient.</p>
 */
public final class BloodCompatibility {

    private static final Map<BloodType, Set<BloodType>> RECIPIENT_TO_DONORS = new EnumMap<>(BloodType.class);

    static {
        RECIPIENT_TO_DONORS.put(BloodType.O_POSITIVE, EnumSet.of(BloodType.O_POSITIVE, BloodType.O_NEGATIVE));
        RECIPIENT_TO_DONORS.put(BloodType.O_NEGATIVE, EnumSet.of(BloodType.O_NEGATIVE));
        RECIPIENT_TO_DONORS.put(BloodType.A_POSITIVE, EnumSet.of(
                BloodType.A_POSITIVE, BloodType.A_NEGATIVE,
                BloodType.O_POSITIVE, BloodType.O_NEGATIVE));
        RECIPIENT_TO_DONORS.put(BloodType.A_NEGATIVE, EnumSet.of(
                BloodType.A_NEGATIVE, BloodType.O_NEGATIVE));
        RECIPIENT_TO_DONORS.put(BloodType.B_POSITIVE, EnumSet.of(
                BloodType.B_POSITIVE, BloodType.B_NEGATIVE,
                BloodType.O_POSITIVE, BloodType.O_NEGATIVE));
        RECIPIENT_TO_DONORS.put(BloodType.B_NEGATIVE, EnumSet.of(
                BloodType.B_NEGATIVE, BloodType.O_NEGATIVE));
        RECIPIENT_TO_DONORS.put(BloodType.AB_POSITIVE, EnumSet.allOf(BloodType.class));
        RECIPIENT_TO_DONORS.put(BloodType.AB_NEGATIVE, EnumSet.of(
                BloodType.AB_NEGATIVE, BloodType.A_NEGATIVE,
                BloodType.B_NEGATIVE, BloodType.O_NEGATIVE));
    }

    private BloodCompatibility() {
    }

    public static Set<BloodType> compatibleDonorTypes(BloodType recipient) {
        return Set.copyOf(RECIPIENT_TO_DONORS.getOrDefault(recipient, Set.of()));
    }

    public static boolean canDonate(BloodType donor, BloodType recipient) {
        return RECIPIENT_TO_DONORS.getOrDefault(recipient, Set.of()).contains(donor);
    }
}

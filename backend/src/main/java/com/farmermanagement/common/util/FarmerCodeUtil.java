package com.farmermanagement.common.util;

import com.farmermanagement.farmer.entity.Farmer;

public final class FarmerCodeUtil {

    private FarmerCodeUtil() {
    }

    public static String formatFarmerCode(String kebeleCode, long sequenceNumber) {
        return String.format("FARMER-%s-ET-%04d", kebeleCode, sequenceNumber);
    }
}

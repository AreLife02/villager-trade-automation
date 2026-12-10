package com.example.farmerautomation.trade;

import java.util.Map;

/** Pure verification of the inventory delta expected from one server-confirmed merchant trade. */
public final class TradeDeltaVerifier {
    private TradeDeltaVerifier() { }

    /**
     * Every item touched by the offer must have its exact expected count after the transaction.
     * Unrelated inventory changes are ignored; missing, extra, or partial trade deltas are rejected.
     */
    public static boolean matches(Map<String, Integer> before,
                                  Map<String, Integer> after,
                                  Map<String, Integer> expectedDelta) {
        if (before == null || after == null || expectedDelta == null || expectedDelta.isEmpty()) return false;
        for (Map.Entry<String, Integer> expected : expectedDelta.entrySet()) {
            if (expected.getKey() == null || expected.getValue() == null) return false;
            long expectedCount = (long) before.getOrDefault(expected.getKey(), 0) + expected.getValue();
            if (expectedCount < 0 || expectedCount > Integer.MAX_VALUE) return false;
            if (after.getOrDefault(expected.getKey(), 0) != (int) expectedCount) return false;
        }
        return true;
    }
}

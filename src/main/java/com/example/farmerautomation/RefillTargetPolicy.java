package com.example.farmerautomation;

/** Calculates the minimum carrot inventory needed before returning from Shop for one blocked offer. */
public final class RefillTargetPolicy {
    private RefillTargetPolicy() { }

    public static int targetFor(int currentCarrots, int requiredForNextTrade) {
        if (currentCarrots < 0) throw new IllegalArgumentException("currentCarrots cannot be negative");
        if (requiredForNextTrade <= 0) throw new IllegalArgumentException("requiredForNextTrade must be positive");
        long target = (long) currentCarrots + requiredForNextTrade;
        return (int) Math.min(Integer.MAX_VALUE, target);
    }
}

package com.example.farmerautomation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RefillTargetPolicyTest {
    @Test
    void requestsOnlyEnoughToCoverTheNextBlockedTrade() {
        assertEquals(22, RefillTargetPolicy.targetFor(0, 22));
        assertEquals(72, RefillTargetPolicy.targetFor(50, 22));
    }

    @Test
    void safelySaturatesAtMaximumIntegerCount() {
        assertEquals(Integer.MAX_VALUE, RefillTargetPolicy.targetFor(Integer.MAX_VALUE - 4, 22));
    }

    @Test
    void rejectsInvalidCounts() {
        assertThrows(IllegalArgumentException.class, () -> RefillTargetPolicy.targetFor(-1, 22));
        assertThrows(IllegalArgumentException.class, () -> RefillTargetPolicy.targetFor(10, 0));
        assertThrows(IllegalArgumentException.class, () -> RefillTargetPolicy.targetFor(10, -1));
    }
}

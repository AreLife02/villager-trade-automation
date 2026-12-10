package com.example.farmerautomation.trade;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class OfferBlockTrackerTest {
    @Test
    void recordsValidOfferIndexesOnlyOnce() {
        Set<Integer> blocked = new HashSet<>();

        assertTrue(OfferBlockTracker.block(blocked, 3));
        assertFalse(OfferBlockTracker.block(blocked, 3));
        assertFalse(OfferBlockTracker.block(blocked, -1));
        assertEquals(Set.of(3), blocked);
    }

    @Test
    void rejectsMissingBlockSet() {
        assertFalse(OfferBlockTracker.block(null, 0));
    }
}

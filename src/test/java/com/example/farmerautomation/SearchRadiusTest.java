package com.example.farmerautomation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SearchRadiusTest {
    @Test
    void includesEntitiesOnOrInsideConfiguredRadius() {
        assertTrue(SearchRadius.contains(0.0, 16.0));
        assertTrue(SearchRadius.contains(16.0 * 16.0, 16.0));
        assertTrue(SearchRadius.contains(15.0 * 15.0, 16.0));
    }

    @Test
    void excludesEntitiesOutsideSphericalRadiusEvenInsideExpandedBoxCorners() {
        // A villager at (16, 16, 16) is inside the broad-phase AABB but outside a 16-block sphere.
        double cornerDistanceSquared = 16.0 * 16.0 * 3.0;
        assertFalse(SearchRadius.contains(cornerDistanceSquared, 16.0));
    }

    @Test
    void rejectsNegativeAndNonFiniteInputs() {
        assertFalse(SearchRadius.contains(-1.0, 16.0));
        assertFalse(SearchRadius.contains(Double.NaN, 16.0));
        assertFalse(SearchRadius.contains(1.0, Double.NaN));
        assertFalse(SearchRadius.contains(1.0, -1.0));
    }
}

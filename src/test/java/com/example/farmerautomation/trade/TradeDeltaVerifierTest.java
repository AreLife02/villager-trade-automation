package com.example.farmerautomation.trade;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TradeDeltaVerifierTest {
    @Test
    void acceptsExactInputAndOutputDelta() {
        assertTrue(TradeDeltaVerifier.matches(
                Map.of("minecraft:carrot", 64),
                Map.of("minecraft:carrot", 42, "minecraft:emerald", 1),
                Map.of("minecraft:carrot", -22, "minecraft:emerald", 1)));
    }

    @Test
    void ignoresUnrelatedInventoryChanges() {
        assertTrue(TradeDeltaVerifier.matches(
                Map.of("minecraft:carrot", 64),
                Map.of("minecraft:carrot", 42, "minecraft:emerald", 1, "minecraft:dirt", 3),
                Map.of("minecraft:carrot", -22, "minecraft:emerald", 1)));
    }

    @Test
    void rejectsMissingOrPartialOutput() {
        assertFalse(TradeDeltaVerifier.matches(
                Map.of("minecraft:carrot", 64),
                Map.of("minecraft:carrot", 42),
                Map.of("minecraft:carrot", -22, "minecraft:emerald", 1)));
        assertFalse(TradeDeltaVerifier.matches(
                Map.of("minecraft:carrot", 64),
                Map.of("minecraft:carrot", 42, "minecraft:emerald", 0),
                Map.of("minecraft:carrot", -22, "minecraft:emerald", 1)));
    }

    @Test
    void rejectsIncorrectInputConsumptionAndUnexpectedOutputCount() {
        assertFalse(TradeDeltaVerifier.matches(
                Map.of("minecraft:carrot", 64),
                Map.of("minecraft:carrot", 43, "minecraft:emerald", 1),
                Map.of("minecraft:carrot", -22, "minecraft:emerald", 1)));
        assertFalse(TradeDeltaVerifier.matches(
                Map.of("minecraft:carrot", 64),
                Map.of("minecraft:carrot", 42, "minecraft:emerald", 2),
                Map.of("minecraft:carrot", -22, "minecraft:emerald", 1)));
    }

    @Test
    void rejectsNullOrEmptySnapshots() {
        assertFalse(TradeDeltaVerifier.matches(null, Map.of(), Map.of("minecraft:emerald", 1)));
        assertFalse(TradeDeltaVerifier.matches(Map.of(), null, Map.of("minecraft:emerald", 1)));
        assertFalse(TradeDeltaVerifier.matches(Map.of(), Map.of(), Map.of()));
    }
}

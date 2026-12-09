package com.example.farmerautomation.goal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GoalRetryTimerTest {
    @Test
    void doesNotRetryBeforeConfiguredInterval() {
        GoalRetryTimer timer = new GoalRetryTimer(3);

        assertFalse(timer.tick());
        assertFalse(timer.tick());
    }

    @Test
    void retriesExactlyAtIntervalAndStartsANewInterval() {
        GoalRetryTimer timer = new GoalRetryTimer(2);

        assertFalse(timer.tick());
        assertTrue(timer.tick());
        assertFalse(timer.tick());
        assertTrue(timer.tick());
    }

    @Test
    void resetClearsElapsedTicks() {
        GoalRetryTimer timer = new GoalRetryTimer(3);
        timer.tick();
        timer.tick();

        timer.reset();

        assertFalse(timer.tick());
        assertFalse(timer.tick());
        assertTrue(timer.tick());
    }

    @Test
    void rejectsNonPositiveIntervals() {
        assertThrows(IllegalArgumentException.class, () -> new GoalRetryTimer(0));
        assertThrows(IllegalArgumentException.class, () -> new GoalRetryTimer(-1));
    }
}

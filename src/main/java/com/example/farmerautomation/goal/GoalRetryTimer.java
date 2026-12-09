package com.example.farmerautomation.goal;

/** Counts client ticks between retries of goals that are temporarily waiting. */
public final class GoalRetryTimer {
    public static final int DEFAULT_DELAY_TICKS = 200;

    private final int delayTicks;
    private int elapsedTicks;

    public GoalRetryTimer() {
        this(DEFAULT_DELAY_TICKS);
    }

    public GoalRetryTimer(int delayTicks) {
        if (delayTicks <= 0) {
            throw new IllegalArgumentException("delayTicks must be greater than zero");
        }
        this.delayTicks = delayTicks;
    }

    /** Returns true exactly once per elapsed retry interval. */
    public boolean tick() {
        if (++elapsedTicks < delayTicks) return false;
        elapsedTicks = 0;
        return true;
    }

    public void reset() {
        elapsedTicks = 0;
    }
}

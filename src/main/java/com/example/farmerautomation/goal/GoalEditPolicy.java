package com.example.farmerautomation.goal;

import com.example.farmerautomation.AutomationState;

/** Prevents goal mutations while a cycle may still hold references to configured goals. */
public final class GoalEditPolicy {
    private GoalEditPolicy() { }

    public static boolean canEditGoals(AutomationState state) {
        return state == AutomationState.IDLE
                || state == AutomationState.ERROR
                || state == AutomationState.COMPLETED;
    }
}

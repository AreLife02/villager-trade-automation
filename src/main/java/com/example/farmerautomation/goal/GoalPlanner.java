package com.example.farmerautomation.goal;

import java.util.List;

/** Deterministic priority selection for product goals; deliberately has no Minecraft dependency. */
public final class GoalPlanner {
    private GoalPlanner() { }

    public enum SelectionState {
        READY,
        ALL_COMPLETE,
        ALL_WAITING,
        NO_GOALS
    }

    public record Selection(SelectionState state, ProductTarget target) { }

    /**
     * Selects the eligible goal with the lowest numeric priority. Equal priorities retain
     * their order in the supplied list. Waiting and completed goals are not selected.
     */
    public static Selection selectNext(List<ProductTarget> goals) {
        if (goals == null || goals.isEmpty()) {
            return new Selection(SelectionState.NO_GOALS, null);
        }

        ProductTarget best = null;
        boolean anyValid = false;
        boolean allComplete = true;

        for (ProductTarget goal : goals) {
            if (goal == null || !goal.isValid()) continue;
            anyValid = true;
            goal.normalizeStatus();

            // Only one goal may remain ACTIVE. A previously active but unfinished goal
            // becomes eligible again and competes by its configured priority.
            if (goal.status == GoalStatus.ACTIVE) {
                goal.status = GoalStatus.PENDING;
            }

            if (goal.isComplete()) continue;
            allComplete = false;

            if (goal.status == GoalStatus.WAITING) continue;
            if (best == null || goal.priority < best.priority) {
                best = goal;
            }
        }

        if (!anyValid) {
            return new Selection(SelectionState.NO_GOALS, null);
        }
        if (best != null) {
            best.status = GoalStatus.ACTIVE;
            return new Selection(SelectionState.READY, best);
        }
        if (allComplete) {
            return new Selection(SelectionState.ALL_COMPLETE, null);
        }
        return new Selection(SelectionState.ALL_WAITING, null);
    }
}

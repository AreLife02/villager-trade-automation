package com.example.farmerautomation.goal;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoalPlannerTest {
    private static ProductTarget goal(String item, int target, int priority) {
        return new ProductTarget(item, target, priority);
    }

    @Test
    void selectsLowestNumericPriorityFirst() {
        var low = goal("minecraft:bread", 64, 3);
        var high = goal("minecraft:emerald", 1000, 1);
        var medium = goal("minecraft:golden_carrot", 32, 2);

        var selection = GoalPlanner.selectNext(List.of(low, high, medium));

        assertEquals(GoalPlanner.SelectionState.READY, selection.state());
        assertSame(high, selection.target());
        assertEquals(GoalStatus.ACTIVE, high.status);
    }

    @Test
    void demotesPreviouslyActiveGoalWhenHigherPriorityGoalIsSelected() {
        var previous = goal("minecraft:bread", 64, 3);
        previous.status = GoalStatus.ACTIVE;
        var higherPriority = goal("minecraft:emerald", 1000, 1);

        var selection = GoalPlanner.selectNext(List.of(previous, higherPriority));

        assertSame(higherPriority, selection.target());
        assertEquals(GoalStatus.PENDING, previous.status);
        assertEquals(GoalStatus.ACTIVE, higherPriority.status);
    }

    @Test
    void preservesInsertionOrderForEqualPriorities() {
        var first = goal("minecraft:bread", 64, 1);
        var second = goal("minecraft:emerald", 64, 1);

        var selection = GoalPlanner.selectNext(List.of(first, second));

        assertSame(first, selection.target());
    }

    @Test
    void skipsCompletedGoals() {
        var completed = goal("minecraft:emerald", 10, 1);
        completed.recordCollected(10);
        var next = goal("minecraft:bread", 64, 2);

        var selection = GoalPlanner.selectNext(List.of(completed, next));

        assertSame(next, selection.target());
        assertEquals(GoalStatus.COMPLETED, completed.status);
    }

    @Test
    void skipsWaitingGoalAndSelectsAnotherReadyGoal() {
        var waiting = goal("minecraft:emerald", 100, 1);
        waiting.markWaiting("Köylü stoğu tükendi");
        var ready = goal("minecraft:bread", 64, 2);

        var selection = GoalPlanner.selectNext(List.of(waiting, ready));

        assertSame(ready, selection.target());
        assertEquals(GoalStatus.WAITING, waiting.status);
    }

    @Test
    void reportsAllWaitingWhenNoReadyGoalRemains() {
        var first = goal("minecraft:emerald", 100, 1);
        var second = goal("minecraft:bread", 64, 2);
        first.markWaiting("Stok yok");
        second.markWaiting("Envanter dolu");

        var selection = GoalPlanner.selectNext(List.of(first, second));

        assertEquals(GoalPlanner.SelectionState.ALL_WAITING, selection.state());
        assertNull(selection.target());
    }

    @Test
    void reportsAllCompleteOnlyWhenEveryValidGoalIsComplete() {
        var first = goal("minecraft:emerald", 10, 1);
        var second = goal("minecraft:bread", 64, 2);
        first.recordCollected(10);
        second.recordCollected(64);

        var selection = GoalPlanner.selectNext(List.of(first, second));

        assertEquals(GoalPlanner.SelectionState.ALL_COMPLETE, selection.state());
        assertNull(selection.target());
    }

    @Test
    void reportsNoGoalsForNullEmptyOrOnlyInvalidEntries() {
        assertEquals(GoalPlanner.SelectionState.NO_GOALS, GoalPlanner.selectNext(null).state());
        assertEquals(GoalPlanner.SelectionState.NO_GOALS, GoalPlanner.selectNext(List.of()).state());

        var invalid = new ProductTarget();
        assertEquals(GoalPlanner.SelectionState.NO_GOALS,
                GoalPlanner.selectNext(Arrays.asList(null, invalid)).state());
    }

    @Test
    void completingFirstGoalSelectsSecondWithoutReactivatingCompletedGoal() {
        var first = goal("minecraft:emerald", 16, 1);
        var second = goal("minecraft:bread", 32, 2);

        var initial = GoalPlanner.selectNext(List.of(first, second));
        assertSame(first, initial.target());

        first.recordCollected(16);
        var next = GoalPlanner.selectNext(List.of(first, second));

        assertEquals(GoalPlanner.SelectionState.READY, next.state());
        assertSame(second, next.target());
        assertEquals(GoalStatus.COMPLETED, first.status);
        assertEquals(16, first.currentCount);
        assertEquals(GoalStatus.ACTIVE, second.status);
    }

    @Test
    void waitingGoalIsRetriedAfterOtherGoalCompletes() {
        var waiting = goal("minecraft:emerald", 16, 1);
        var ready = goal("minecraft:bread", 32, 2);
        waiting.markWaiting("Bu turda uygun köylü bulunamadı");

        var firstSelection = GoalPlanner.selectNext(List.of(waiting, ready));
        assertSame(ready, firstSelection.target());
        assertEquals(GoalStatus.WAITING, waiting.status);

        ready.recordCollected(32);
        var noReadyGoal = GoalPlanner.selectNext(List.of(waiting, ready));
        assertEquals(GoalPlanner.SelectionState.ALL_WAITING, noReadyGoal.state());

        waiting.resume();
        var retrySelection = GoalPlanner.selectNext(List.of(waiting, ready));
        assertEquals(GoalPlanner.SelectionState.READY, retrySelection.state());
        assertSame(waiting, retrySelection.target());
        assertEquals(GoalStatus.ACTIVE, waiting.status);
        assertEquals(GoalStatus.COMPLETED, ready.status);
    }

    @Test
    void completedGoalCannotBeSelectedAgainAfterRepeatedPlanning() {
        var completed = goal("minecraft:emerald", 16, 1);
        var pending = goal("minecraft:bread", 32, 2);
        completed.recordCollected(16);

        var first = GoalPlanner.selectNext(List.of(completed, pending));
        var second = GoalPlanner.selectNext(List.of(completed, pending));

        assertSame(pending, first.target());
        assertSame(pending, second.target());
        assertEquals(GoalStatus.COMPLETED, completed.status);
        assertEquals(16, completed.currentCount);
    }

    @Test
    void calculatesProgressAndRemainingCountSafely() {
        var target = goal("minecraft:emerald", 100, 1);
        target.recordCollected(35);

        assertEquals(35, target.progressPercent());
        assertEquals(65, target.remainingCount());

        target.recordCollected(100);
        assertEquals(100, target.progressPercent());
        assertEquals(0, target.remainingCount());
        assertTrue(target.isComplete());
        assertEquals(GoalStatus.COMPLETED, target.status);
    }

    @Test
    void capsConfirmedProgressAtTargetAndIgnoresFurtherOutput() {
        var target = goal("minecraft:emerald", 10, 1);

        target.recordCollected(7);
        target.recordCollected(8);
        target.recordCollected(5);

        assertEquals(10, target.currentCount);
        assertEquals(0, target.remainingCount());
        assertEquals(100, target.progressPercent());
        assertEquals(GoalStatus.COMPLETED, target.status);
    }

    @Test
    void recordsOnlyPositiveCumulativeProgress() {
        var target = goal("minecraft:emerald", 100, 1);
        target.recordCollected(12);
        target.recordCollected(0);
        target.recordCollected(-4);

        assertEquals(12, target.currentCount);
        assertEquals(GoalStatus.ACTIVE, target.status);
    }

    @Test
    void waitingGoalCanResumeAndClearItsReason() {
        var target = goal("minecraft:emerald", 100, 1);
        target.markWaiting("Stok tükendi");

        target.resume();

        assertEquals(GoalStatus.PENDING, target.status);
        assertNull(target.waitingReason);
    }

    @Test
    void skipsMalformedLoadedGoalWithoutCrashing() {
        var malformed = new ProductTarget();
        malformed.itemId = "minecraft:emerald";
        malformed.targetCount = -1;
        malformed.priority = 1;
        var ready = goal("minecraft:bread", 64, 2);

        var selection = GoalPlanner.selectNext(Arrays.asList(malformed, ready));

        assertSame(ready, selection.target());
    }

    @Test
    void rejectsInvalidNewGoals() {
        assertThrows(IllegalArgumentException.class, () -> goal(" ", 10, 1));
        assertThrows(IllegalArgumentException.class, () -> goal("minecraft:emerald", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> goal("minecraft:emerald", 10, 0));
        assertThrows(IllegalArgumentException.class, () -> goal("minecraft:Bad Item", 10, 1));
    }
}

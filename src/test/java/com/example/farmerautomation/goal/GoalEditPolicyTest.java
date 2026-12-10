package com.example.farmerautomation.goal;

import com.example.farmerautomation.AutomationState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GoalEditPolicyTest {
    @Test
    void allowsGoalEditsOnlyWhenNoAutomationSessionIsActive() {
        assertTrue(GoalEditPolicy.canEditGoals(AutomationState.IDLE));
        assertTrue(GoalEditPolicy.canEditGoals(AutomationState.ERROR));
        assertTrue(GoalEditPolicy.canEditGoals(AutomationState.COMPLETED));

        assertFalse(GoalEditPolicy.canEditGoals(AutomationState.CYCLE));
        assertFalse(GoalEditPolicy.canEditGoals(AutomationState.WAITING_FOR_GOALS));
        assertFalse(GoalEditPolicy.canEditGoals(AutomationState.PAUSED));
        assertFalse(GoalEditPolicy.canEditGoals(AutomationState.NAVIGATING));
        assertFalse(GoalEditPolicy.canEditGoals(AutomationState.TRADING));
    }

    @Test
    void treatsNullStateAsNotEditable() {
        assertFalse(GoalEditPolicy.canEditGoals(null));
    }
}

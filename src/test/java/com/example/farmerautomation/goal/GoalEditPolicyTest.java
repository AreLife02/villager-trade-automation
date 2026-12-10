package com.example.farmerautomation.goal;

import com.example.farmerautomation.AutomationState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GoalEditPolicyTest {
    @Test
    void allowsGoalEditsOnlyWhenNoAutomationSessionIsActive() {
        for (AutomationState state : AutomationState.values()) {
            boolean expected = state == AutomationState.IDLE
                    || state == AutomationState.ERROR
                    || state == AutomationState.COMPLETED;
            assertEquals(expected, GoalEditPolicy.canEditGoals(state), state.name());
        }
    }

    @Test
    void treatsNullStateAsNotEditable() {
        assertFalse(GoalEditPolicy.canEditGoals(null));
    }
}

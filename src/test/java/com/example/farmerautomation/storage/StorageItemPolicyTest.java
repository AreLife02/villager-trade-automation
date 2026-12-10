package com.example.farmerautomation.storage;

import com.example.farmerautomation.goal.ProductTarget;
import com.example.farmerautomation.goal.GoalStatus;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StorageItemPolicyTest {
    @Test
    void fallsBackToEmeraldsWhenNoProductGoalsExist() {
        assertEquals(List.of("minecraft:emerald"), StorageItemPolicy.itemIds(null));
        assertEquals(List.of("minecraft:emerald"), StorageItemPolicy.itemIds(List.of()));
    }

    @Test
    void returnsUniqueGoalItemsInStableInsertionOrder() {
        var goals = List.of(
                new ProductTarget("minecraft:bread", 64, 1),
                new ProductTarget("minecraft:emerald", 128, 2),
                new ProductTarget("minecraft:bread", 128, 3));

        assertEquals(List.of("minecraft:bread", "minecraft:emerald"), StorageItemPolicy.itemIds(goals));
    }

    @Test
    void storingActiveAndCompletedGoalItemsDoesNotChangeCollectedProgress() {
        var active = new ProductTarget("minecraft:carrot", 64, 1);
        active.currentCount = 12;
        active.status = GoalStatus.ACTIVE;
        var completed = new ProductTarget("minecraft:emerald", 32, 2);
        completed.recordCollected(32);

        var selected = StorageItemPolicy.itemIds(List.of(active, completed));

        assertEquals(List.of("minecraft:carrot", "minecraft:emerald"), selected);
        assertEquals(12, active.currentCount);
        assertEquals(32, completed.currentCount);
        assertEquals(GoalStatus.ACTIVE, active.status);
        assertEquals(GoalStatus.COMPLETED, completed.status);
    }

    @Test
    void ignoresNullAndInvalidPersistedGoals() {
        ProductTarget invalid = new ProductTarget();
        invalid.itemId = "minecraft:Bad Item";
        invalid.targetCount = 64;
        invalid.priority = 1;

        assertEquals(List.of("minecraft:bread"),
                StorageItemPolicy.itemIds(Arrays.asList(null, invalid, new ProductTarget("minecraft:bread", 64, 1))));
    }

    @Test
    void fallsBackToEmeraldsWhenAllPersistedGoalsAreInvalid() {
        ProductTarget invalid = new ProductTarget();
        invalid.itemId = "minecraft:Bad Item";
        invalid.targetCount = 64;
        invalid.priority = 1;

        assertEquals(List.of("minecraft:emerald"), StorageItemPolicy.itemIds(List.of(invalid)));
    }
}

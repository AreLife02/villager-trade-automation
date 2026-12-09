package com.example.farmerautomation.goal;

import com.example.farmerautomation.AutomationConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProductTargetSerializationTest {
    private final Gson gson = new GsonBuilder().create();

    private AutomationConfig config() {
        return gson.fromJson("{}", AutomationConfig.class);
    }

    @Test
    void legacyConfigWithoutGoalsLoadsWithAnEmptyGoalList() {
        String legacyJson = """
                {
                  "carrotItemName": "Havuç",
                  "targetCarrotStacks": 12,
                  "professionOrder": ["farmer"]
                }
                """;

        AutomationConfig config = gson.fromJson(legacyJson, AutomationConfig.class);
        config.normalizeProductTargets();

        assertEquals("Havuç", config.carrotItemName);
        assertEquals(12, config.targetCarrotStacks);
        assertNotNull(config.productTargets);
        assertTrue(config.productTargets.isEmpty());
    }

    @Test
    void goalsRoundTripWithProgressPriorityAndVillagerMetadata() {
        AutomationConfig original = config();
        ProductTarget target = new ProductTarget("minecraft:emerald", 128, 1);
        target.recordCollected(32);
        target.matchedProfession = "farmer";
        target.villagerUuid = "villager-uuid";
        target.tradeKey = "carrot-to-emerald";
        original.productTargets = List.of(target);

        AutomationConfig restored = gson.fromJson(gson.toJson(original), AutomationConfig.class);
        restored.normalizeProductTargets();

        assertEquals(1, restored.productTargets.size());
        ProductTarget loaded = restored.productTargets.get(0);
        assertEquals("minecraft:emerald", loaded.itemId);
        assertEquals(128, loaded.targetCount);
        assertEquals(32, loaded.currentCount);
        assertEquals(1, loaded.priority);
        assertEquals(GoalStatus.ACTIVE, loaded.status);
        assertEquals("farmer", loaded.matchedProfession);
        assertEquals("villager-uuid", loaded.villagerUuid);
        assertEquals("carrot-to-emerald", loaded.tradeKey);
    }

    @Test
    void malformedItemIdsAreFilteredFromLoadedGoals() {
        AutomationConfig config = config();
        ProductTarget valid = new ProductTarget("minecraft:bread", 64, 2);
        ProductTarget malformed = new ProductTarget();
        malformed.itemId = "minecraft:Bad Item";
        malformed.targetCount = 64;
        malformed.priority = 1;
        config.productTargets = java.util.Arrays.asList(valid, malformed);

        config.normalizeProductTargets();

        assertEquals(1, config.productTargets.size());
        assertSame(valid, config.productTargets.get(0));
    }

    @Test
    void nullGoalListNormalizesToEmptyList() {
        AutomationConfig config = config();
        config.productTargets = null;

        config.normalizeProductTargets();

        assertNotNull(config.productTargets);
        assertTrue(config.productTargets.isEmpty());
    }

    @Test
    void malformedGoalsAreFilteredWithoutDroppingValidGoals() {
        AutomationConfig config = config();
        ProductTarget valid = new ProductTarget("minecraft:bread", 64, 2);
        ProductTarget malformed = new ProductTarget();
        malformed.itemId = "minecraft:emerald";
        malformed.targetCount = -1;
        malformed.priority = 1;
        config.productTargets = java.util.Arrays.asList(valid, null, malformed);

        config.normalizeProductTargets();

        assertEquals(1, config.productTargets.size());
        assertSame(valid, config.productTargets.get(0));
    }
}

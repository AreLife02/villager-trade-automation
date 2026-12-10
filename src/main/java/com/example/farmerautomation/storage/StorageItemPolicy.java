package com.example.farmerautomation.storage;

import com.example.farmerautomation.goal.ProductTarget;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Pure-Java policy for deciding which accumulated product stacks may be routed to storage. */
public final class StorageItemPolicy {
    private static final String LEGACY_ITEM_ID = "minecraft:emerald";

    private StorageItemPolicy() { }

    /** Includes completed goals too, because their collected items may still be in inventory. */
    public static List<String> itemIds(List<ProductTarget> goals) {
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        if (goals != null) {
            for (ProductTarget goal : goals) {
                if (goal != null && goal.isValid()) unique.add(goal.itemId);
            }
        }
        if (unique.isEmpty()) return List.of(LEGACY_ITEM_ID);
        return List.copyOf(new ArrayList<>(unique));
    }
}

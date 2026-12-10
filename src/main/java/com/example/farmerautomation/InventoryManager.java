package com.example.farmerautomation;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class InventoryManager {
    private static final int SLOT_COUNT = 36;

    private InventoryManager() {
    }

    public static int countCarrots(Minecraft client) {
        return countItem(client, "minecraft:carrot");
    }

    public static int countEmeralds(Minecraft client) {
        return countItem(client, "minecraft:emerald");
    }

    /** Counts one namespaced item ID in the player's main inventory. */
    public static int countItem(Minecraft client, String itemId) {
        if (client == null || client.player == null) return -1;
        if (itemId == null || itemId.isBlank()) return 0;
        int count = 0;
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (!stack.isEmpty() && itemId.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Counts the union of the requested item IDs without double-counting stacks. */
    public static int countItems(Minecraft client, List<String> itemIds) {
        if (client == null || client.player == null) return -1;
        if (itemIds == null || itemIds.isEmpty()) return 0;
        int count = 0;
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (!stack.isEmpty() && itemIds.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    public static int remainingCarrotCapacity(Minecraft client) {
        if (client == null || client.player == null) return -1;
        ItemStack carrot = new ItemStack(Items.CARROT);
        int capacity = 0;
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                capacity += carrot.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(stack, carrot)) {
                capacity += Math.max(0, stack.getMaxStackSize() - stack.getCount());
            }
        }
        return capacity;
    }
}

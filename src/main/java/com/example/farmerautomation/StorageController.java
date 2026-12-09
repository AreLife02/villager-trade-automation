package com.example.farmerautomation;

import com.example.farmerautomation.storage.StorageItemPolicy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Moves configured product-goal stacks into explicitly selected nearby storage blocks. */
public final class StorageController {
    public enum Result { RUNNING, DONE, FAILED }
    private enum Step { IDLE, OPEN, WAIT_SCREEN, TRANSFER, WAIT_TRANSFER, CLOSE, DONE, FAILED }

    private final List<BlockPos> targets = new ArrayList<>();
    private List<String> itemIds = List.of();
    private Step step = Step.IDLE;
    private int targetIndex;
    private int itemIndex;
    private int ticks;
    private int itemsBefore;
    private String currentItemId;
    private String error;

    public void reset() {
        targets.clear();
        itemIds = List.of();
        step = Step.IDLE;
        targetIndex = 0;
        itemIndex = 0;
        ticks = 0;
        itemsBefore = 0;
        currentItemId = null;
        error = null;
    }

    public String getError() { return error; }

    public Result tick(Minecraft client) {
        AutomationConfig config = AutomationConfig.get();
        if (!config.storageEnabled) return Result.DONE;
        if (client == null || client.player == null || client.level == null || client.gameMode == null) {
            return fail("Depolama için oyuncu/dünya hazır değil.");
        }

        if (step == Step.IDLE) {
            itemIds = StorageItemPolicy.itemIds(config.productTargets);
            itemIndex = 0;
            targetIndex = 0;
            if (!selectNextItem(client)) {
                step = Step.DONE;
                return Result.DONE;
            }
            if (config.selectedStorageTypes == null || config.selectedStorageTypes.isEmpty()) {
                info(client, "Depolama türü seçilmedi; ürünler envanterde bırakıldı.");
                step = Step.DONE;
                return Result.DONE;
            }
            scanTargets(client, config);
            if (targets.isEmpty()) {
                info(client, "Yakında seçili depolama bulunamadı; ürünler envanterde bırakıldı.");
                step = Step.DONE;
                return Result.DONE;
            }
            step = Step.OPEN;
            info(client, targets.size() + " uygun depolama bulundu; " + itemIds.size() + " ürün türü kontrol edilecek.");
        }

        switch (step) {
            case OPEN -> {
                if (currentItemId == null || InventoryManager.countItem(client, currentItemId) <= 0) {
                    advanceItemOrFinish(client);
                    return step == Step.DONE ? Result.DONE : Result.RUNNING;
                }
                if (targetIndex >= targets.size()) {
                    info(client, currentItemId + " için boş depolama alanı bulunamadı; kalan ürün envanterde bırakıldı.");
                    advanceItemOrFinish(client);
                    return step == Step.DONE ? Result.DONE : Result.RUNNING;
                }
                BlockPos pos = targets.get(targetIndex);
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
                client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
                ticks = 0;
                step = Step.WAIT_SCREEN;
            }
            case WAIT_SCREEN -> {
                if (client.screen instanceof AbstractContainerScreen<?> screen
                        && screen.getMenu().slots.size() > 36) {
                    ticks = 0;
                    step = Step.TRANSFER;
                    info(client, "Depolama açıldı: " + targets.get(targetIndex).toShortString());
                } else if (++ticks > 20) {
                    nextStorageTargetOrItem(client);
                }
            }
            case TRANSFER -> {
                if (!(client.screen instanceof AbstractContainerScreen<?> screen)) {
                    return fail("Depolama ekranı aktarım sırasında kapandı. Kalan ürünler envanterde bırakıldı.");
                }
                int itemCount = InventoryManager.countItem(client, currentItemId);
                if (itemCount <= 0) {
                    advanceItemOrFinish(client);
                    return step == Step.DONE ? Result.DONE : Result.RUNNING;
                }

                AbstractContainerMenu menu = screen.getMenu();
                int firstPlayerSlot = Math.max(0, menu.slots.size() - 36);
                int itemSlot = -1;
                for (int i = firstPlayerSlot; i < menu.slots.size(); i++) {
                    var stack = menu.getSlot(i).getItem();
                    if (!stack.isEmpty()
                            && currentItemId.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
                        itemSlot = i;
                        break;
                    }
                }
                if (itemSlot < 0) {
                    nextStorageTargetOrItem(client);
                    return step == Step.DONE ? Result.DONE : Result.RUNNING;
                }

                itemsBefore = itemCount;
                client.gameMode.handleInventoryMouseClick(menu.containerId, itemSlot, 0,
                        ClickType.QUICK_MOVE, client.player);
                ticks = 0;
                step = Step.WAIT_TRANSFER;
            }
            case WAIT_TRANSFER -> {
                int remaining = InventoryManager.countItem(client, currentItemId);
                if (remaining < itemsBefore) {
                    step = Step.TRANSFER;
                } else if (++ticks > 10) {
                    nextStorageTargetOrItem(client);
                }
            }
            case DONE -> { return Result.DONE; }
            case FAILED -> { return Result.FAILED; }
            case IDLE -> { }
            case CLOSE -> {
                if (client.screen instanceof AbstractContainerScreen<?>) client.player.closeContainer();
                step = Step.OPEN;
            }
        }
        return step == Step.DONE ? Result.DONE : step == Step.FAILED ? Result.FAILED : Result.RUNNING;
    }

    private boolean selectNextItem(Minecraft client) {
        while (itemIndex < itemIds.size()) {
            String candidate = itemIds.get(itemIndex);
            if (InventoryManager.countItem(client, candidate) > 0) {
                currentItemId = candidate;
                return true;
            }
            itemIndex++;
        }
        currentItemId = null;
        return false;
    }

    private void nextStorageTargetOrItem(Minecraft client) {
        if (client.screen instanceof AbstractContainerScreen<?>) client.player.closeContainer();
        targetIndex++;
        if (targetIndex >= targets.size()) advanceItemOrFinish(client);
        else step = Step.OPEN;
    }

    private void advanceItemOrFinish(Minecraft client) {
        if (client.screen instanceof AbstractContainerScreen<?>) client.player.closeContainer();
        itemIndex++;
        targetIndex = 0;
        if (selectNextItem(client)) {
            step = Step.OPEN;
            return;
        }
        step = Step.DONE;
        info(client, "Depolama turu tamamlandı. Aktarılamayan ürünler envanterde bırakıldı.");
    }

    private void scanTargets(Minecraft client, AutomationConfig config) {
        targets.clear();
        BlockPos origin = client.player.blockPosition();
        int radius = Math.max(1, Math.min(32, config.storageSearchRadius));
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z > radius * radius) continue;
                    BlockPos pos = origin.offset(x, y, z);
                    if (!client.level.hasChunkAt(pos)) continue;
                    if (isSelected(client.level.getBlockState(pos), config)) targets.add(pos);
                }
            }
        }
        targets.sort(Comparator.comparingDouble(pos -> pos.distSqr(origin)));
    }

    private boolean isSelected(net.minecraft.world.level.block.state.BlockState state, AutomationConfig c) {
        if (c.isStorageTypeSelected("chest") && state.is(Blocks.CHEST)) return true;
        if (c.isStorageTypeSelected("trapped_chest") && state.is(Blocks.TRAPPED_CHEST)) return true;
        if (c.isStorageTypeSelected("barrel") && state.is(Blocks.BARREL)) return true;
        if (c.isStorageTypeSelected("ender_chest") && state.is(Blocks.ENDER_CHEST)) return true;
        if (c.isStorageTypeSelected("shulker_box") && state.is(Blocks.SHULKER_BOX)) return true;
        return (c.isStorageTypeSelected("white_shulker_box") && state.is(Blocks.WHITE_SHULKER_BOX))
                || (c.isStorageTypeSelected("orange_shulker_box") && state.is(Blocks.ORANGE_SHULKER_BOX))
                || (c.isStorageTypeSelected("magenta_shulker_box") && state.is(Blocks.MAGENTA_SHULKER_BOX))
                || (c.isStorageTypeSelected("light_blue_shulker_box") && state.is(Blocks.LIGHT_BLUE_SHULKER_BOX))
                || (c.isStorageTypeSelected("yellow_shulker_box") && state.is(Blocks.YELLOW_SHULKER_BOX))
                || (c.isStorageTypeSelected("lime_shulker_box") && state.is(Blocks.LIME_SHULKER_BOX))
                || (c.isStorageTypeSelected("pink_shulker_box") && state.is(Blocks.PINK_SHULKER_BOX))
                || (c.isStorageTypeSelected("gray_shulker_box") && state.is(Blocks.GRAY_SHULKER_BOX))
                || (c.isStorageTypeSelected("light_gray_shulker_box") && state.is(Blocks.LIGHT_GRAY_SHULKER_BOX))
                || (c.isStorageTypeSelected("cyan_shulker_box") && state.is(Blocks.CYAN_SHULKER_BOX))
                || (c.isStorageTypeSelected("purple_shulker_box") && state.is(Blocks.PURPLE_SHULKER_BOX))
                || (c.isStorageTypeSelected("blue_shulker_box") && state.is(Blocks.BLUE_SHULKER_BOX))
                || (c.isStorageTypeSelected("brown_shulker_box") && state.is(Blocks.BROWN_SHULKER_BOX))
                || (c.isStorageTypeSelected("green_shulker_box") && state.is(Blocks.GREEN_SHULKER_BOX))
                || (c.isStorageTypeSelected("red_shulker_box") && state.is(Blocks.RED_SHULKER_BOX))
                || (c.isStorageTypeSelected("black_shulker_box") && state.is(Blocks.BLACK_SHULKER_BOX));
    }

    private Result fail(String message) {
        error = message;
        step = Step.FAILED;
        return Result.FAILED;
    }

    private static void info(Minecraft client, String message) {
        ErrorHandler.info(message);
        if (message.startsWith("Depolama turu tamamlandı.") && client.player != null) {
            client.player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("§6[Depolama]§r " + message), false);
        }
    }
}

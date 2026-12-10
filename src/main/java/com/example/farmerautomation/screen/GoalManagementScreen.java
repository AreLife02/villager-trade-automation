package com.example.farmerautomation.screen;

import com.example.farmerautomation.AutomationConfig;
import com.example.farmerautomation.AutomationManager;
import com.example.farmerautomation.goal.GoalEditPolicy;
import com.example.farmerautomation.goal.GoalStatus;
import com.example.farmerautomation.goal.ProductTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class GoalManagementScreen extends Screen {
    private static final int PAGE_SIZE = 5;

    private final Screen parent;
    private EditBox itemIdField;
    private EditBox targetCountField;
    private EditBox priorityField;
    private int selectedIndex = -1;
    private int page;
    private String errorMessage;
    private static final String EDIT_LOCK_MESSAGE = "Otomasyon aktif veya duraklatılmışken hedefler kilitli. Önce DURDUR.";

    public GoalManagementScreen(Screen parent) {
        super(Component.translatable("screen.farmerautomation.goals.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        AutomationConfig.get().normalizeProductTargets();

        int center = width / 2;
        int formLeft = center - 165;
        boolean editable = canEditGoals();
        if (!editable) errorMessage = EDIT_LOCK_MESSAGE;

        itemIdField = new EditBox(font, formLeft, 43, 150, 20, Component.literal("Ürün kimliği"));
        itemIdField.setMaxLength(128);
        itemIdField.setHint(Component.literal("minecraft:emerald"));
        itemIdField.active = editable;

        targetCountField = new EditBox(font, formLeft + 155, 43, 50, 20, Component.literal("Miktar"));
        targetCountField.setMaxLength(10);
        targetCountField.setValue("64");
        targetCountField.setHint(Component.literal("64"));
        targetCountField.active = editable;

        priorityField = new EditBox(font, formLeft + 210, 43, 50, 20, Component.literal("Öncelik"));
        priorityField.setMaxLength(5);
        priorityField.setValue("1");
        priorityField.setHint(Component.literal("1"));
        priorityField.active = editable;

        rebuildGoalWidgets();
    }

    private void rebuildGoalWidgets() {
        clearWidgets();

        int center = width / 2;
        int formLeft = center - 165;
        boolean editable = canEditGoals();
        itemIdField.active = editable;
        targetCountField.active = editable;
        priorityField.active = editable;
        if (editable && EDIT_LOCK_MESSAGE.equals(errorMessage)) errorMessage = null;
        else if (!editable) errorMessage = EDIT_LOCK_MESSAGE;
        addRenderableWidget(itemIdField);
        addRenderableWidget(targetCountField);
        addRenderableWidget(priorityField);

        Button saveButton = Button.builder(Component.translatable(selectedIndex >= 0 ? "screen.farmerautomation.goals.save" : "screen.farmerautomation.goals.add"),
                button -> saveGoal()).bounds(formLeft + 265, 43, 65, 20).build();
        saveButton.active = canEditGoals();
        addRenderableWidget(saveButton);

        List<ProductTarget> goals = AutomationConfig.get().productTargets;
        int start = page * PAGE_SIZE;
        int rowY = 80;
        for (int index = start; index < Math.min(goals.size(), start + PAGE_SIZE); index++) {
            ProductTarget goal = goals.get(index);
            int row = index - start;
            int y = rowY + row * 23;
            int goalIndex = index;
            String prefix = goalIndex == selectedIndex ? "▶ " : "";
            String label = prefix + truncate(goal.itemId, 18) + "  "
                    + goal.currentCount + "/" + goal.targetCount
                    + "  P" + goal.priority + "  " + statusLabel(goal.status);

            addRenderableWidget(Button.builder(Component.literal(label), button -> selectGoal(goalIndex))
                    .bounds(center - 156, y, 222, 20).build());
            Button upButton = Button.builder(Component.literal("↑"), button -> moveGoal(goalIndex, -1))
                    .bounds(center + 70, y, 22, 20).build();
            Button downButton = Button.builder(Component.literal("↓"), button -> moveGoal(goalIndex, 1))
                    .bounds(center + 94, y, 22, 20).build();
            Button removeButton = Button.builder(Component.literal("Sil"), button -> removeGoal(goalIndex))
                    .bounds(center + 118, y, 38, 20).build();
            boolean editable = canEditGoals();
            upButton.active = editable;
            downButton.active = editable;
            removeButton.active = editable;
            addRenderableWidget(upButton);
            addRenderableWidget(downButton);
            addRenderableWidget(removeButton);
        }

        int pages = Math.max(1, (goals.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        addRenderableWidget(Button.builder(Component.literal("◀"), button -> {
            page = Math.max(0, page - 1);
            rebuildGoalWidgets();
        }).bounds(center - 110, height - 29, 35, 20).build());
        addRenderableWidget(Button.builder(Component.literal("▶"), button -> {
            page = Math.min(pages - 1, page + 1);
            rebuildGoalWidgets();
        }).bounds(center - 70, height - 29, 35, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.farmerautomation.back"),
                button -> Minecraft.getInstance().setScreen(parent))
                .bounds(center + 10, height - 29, 90, 20).build());
    }

    private void saveGoal() {
        if (rejectEditWhenLocked()) return;
        AutomationConfig config = AutomationConfig.get();
        try {
            String itemId = itemIdField.getValue().trim().toLowerCase(Locale.ROOT);
            int targetCount = Integer.parseInt(targetCountField.getValue().trim());
            int priority = Integer.parseInt(priorityField.getValue().trim());
            ProductTarget edited = new ProductTarget(itemId, targetCount, priority);

            if (selectedIndex >= 0 && selectedIndex < config.productTargets.size()) {
                ProductTarget existing = config.productTargets.get(selectedIndex);
                boolean itemChanged = !existing.itemId.equals(edited.itemId);
                existing.itemId = edited.itemId;
                existing.targetCount = edited.targetCount;
                existing.priority = edited.priority;
                if (itemChanged) existing.currentCount = 0;

                if (existing.isComplete()) {
                    existing.status = GoalStatus.COMPLETED;
                    existing.waitingReason = null;
                } else if (itemChanged || existing.status == GoalStatus.COMPLETED
                        || existing.status == GoalStatus.WAITING) {
                    existing.status = GoalStatus.PENDING;
                    existing.waitingReason = null;
                }
            } else {
                config.productTargets.add(edited);
                selectedIndex = -1;
                page = Math.max(0, (config.productTargets.size() - 1) / PAGE_SIZE);
            }

            config.save();
            errorMessage = null;
            page = selectedIndex < 0 ? page
                    : Math.min(selectedIndex / PAGE_SIZE, Math.max(0, (config.productTargets.size() - 1) / PAGE_SIZE));
            loadSelectedGoal();
        } catch (NumberFormatException exception) {
            errorMessage = "Miktar ve öncelik pozitif tam sayı olmalı.";
        } catch (IllegalArgumentException exception) {
            errorMessage = exception.getMessage();
        }
        rebuildGoalWidgets();
    }

    private void selectGoal(int index) {
        selectedIndex = index;
        errorMessage = null;
        loadSelectedGoal();
        rebuildGoalWidgets();
    }

    private void loadSelectedGoal() {
        List<ProductTarget> goals = AutomationConfig.get().productTargets;
        if (selectedIndex < 0 || selectedIndex >= goals.size()) {
            selectedIndex = -1;
            itemIdField.setValue("");
            targetCountField.setValue("64");
            priorityField.setValue("1");
            return;
        }
        ProductTarget goal = goals.get(selectedIndex);
        itemIdField.setValue(goal.itemId);
        targetCountField.setValue(String.valueOf(goal.targetCount));
        priorityField.setValue(String.valueOf(goal.priority));
    }

    private void removeGoal(int index) {
        if (rejectEditWhenLocked()) return;
        AutomationConfig config = AutomationConfig.get();
        if (index < 0 || index >= config.productTargets.size()) return;
        config.productTargets.remove(index);
        if (selectedIndex == index) selectedIndex = -1;
        else if (selectedIndex > index) selectedIndex--;
        page = Math.min(page, Math.max(0, (config.productTargets.size() - 1) / PAGE_SIZE));
        config.save();
        loadSelectedGoal();
        rebuildGoalWidgets();
    }

    private void moveGoal(int index, int direction) {
        if (rejectEditWhenLocked()) return;
        AutomationConfig config = AutomationConfig.get();
        int target = index + direction;
        if (index < 0 || index >= config.productTargets.size()
                || target < 0 || target >= config.productTargets.size()) return;

        ProductTarget first = config.productTargets.get(index);
        ProductTarget second = config.productTargets.get(target);
        int priority = first.priority;
        first.priority = second.priority;
        second.priority = priority;
        Collections.swap(config.productTargets, index, target);

        if (selectedIndex == index) selectedIndex = target;
        else if (selectedIndex == target) selectedIndex = index;
        config.save();
        loadSelectedGoal();
        page = target / PAGE_SIZE;
        rebuildGoalWidgets();
    }

    private static boolean canEditGoals() {
        return GoalEditPolicy.canEditGoals(AutomationManager.INSTANCE.getState());
    }

    private boolean rejectEditWhenLocked() {
        if (canEditGoals()) return false;
        errorMessage = EDIT_LOCK_MESSAGE;
        rebuildGoalWidgets();
        return true;
    }

    private static String statusLabel(GoalStatus status) {
        if (status == null) return "Bekliyor";
        return switch (status) {
            case PENDING -> "Sırada";
            case ACTIVE -> "Aktif";
            case WAITING -> "Beklemede";
            case COMPLETED -> "Tamamlandı";
        };
    }

    private static String truncate(String value, int length) {
        if (value == null) return "-";
        return value.length() <= length ? value : value.substring(0, length - 1) + "…";
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        List<ProductTarget> goals = AutomationConfig.get().productTargets;
        graphics.drawCenteredString(font, title, center, 10, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.literal("Ürün kimliği • hedef miktarı • öncelik"), center, 26, 0xBBBBBB);
        graphics.drawString(font, "Hedefler: " + goals.size(), center - 156, 68, 0xFFB9C4D0, false);

        if (goals.isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("Henüz hedef yok. İlk hedefini yukarıdan ekle."),
                    center, 115, 0xFFB9C4D0);
        }
        if (errorMessage != null) {
            graphics.drawCenteredString(font, Component.literal(errorMessage), center, height - 43, 0xFFFF7777);
        } else if (selectedIndex >= 0) {
            ProductTarget selected = goals.get(selectedIndex);
            graphics.drawCenteredString(font, Component.literal(
                    "İlerleme: " + selected.progressPercent() + "%  •  Kalan: " + selected.remainingCount()),
                    center, height - 43, 0xFFB9C4D0);
        }

        int pages = Math.max(1, (goals.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        graphics.drawCenteredString(font, Component.literal("Sayfa " + (page + 1) + " / " + pages),
                center, height - 8, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

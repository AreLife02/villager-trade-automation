package com.example.farmerautomation.goal;

/** Serializable, Minecraft-independent progress record for one desired item. */
public final class ProductTarget {
    private static final String ITEM_ID_PATTERN = "[a-z0-9_.-]+:[a-z0-9/._-]+";

    private static boolean isValidItemId(String itemId) {
        return itemId != null && itemId.equals(itemId.trim()) && itemId.matches(ITEM_ID_PATTERN);
    }

    public String itemId;
    public int targetCount;
    public int currentCount;
    /** Lower numbers have higher priority. */
    public int priority;
    public GoalStatus status = GoalStatus.PENDING;
    public String waitingReason;
    public String matchedProfession;
    public String villagerUuid;
    public String tradeKey;

    /** Required by Gson when loading existing config files. */
    public ProductTarget() { }

    public ProductTarget(String itemId, int targetCount, int priority) {
        if (!isValidItemId(itemId == null ? null : itemId.trim())) {
            throw new IllegalArgumentException("itemId must be a valid namespaced Minecraft item id");
        }
        if (targetCount <= 0) {
            throw new IllegalArgumentException("targetCount must be greater than zero");
        }
        if (priority <= 0) {
            throw new IllegalArgumentException("priority must be greater than zero");
        }
        this.itemId = itemId.trim();
        this.targetCount = targetCount;
        this.priority = priority;
    }

    public int remainingCount() {
        if (targetCount <= 0) return 0;
        return Math.max(0, targetCount - Math.max(0, currentCount));
    }

    public int progressPercent() {
        if (targetCount <= 0 || currentCount <= 0) return 0;
        return (int) Math.min(100L, ((long) currentCount * 100L) / targetCount);
    }

    public boolean isComplete() {
        return targetCount > 0 && currentCount >= targetCount;
    }

    /** Record only output already confirmed by the merchant inventory-delta check. */
    public void recordCollected(int amount) {
        if (amount <= 0 || targetCount <= 0 || isComplete()) return;
        long updated = (long) Math.max(0, currentCount) + amount;
        currentCount = (int) Math.min((long) targetCount, updated);
        if (isComplete()) {
            status = GoalStatus.COMPLETED;
            waitingReason = null;
        } else if (status == null || status == GoalStatus.PENDING || status == GoalStatus.WAITING) {
            status = GoalStatus.ACTIVE;
            waitingReason = null;
        }
    }

    public void markWaiting(String reason) {
        if (isComplete()) {
            status = GoalStatus.COMPLETED;
            waitingReason = null;
            return;
        }
        status = GoalStatus.WAITING;
        waitingReason = reason == null || reason.isBlank()
                ? "Geçici olarak beklemede"
                : reason.trim();
    }

    public void resume() {
        if (status == GoalStatus.WAITING) {
            status = GoalStatus.PENDING;
            waitingReason = null;
        }
    }

    /** Validate values after deserialization, which bypasses the public constructor. */
    public boolean isValid() {
        return isValidItemId(itemId)
                && targetCount > 0
                && currentCount >= 0
                && priority > 0;
    }

    /** Repair only derived lifecycle state; never silently repair invalid user data. */
    public void normalizeStatus() {
        if (!isValid()) return;
        if (isComplete()) {
            status = GoalStatus.COMPLETED;
            waitingReason = null;
        } else if (status == null || status == GoalStatus.COMPLETED) {
            status = GoalStatus.PENDING;
        }
    }
}

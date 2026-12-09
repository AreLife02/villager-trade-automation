# Farmer Goal Engine Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a reusable, priority-driven product-goal engine that the Farmer trade cycle can consume without depending on Minecraft classes.

**Architecture:** Keep goal data and selection in a pure-Java package, then adapt it into the existing config and trade cycle. The existing Fabric client, offer reader, navigation, and storage systems remain the runtime adapters.

**Tech Stack:** Java 21, Minecraft 1.21.11, Fabric Loader/API, Gson, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-10-village-trade-design.md`

## Implementation status — 2026-12-10

- Tasks 1–5 are implemented on `village-trade/farmer-goal-engine`.
- Latest verified code commit: `2a7e1973e25dc7b98b61c98140757c1e389a0732`.
- GitHub Actions: `gradle clean build --no-daemon` succeeded; JUnit test task and Fabric JAR build passed.
- Waiting goals retry every 200 client ticks; live Minecraft/server validation is still pending.

## Global Constraints

- Minecraft 1.21.11, Fabric Loader/API, Java 21.
- First end-to-end profession: Farmer; keep the trade model extensible to all 13 professions.
- Use only server-provided merchant offers and normal Minecraft interactions.
- Progress is confirmed cumulative output, not current inventory.
- A waiting goal never blocks another eligible goal.
- Do not alter `main`, merge, force-push, or delete existing branches.
- No live-game success claims without live-game evidence.

## Review Focus

- Null, blank, malformed, or unknown item IDs in saved goals must not crash config loading or trade selection.
- Equal-priority goals must retain deterministic insertion order across save/load.
- A goal whose remaining amount is smaller than one offer's output must not be knowingly overshot if another valid offer exists.
- If all unfinished goals are waiting, automation must remain waiting and must not report completion.
- A trade that fails to change inventory must not increase goal progress or be counted as completed.

---

### Task 1: Pure-Java product goal model and planner

**Files:**
- Create: `src/main/java/com/example/farmerautomation/goal/GoalStatus.java`
- Create: `src/main/java/com/example/farmerautomation/goal/ProductTarget.java`
- Create: `src/main/java/com/example/farmerautomation/goal/GoalPlanner.java`
- Test: `src/test/java/com/example/farmerautomation/goal/GoalPlannerTest.java`

**Interfaces:**
- `ProductTarget(String itemId, int targetCount, int priority)`; public no-arg constructor for Gson.
- `ProductTarget.remainingCount(): int`, `progressPercent(): int`, `recordCollected(int amount): void`, `markWaiting(String reason): void`, `resume(): void`, `isComplete(): boolean`.
- `GoalPlanner.selectNext(List<ProductTarget>): Selection`; selection state is READY, ALL_COMPLETE, ALL_WAITING, or NO_GOALS.
- Numeric priority 1 is highest; ties preserve list order. Invalid goals are ignored by planner and rejected by constructor.

- [x] **Step 1: Write tests first** for priority ordering, stable ties, completed goal skipping, waiting goal skipping, all-waiting outcome, all-complete outcome, empty/null input, progress percentage, non-positive collection, and cumulative progress.
- [x] **Step 2: Run RED** with `gradle test --no-daemon`; expected compilation failure because goal types do not exist.
- [x] **Step 3: Implement the three pure-Java goal classes** with validation and deterministic selection.
- [x] **Step 4: Run GREEN** with `gradle test --no-daemon`; expected all goal tests and existing TradeSelector tests pass.
- [x] **Step 5: Commit** as `feat: add priority-based product goal engine` (implemented across isolated commits).

### Task 2: Backward-compatible goal persistence

**Files:**
- Modify: `src/main/java/com/example/farmerautomation/AutomationConfig.java`
- Create: `src/test/java/com/example/farmerautomation/goal/ProductTargetSerializationTest.java`

**Interfaces:**
- Add `List<ProductTarget> productTargets` with an empty-list default.
- Normalize null lists and invalid entries without overwriting a malformed source config.
- Preserve old configs that have no `productTargets` field.

- [x] Write serialization tests for old config shape, new goal round-trip, null list, and malformed goal.
- [x] Run the tests and observe expected failure before implementation.
- [x] Add the field and safe normalization.
- [x] Run the complete suite and verify round-trip behavior.
- [x] Commit as `feat: persist product goals in config` (implemented across isolated commits).

### Task 3: Goal-aware trade choice and confirmed progress

**Files:**
- Modify: `src/main/java/com/example/farmerautomation/trade/TradeSelector.java`
- Modify: `src/main/java/com/example/farmerautomation/CycleController.java`
- Create: `src/test/java/com/example/farmerautomation/trade/GoalTradeSelectorTest.java`

**Interfaces:**
- Add a goal-aware selector that accepts a desired output item ID and remaining count.
- Match only real `OfferInfo` outputs, active profession rules, stock, and available input counts.
- Reject offers whose output count exceeds the remaining target when an alternative exists.
- Increment target progress only after `expectedDelta()` is confirmed by inventory snapshots.

- [x] Write tests for matching output, wrong output, out-of-stock, missing inputs, and overshoot avoidance.
- [x] Run RED before implementation.
- [x] Implement goal-aware selection and integrate one selected goal at a time into the Farmer cycle.
- [x] Add/verify inventory-delta confirmation before progress accounting.
- [x] Run the full unit suite and CI build.
- [x] Commit as `feat: drive farmer trades from product goals` (implemented across isolated commits).

### Task 4: Waiting, retry, pause, and completion states

**Files:**
- Modify: `src/main/java/com/example/farmerautomation/AutomationState.java`
- Modify: `src/main/java/com/example/farmerautomation/AutomationManager.java`
- Modify: `src/main/java/com/example/farmerautomation/CycleController.java`
- Test: `src/test/java/com/example/farmerautomation/goal/GoalPlannerTest.java`

- [x] Add deterministic state transitions for READY, ALL_WAITING, and ALL_COMPLETE.
- [x] Ensure waiting goals are retried after a bounded delay (200 client ticks).
- [x] Ensure all goals complete stops automation automatically.
- [x] Ensure manual pause/stop does not mark goals complete.
- [x] Run the full suite and commit as `feat: handle blocked and completed goals safely` (implemented across isolated commits).

### Task 5: Player-facing goal controls

**Files:**
- Modify: `src/main/java/com/example/farmerautomation/screen/AutomationScreen.java`
- Create: `src/main/java/com/example/farmerautomation/screen/GoalManagementScreen.java`
- Modify: `src/main/resources/assets/farmerautomation/lang/tr_tr.json`
- Modify: `src/main/resources/assets/farmerautomation/lang/en_us.json`

- [x] Add a goal list with item, target, collected, priority, progress, and status.
- [x] Add create/edit/remove/reorder controls with validation and saved config.
- [x] Keep Simple and Advanced modes as a later UI enhancement; do not expose unfinished controls.
- [x] Run the full suite and build; commit as `feat: add in-game product goal management` (implemented across isolated commits).

## Verification

- CI command: `gradle clean build --no-daemon` (includes JUnit tests and Fabric compilation).
- Report unit tests, build, and live Minecraft tests separately.
- Live-game tests remain blocked until a real 1.21.11 client/server session is exercised.

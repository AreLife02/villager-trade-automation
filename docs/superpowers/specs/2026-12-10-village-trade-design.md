# Village Trade — Technical Design

Date: 2026-12-10
Status: Active implementation design
Base: `feature/farmer-carrot-focused` (commit `8298dcf8e6b860cae5e7dda02228b02478324302`)
Target branch: `village-trade/farmer-goal-engine`

## Intent

Turn the existing Fabric client mod into a goal-driven villager trading assistant. The first deliverable is a reusable product-goal engine that can drive Farmer Automation now and other villager professions later. The player defines desired item totals and priorities; the mod selects only real offers exposed by the server, verifies inventory deltas, and stops when goals are complete or safely waiting.

## Goals

- Keep Minecraft 1.21.11, Fabric Loader/API, Java 21, and the existing client-only mod architecture.
- Preserve existing navigation, offer-reading, trade-selection, storage, and UI work where it is sound.
- Make product goals first-class data: item ID, target amount, collected amount, priority, status, wait reason, and last matched profession/villager/trade.
- Select the lowest numeric priority first; preserve insertion order for equal priorities.
- Skip temporarily blocked goals without preventing other eligible goals from running.
- Never claim a trade succeeded until the expected inventory delta is observed.
- Avoid trades that would knowingly exceed a goal when another suitable offer is available.
- Keep all server interactions within normal client/server-authorized Minecraft mechanics.

## Non-goals for this milestone

- No all-profession completion claim; Farmer is the first end-to-end integration.
- No multi-village orchestration in the first milestone.
- No server-side plugin, anti-cheat bypass, packet spoofing, or server validation bypass.
- No assumptions that a server has a `/shop` command; optional refill providers must be explicit and separately configured.
- No changes to the repository default branch or merging into `main` as part of this milestone.

## Current repository findings

- The default branch is a small baseline because a previous 60-commit diagnostics branch was reverted.
- An open draft PR (#1) contains an earlier diagnostics/navigation iteration and is not merged.
- `feature/farmer-carrot-focused` is the most complete available starting point: it contains the cycle controller, local navigation, villager scanner, storage controller, trade-domain types, and TradeSelector unit tests.
- The feature branch has a successful GitHub Actions build (run #149); this proves the CI build for that commit, not live Minecraft behavior.
- `TradeProfession` already enumerates all 13 supported professions, while `AutomationConfig.professionOrder` defaults to Farmer. Keep that extensibility, but gate the first end-to-end behavior to Farmer until its acceptance tests pass.
- Existing `CycleController` is large and mixes goal selection, refill, navigation, trade interaction, and storage. New goal logic should remain pure Java where possible and be integrated incrementally.

## Architecture decisions

1. **Incremental evolution, not rewrite.** Reuse the working feature branch's tested trade-domain abstractions and isolate new goal logic in a small pure-Java package.
2. **Goal domain.** Add `ProductTarget`, `GoalStatus`, and `GoalPlanner`. The planner must not depend on Minecraft classes so it can be exhaustively unit-tested.
3. **Trade integration.** Goal selection chooses the desired output item. Trade selection must then match actual server-provided `MerchantOffer` inputs/output, profession, stock, required inventory, and remaining target amount. A configured trade rule remains an allowed strategy/preference, not a substitute for the server's real offer.
4. **Progress accounting.** Progress is cumulative confirmed output, not a snapshot of current inventory: items may be moved to storage or consumed as inputs. Update progress only after the trade's expected inventory delta is confirmed.
5. **Blocked goals.** Store a concise reason and retry after a bounded delay or a relevant state change. A waiting goal must not block other ready goals. If every unfinished goal is waiting, enter a visible waiting state rather than reporting completion.
6. **Persistence.** Extend the existing Gson config with backward-compatible defaults and safe validation. Preserve unknown/older config values where possible; do not silently replace a malformed file.
7. **Safety boundary.** Do not send trade-selection packets or interact with a villager unless the matching merchant screen and current offer are verified. Close/abort safely on disconnect, menu mismatch, timeout, or entity invalidation.

## Alternatives considered

- **Rewrite the existing controller:** rejected because it would discard useful navigation/trade/storage work and increase regression risk.
- **Keep extending the monolithic cycle controller:** rejected because target logic would remain difficult to test and reuse across professions.
- **Incremental goal domain + adapters around existing trade engine:** selected because it preserves working behavior, makes priority/progress logic independently testable, and provides a path to additional professions.

## Acceptance gates

- Unit tests cover priority ordering, stable ties, completed/waiting goals, invalid goals, progress bounds, and no-goal/all-complete/all-waiting outcomes.
- Config migration tests prove old JSON without goal fields still loads with safe defaults.
- Trade integration tests prove only real matching offers are selected and the target is not knowingly overshot.
- CI build and full unit suite pass on the working branch.
- Live Minecraft 1.21.11 client/server testing confirms villager detection, merchant screen opening, one trade, inventory delta verification, storage transfer, pause/resume, and disconnect recovery. CI is not a substitute for these tests.

## Explicit project constraints

- Keep `main` unchanged until a reviewed, tested pull request is intentionally merged.
- Preserve existing branches and the open draft PR; do not force-push or delete them.
- No release or installer is produced until live-game acceptance gates pass.

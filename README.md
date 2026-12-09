# Village Trade

A client-side Fabric mod for Minecraft 1.21.11 (Java 21).

Village Trade is a goal-driven villager trading assistant. The first end-to-end profession is Farmer; the shared trade model is designed to expand to all 13 trading villager professions.

## Current implementation

- In-game **Hedefler / Goals** screen to create, edit, remove, and reorder product targets.
- Persistent goals with backward-compatible Gson config loading.
- Each goal tracks item ID, target count, confirmed collected count, priority, progress, status, and last matched villager/trade metadata.
- Numeric priority 1 is highest; equal priorities preserve configured order.
- Goal selection uses only real server-provided villager offers, enabled profession rules, available input counts, and offer stock.
- A valid offer that fits the remaining target is preferred over an overshooting offer.
- Progress is recorded only after the merchant inventory delta confirms the expected trade result.
- Waiting goals do not block other eligible goals. If all unfinished goals are waiting, automation enters a visible waiting state and retries after 200 client ticks.
- Existing villager discovery/navigation and storage code remain the runtime adapters.

## Build and test

```bash
gradle clean build --no-daemon
```

The build includes JUnit 5 unit tests and Fabric compilation. A successful CI build does not replace in-game testing on a real Minecraft 1.21.11 client/server. Live multiplayer validation is still pending.

## Controls and safety

- Client-side mod; server-authorized interactions only.
- No anti-cheat bypass or server validation bypass.
- Development stays on `village-trade/farmer-goal-engine`; do not merge into `main` until review and live validation gates are satisfied.

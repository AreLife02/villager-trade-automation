# Village Trade

A client-side Fabric mod for Minecraft 1.21.11 (Java 21).

Village Trade is being developed as a goal-driven villager trading assistant. The first end-to-end milestone is Farmer Automation; the shared trade model is designed to support all 13 trading villager professions later.

## Current development milestone

- Priority-based product goal domain added.
- Goal progress is cumulative confirmed output, not a live inventory count.
- Waiting goals are skipped while other eligible goals continue.
- Numeric priority 1 is highest; equal priorities preserve configured order.
- Existing villager navigation, trade offer reading, and storage code are retained for incremental integration.

## Build and test

```bash
gradle clean build --no-daemon
```

The build includes JUnit 5 unit tests. A successful CI build does not replace in-game testing on a real Minecraft 1.21.11 client/server.

## Controls and safety

- Client-side mod; server-authorized interactions only.
- No anti-cheat bypass or server validation bypass.
- Do not merge development branches into `main` until their review and validation gates are satisfied.

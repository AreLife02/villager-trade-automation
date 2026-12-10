# Village Trade

A client-side Fabric mod for Minecraft 1.21.11 (Java 21).

Village Trade is a goal-driven villager trading assistant. The first end-to-end profession is Farmer; the shared trade model is designed to expand to all 13 trading villager professions.

## Current implementation

- In-game **Hedefler / Goals** screen to create, edit, remove, and reorder product targets.
- Persistent goals with backward-compatible Gson config loading.
- Each goal tracks item ID, target count, confirmed collected count, priority, progress, status, and last matched villager/trade metadata.
- Numeric priority 1 is highest; equal priorities preserve configured order.
- Goal selection uses only real server-provided villager offers, enabled profession rules, available input counts, and offer stock.
- Offers that exceed the remaining target are rejected; the selector never executes an overshooting trade.
- Progress is recorded only after the merchant inventory delta confirms every expected input and output count.
- Shop carrot refill is demand-driven: it starts only after an enabled carrot offer is actually short, and stops after the requested next-trade input is available instead of pre-buying 768 carrots.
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

## Farmer validation status

The draft branch now includes regression coverage for:

- Exact merchant input/output delta verification, including partial, missing, and incorrect output rejection.
- Unrelated inventory changes do not invalidate an otherwise exact trade delta.
- Goal output offers that exceed the remaining target are rejected.
- Storage selection includes valid active and completed goal items without mutating collected progress.
- Shop refill target is calculated from the current carrot count plus the next blocked offer's input requirement.

### Manual Minecraft 1.21.11 test checklist

Automated tests and a successful Fabric build do not prove the live server interaction flow. Before calling Farmer complete, validate in a real client/server:

1. Confirm the configured villager search distance is a true spherical radius; villagers beyond it (including expanded-box corners) are ignored.
2. With no carrot shortage, start automation and confirm it does not open /shop or buy carrots.
3. With a farmer carrot offer short by one input, confirm /shop opens only then and the refill stops after enough carrots are confirmed.
4. Confirm the selected villager is a farmer and the exact configured offer is selected.
5. Confirm a trade consumes the expected inputs and grants the expected output before goal progress changes.
6. Set a remaining goal below an offer's output amount and confirm no trade is executed.
7. Exhaust an offer, then confirm the next eligible farmer/offer is tried without repeating the exhausted offer.
8. Fill inventory near capacity and confirm no result item is discarded; automation stops safely or stores only configured goal items.
9. Enable storage, trigger a transfer, and confirm active/completed goal progress is unchanged after items move to a chest.
10. Restart the client and confirm goal counts/statuses persist.
11. Repeat on the intended multiplayer server only if its rules permit the mod's normal client interactions.

Live Minecraft validation remains pending.

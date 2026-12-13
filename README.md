# Industrial Vacuum

Industrial item collection for Minecraft: directed visibility raycasting, physical suction, duct networks and virtual resource storage.

**Target:** Minecraft 1.21.1 · NeoForge 21.1.268 · Java 21. Initial beta candidate, version 0.1.0.

## Getting started

1. Place a vacuum with its intake facing down.
2. Connect its top to a barn's top through vacuum ducts.
3. Supply Forge Energy to the vacuum from a non-bottom side.
4. Configure the area and performance with an empty-hand right click.
5. Extract items from any non-top side of the barn with compatible item transport. Mekanism logistical transporters can use Pull mode. Insert items through any face; the top is input-only.
6. For native barn-to-barn transfer, connect a duct **below** the source barn to a duct **above** the destination barn (at any height). Keep the floor's vacuum inlet network separate from its bottom outlet when a specific intermediate barn is required.

Mekanism is optional. The mod uses standard NeoForge energy and item capabilities. Install the same build on both the client and the server.

## Equipment

| Tier | Max rays/tick | Max speed (blocks/tick) | Max targets* | Energy buffer (FE) | Barn capacity* |
| --- | ---: | ---: | ---: | ---: | ---: |
| Basic | 48 | 0.75 | 32 | 10,000 | 1,000 |
| Advanced | 96 | 1.00 | 64 | 20,000 | 10,000 |
| Elite | 192 | 1.50 | 128 | 40,000 | 100,000 |
| Ultimate | 384 | 2.00 | 256 | 80,000 | 1,000,000 |

*Default configuration. Actual target limits also depend on ray budget and server configuration. Barns support up to 64 distinct item identities including item components.

Each vacuum has independent speed and ray-budget controls. Higher-tier machines can run lower-tier presets. Each side of the working area is independently adjustable from 0 to 32 blocks (at least one block below). The intake still faces down. Walls and unloaded chunks constrain actual scanning. No forced chunk loading.

The scanner queries the working volume's item entities at most once per tick, and directs real visibility rays at eligible item hitbox centers. The existing ray setting caps new visibility tests per tick. Nearby and larger stacks are preferred; every fourth attempted candidate uses a persistent round-robin cursor. Blocked or unloaded candidates are retried after 10 ticks. Already captured items are still checked against collision geometry every tick and physically pulled to the intake. Ray statistics count executed acquisition traces, not active-target validation traces; the previous blind-ray hit-rate baseline is not directly comparable. Tier limits, saved settings, FE formula and barn behavior are unchanged.

Energy is required for scanning, and charged during active suction. Under the default configuration, active cost is ceil(100 × max(rays/48, speed/0.75)) FE/t. Rates displayed per second are normalized to 20 game ticks. Actual wall-clock rates depend on TPS.

## Barn forwarding

A bottom outlet automatically forwards to the nearest reachable other barn (by duct distance), regardless of Y coordinate. Ducts can turn, rise, descend or branch. The native graph is directed from each barn's bottom outlet to a receiver's top inlet. Self-destinations are excluded. Before forwarding, the shared per-world routing cache checks the entire downstream chain, including empty barns. Cycles and chains feeding a cycle are blocked, as are chains whose safety cannot be established within the 256-node uncached verification budget. The graph is refreshed on topology changes and every 40 ticks; each transfer also validates the cached physical path. No chunks are force-loaded. Use one intended receiver per outlet network; a full receiver pauses forwarding rather than choosing an alternative. Keep each floor's vacuum inlet separate from its bottom outlet if a specific intermediate barn is required. Sneak-right click a barn with an empty hand to see its outlet destination or the blocking reason. External pipe networks are not included in the native cycle check.

Each source barn forwards up to `barnTransferPerTick` items per tick (default 256; 0 disables forwarding; maximum 4096) from the server TOML. Several floor barns may feed one central barn. No item entities or FE are consumed by this transfer. The destination credits only the available quantity and the source debits exactly that quantity. All incoming paths share the same capacity and 64 identity slots. Existing contents and NBT format are unchanged. External item handlers support simulated insertion/extraction; input counts appear in the existing collected telemetry and native transfers count as source exports and destination receipts. The top face accepts input but cannot extract; other faces can do both.

## Terminals and visuals

- Vacuum: working area diagram, performance controls, live status and ray/hit/collection history while open.
- Barn: capacity, throughput, lifetime counters and scrollable read-only resource list; no inventory slots.
- Suction uses a custom animated GLSL ribbon. Debug rays and area wireframes use geometry, not particles or physical blocks.
- Sneak-right click for chat diagnostics.

Operator commands:

```
/industrialvacuum debug rays on
/industrialvacuum debug rays off
/industrialvacuum debug rays status
/industrialvacuum debug area on
/industrialvacuum debug area on <x> <y> <z>
/industrialvacuum debug area off
/industrialvacuum debug area status
```

Debug colors: red = block collision, green = item hit (directed acquisition no longer casts empty blue rays). Ray diagnostics are player-local; enabling them can increase network/GPU load. The area overlay shows the configured volume, not guaranteed unobstructed coverage.

## Crafting and storage

All nine blocks have shaped crafting recipes. Ducts use eight iron ingots around black dye; higher tiers use the previous machine in the center. Recipes can be overridden by datapacks. Crafting upgrades do not transfer contents, energy or configuration.

**Empty large barns before breaking them.** Breaking a barn drops its contents as items, which may cause severe lag at higher capacities.

## Build

Java 21:

```sh
./gradlew build
```

Windows: `gradlew.bat build`. The distributable JAR is in `build/libs/`.

## Release status

Initial beta candidate. Dedicated-server, shader-pack and large-scale performance testing are not yet certified. Back up worlds before testing. Report issues at [GitHub Issues](https://github.com/DaniilGavrin/IndustrialVacuum/issues).

See [CHANGELOG.md](CHANGELOG.md) for changes. Licensed under [MIT](LICENSE).

### Terminal interaction hotfix
Menu reach uses Minecraft's eye-to-block interaction geometry and honors extended block reach while preserving an eight-block minimum allowance. Duplicate use packets do not reopen the same valid terminal. Client-only world overlays are skipped behind machine terminals, without changing scanning, suction or debug subscriptions. If a terminal closes within ten server ticks, the server log records its position, reach and any server-side validity rejection. A value of not_rejected_by_stillValid means the reason needs further investigation. This is a candidate fix for reported immediate closure under ceiling vacuums; verify in-game with debug both on and off.

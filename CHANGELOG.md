# Changelog

## Unreleased — directed vacuum scanner

- One spatial item query per active vacuum tick with spare target capacity; direct visibility tests replace blind rays and per-ray entity lookups.
- Distance/stack priority, persistent fair cursor and short blocked-target retry delay.
- Retains physical suction, per-tick collision revalidation, claim protection and all tier/settings limits.
- Standalone target-order regression checks.

## Unreleased — barn logistics

- External item insertion through standard NeoForge capabilities; top input-only, other faces bidirectional.
- Native barn-to-barn duct forwarding at any height with configurable per-source budget, shared directed route cache, cycle detection, partial transfers and backpressure.
- Sneak-right click outlet diagnostics, including cyclic routes and destination coordinates.
- Shared bulk inventory accounting with standalone conservation and simulation checks; existing barn NBT remains compatible.

## 0.1.0 — initial beta candidate

- Four vacuum tiers with independent ray budget and suction speed settings, presets and persistent per-block working areas.
- Four barn tiers with virtual storage, read-only resource lists and throughput telemetry.
- Independent raycasting, collision-aware physical item attraction and duct networks.
- Standard NeoForge FE and item capabilities; optional interoperability with Mekanism transporters.
- Custom GLSL suction rendering, diagnostic ray geometry and virtual area wireframes.
- Full-size machine terminals, live statistics and vacuum history charts.
- Nine shaped crafting recipes and recipe-book unlocks.
- English and Russian localization.

Target: Minecraft 1.21.1, NeoForge 21.1.268, Java 21.

Before public beta publication: verify a clean build, recipe loading, world reload, all equipment tiers, extraction, dedicated server and performance. Large-capacity barns should be emptied before breaking. No claim of compatibility with other loaders or shader packs.

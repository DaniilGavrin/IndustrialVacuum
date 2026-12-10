# Industrial Vacuum — core prototype
Minecraft 1.21.1 / NeoForge / Java 21.

Place ceiling vacuum with the intake facing down. Connect a duct directly to its top port, and route the duct network to the top of a barn. Supply FE from any non-bottom side. Extract from barn with a Mekanism logistical transporter set to Pull (any side except top). Empty-hand right click displays status. Settings in the world serverconfig file. Creative tab only for this prototype; recipes, per-block GUI, tiers and final beam rendering are deferred.

Default: 100 FE/active tick, 10,000 FE buffer, radius 18, depth 9, 32 simultaneous targets, scan every 10 ticks, 1,000 items per barn, 64 distinct item identities. One vacuum chooses the nearest connected loaded barn by duct hop count. Routes are cached and invalidated by topology changes; no forced chunk loading. Line-of-sight raycasts target existing item entities rather than shooting into empty space, then velocity attracts them. Item pickup occurs only at the mouth, with insertion and remainder handling on the server thread. The item handler exposes normal-sized stacks with simulation-safe extraction. Breaking a barn drops its contents (large future capacities will need a safer migration policy).

First manual tests: power and route, wall obstruction, collision, several vacuums competing, full barn, disconnected duct, world reload, Mekanism extraction, no client-only classes on dedicated server. This is an uncompiled development prototype.

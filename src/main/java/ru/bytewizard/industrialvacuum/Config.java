package ru.bytewizard.industrialvacuum;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.IntValue ENERGY_COST = B.defineInRange("energyPerActiveTick", 100, 1, 1000);
    public static final ModConfigSpec.IntValue RADIUS = B.defineInRange("horizontalRadius", 18, 1, 32);
    public static final ModConfigSpec.IntValue DEPTH = B.defineInRange("depthBelow", 9, 1, 32);
    public static final ModConfigSpec.IntValue TARGETS = B.defineInRange("maximumTargets", 32, 1, 128);
    public static final ModConfigSpec.IntValue SCAN_INTERVAL = B.comment("Legacy compatibility only: vacuum ray budgets are now per tick; this value is ignored.").defineInRange("scanIntervalTicks", 1, 1, 100);
    public static final ModConfigSpec.IntValue RAYS_PER_SCAN = B.defineInRange("raysPerScan", 48, 1, 256);
    public static final ModConfigSpec.IntValue BARN_CAPACITY = B.defineInRange("barnCapacity", 1000, 1, 10000);
    public static final ModConfigSpec.IntValue BARN_TRANSFER = B.comment("Native bottom-outlet transfer, items per barn per tick; 0 disables it.").defineInRange("barnTransferPerTick",256,0,4096);
    public static final ModConfigSpec SPEC = B.build();
    private Config() {}
}

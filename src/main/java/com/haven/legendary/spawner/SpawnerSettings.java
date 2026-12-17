package com.haven.legendary.spawner;

import org.bukkit.configuration.ConfigurationSection;

/** Spawner mechanics (vanilla field names), clamped to sane values. */
public record SpawnerSettings(int minDelay, int maxDelay, int spawnCount, int maxNearby,
                              int requiredPlayerRange, int spawnRange) {

    public static SpawnerSettings load(ConfigurationSection s, SpawnerSettings def) {
        int min = clamp(s == null ? def.minDelay : s.getInt("min-spawn-delay-ticks", def.minDelay), 1, 1_000_000);
        int max = clamp(s == null ? def.maxDelay : s.getInt("max-spawn-delay-ticks", def.maxDelay), 1, 1_000_000);
        if (max < min) max = min;
        return new SpawnerSettings(min, max,
                clamp(s == null ? def.spawnCount : s.getInt("spawn-count", def.spawnCount), 1, 16),
                clamp(s == null ? def.maxNearby : s.getInt("max-nearby-entities", def.maxNearby), 1, 64),
                clamp(s == null ? def.requiredPlayerRange : s.getInt("required-player-range", def.requiredPlayerRange), 1, 128),
                clamp(s == null ? def.spawnRange : s.getInt("spawn-range", def.spawnRange), 1, 16));
    }

    public static SpawnerSettings vanillaDefaults() {
        return new SpawnerSettings(400, 800, 2, 6, 16, 4);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}

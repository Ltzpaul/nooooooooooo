package com.haven.legendary.weapon;

import org.bukkit.Material;

import java.util.List;
import java.util.Map;

public record UpgradeSettings(boolean enabled, int maxLevel, double damageBonusPerLevel,
                              double cooldownReductionPerLevel, Map<Integer, List<Cost>> costs) {

    public record Cost(Material material, int amount) {}

    public static final UpgradeSettings DISABLED = new UpgradeSettings(false, 1, 0, 0, Map.of());

    public int effectiveMax() {
        return enabled ? Math.max(1, maxLevel) : 1;
    }

    public double damageScale(int level) {
        if (!enabled) return 1.0;
        return 1.0 + Math.max(0, level - 1) * damageBonusPerLevel;
    }

    /** Multiplier applied to the cooldown (never below 0.5). */
    public double cooldownFactor(int level) {
        if (!enabled) return 1.0;
        return Math.max(0.5, 1.0 - Math.max(0, level - 1) * cooldownReductionPerLevel);
    }

    public List<Cost> costsFor(int level) {
        return costs.getOrDefault(level, List.of());
    }
}

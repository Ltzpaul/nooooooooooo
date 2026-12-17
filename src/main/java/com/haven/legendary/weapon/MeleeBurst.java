package com.haven.legendary.weapon;

import com.haven.legendary.util.EffectService.EffectSet;

/**
 * Mace "wind burst" style passive: a melee hit launches the enemy (and enemies around it) into the air and can
 * bounce the attacker when the hit comes from a fall.
 */
public record MeleeBurst(boolean enabled, long cooldownMs, double targetLaunch, double radius, double nearbyLaunch,
                         int maxTargets, double attackerBounce, double minFallDistance, EffectSet effects) {
    public static final MeleeBurst NONE = new MeleeBurst(false, 0, 0, 0, 0, 0, 0, 0, EffectSet.EMPTY);
}

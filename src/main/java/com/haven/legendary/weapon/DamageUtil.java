package com.haven.legendary.weapon;

import org.bukkit.GameMode;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.scoreboard.Team;

/**
 * Damage helper. Damage is applied with LivingEntity#damage(amount, source) so every protection plugin that
 * cancels EntityDamageByEntityEvent (WorldGuard, GriefPrevention, towny...) automatically vetoes the ability.
 */
public final class DamageUtil {
    private static int abilityDepth = 0;

    private DamageUtil() {}

    /** True while an ability hit is being dispatched (used to avoid double melee multipliers). */
    public static boolean abilityActive() {
        return abilityDepth > 0;
    }

    public static boolean canHarm(Player attacker, LivingEntity target) {
        if (target == null || target.equals(attacker)) return false;
        if (target.isDead() || !target.isValid() || target.isInvulnerable()) return false;
        if (target instanceof ArmorStand) return false;
        if (target.hasMetadata("NPC")) return false; // Citizens & co.
        if (target instanceof Tameable tame && tame.isTamed()
                && attacker.getUniqueId().equals(tame.getOwnerUniqueId())) return false;
        if (target instanceof Player victim) {
            if (!attacker.getWorld().getPVP()) return false;
            GameMode gm = victim.getGameMode();
            if (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR) return false;
            Team team = attacker.getScoreboard().getEntryTeam(attacker.getName());
            if (team != null && !team.allowFriendlyFire() && team.hasEntry(victim.getName())) return false;
        }
        return true;
    }

    /** @return true when damage was really dealt (event not cancelled by a protection plugin). */
    public static boolean damage(Player attacker, LivingEntity target, double amount) {
        if (amount <= 0 || !canHarm(attacker, target)) return false;
        double before = target.getHealth() + target.getAbsorptionAmount();
        abilityDepth++;
        try {
            target.damage(amount, attacker);
        } finally {
            abilityDepth--;
        }
        return target.isDead() || (target.getHealth() + target.getAbsorptionAmount()) < before;
    }
}

package com.haven.legendary.weapon.ability;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Shapes;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Sword: a forward wave of light that damages up to N enemies along a line. Stops at solid blocks. */
public final class SlashAbility extends AbstractAbility {
    private static final double STEP = 0.5;
    private final double width;

    public SlashAbility(HavenLegendary plugin, ConfigurationSection s) {
        super(plugin, s);
        this.width = clamp(s.getDouble("width", 1.5), 0.3, 4.0);
    }

    @Override
    public boolean cast(AbilityContext ctx) {
        Player p = ctx.player();
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Vector side = Shapes.basis(dir)[0];
        double dmg = scaledDamage(ctx);
        plugin.effects().play(castEffects, p.getLocation().add(0, 1, 0));

        Set<UUID> seen = new HashSet<>();
        int hits = 0;
        int steps = (int) Math.ceil(range / STEP);
        for (int i = 1; i <= steps && hits < maxTargets; i++) {
            Location pt = eye.clone().add(dir.clone().multiply(i * STEP)).add(0, -0.4, 0);
            if (!pt.getBlock().isPassable()) break;
            if (i % 2 == 0) {
                // crescent wave front, widening with distance
                double spread = Math.min(width * 1.4, 0.6 + i * 0.12);
                Shapes.crescent(plugin, arcEffects, pt, dir, side, spread, 2);
            } else {
                plugin.effects().particles(trailEffects, pt);
            }
            for (LivingEntity le : w.getNearbyLivingEntities(pt, width, width, width)) {
                if (hits >= maxTargets) break;
                if (le.equals(p) || !seen.add(le.getUniqueId())) continue;
                if (hit(ctx, le, dmg, dir)) hits++;
            }
        }
        plugin.effects().play(impactEffects, eye.clone().add(dir.clone().multiply(Math.min(range, 3.0))).add(0, -0.4, 0));
        return true;
    }
}

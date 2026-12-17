package com.haven.legendary.weapon.ability;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Shapes;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Heavy weapon: ground slam damaging and launching enemies in a radius around the player. */
public final class SlamAbility extends AbstractAbility {
    public SlamAbility(HavenLegendary plugin, ConfigurationSection s) {
        super(plugin, s);
    }

    @Override
    public boolean cast(AbilityContext ctx) {
        Player p = ctx.player();
        World w = p.getWorld();
        Location c = p.getLocation();
        double dmg = scaledDamage(ctx);
        plugin.effects().play(castEffects, c);

        int hits = 0;
        double r2 = range * range;
        for (LivingEntity le : w.getNearbyLivingEntities(c, range, range / 2.0 + 1.0, range)) {
            if (hits >= maxTargets) break;
            if (le.equals(p)) continue;
            if (le.getLocation().distanceSquared(c) > r2) continue;
            Vector away = le.getLocation().toVector().subtract(c.toVector());
            if (hit(ctx, le, dmg, away)) hits++;
        }
        // expanding shock-wave (3 rings over ~5 ticks) + rising pillar
        Shapes.expandingRings(plugin, trailEffects, c, range * 0.95);
        Shapes.column(plugin, arcEffects, c, 2.5, 6);
        plugin.effects().play(impactEffects, c.clone().add(0, 0.3, 0));
        return true;
    }
}

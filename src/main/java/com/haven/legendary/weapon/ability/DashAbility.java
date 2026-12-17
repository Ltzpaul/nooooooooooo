package com.haven.legendary.weapon.ability;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Shapes;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Katana: dash forward and cut everything on the way. The movement is a plain velocity push (no teleport), so
 * region/entry protections and anti-cheat keep working; damage is applied along the straight path up to the first wall.
 */
public final class DashAbility extends AbstractAbility {
    private static final double STEP = 0.5;
    private final double width;
    private final double dashSpeed;

    public DashAbility(HavenLegendary plugin, ConfigurationSection s) {
        super(plugin, s);
        this.width = clamp(s.getDouble("width", 1.4), 0.3, 3.0);
        this.dashSpeed = clamp(s.getDouble("dash-speed", 1.7), 0.5, 3.0);
    }

    @Override
    public boolean cast(AbilityContext ctx) {
        Player p = ctx.player();
        World w = p.getWorld();
        Location start = p.getLocation().add(0, 1.0, 0);
        Vector dir = p.getEyeLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 1.0E-4) dir = new Vector(0, 0, 1);
        dir.normalize();
        Vector side = Shapes.basis(dir)[0];
        double dmg = scaledDamage(ctx);
        plugin.effects().play(castEffects, start);

        Set<UUID> seen = new HashSet<>();
        int hits = 0;
        int steps = (int) Math.ceil(range / STEP);
        Location last = start.clone();
        for (int i = 1; i <= steps; i++) {
            Location pt = start.clone().add(dir.clone().multiply(i * STEP));
            if (!pt.getBlock().isPassable() || !pt.clone().add(0, -0.9, 0).getBlock().isPassable()) break;
            last = pt;
            plugin.effects().particles(trailEffects, pt);
            if (i % 3 == 0) Shapes.crescent(plugin, arcEffects, pt, dir, side, 0.9, 2);
            for (LivingEntity le : w.getNearbyLivingEntities(pt, width, width, width)) {
                if (hits >= maxTargets) break;
                if (le.equals(p) || !seen.add(le.getUniqueId())) continue;
                if (hit(ctx, le, dmg, dir)) hits++;
            }
        }
        // the actual movement
        p.setVelocity(dir.clone().multiply(dashSpeed).setY(0.12));
        p.setFallDistance(0f);
        // after-images (three one-shot delayed bursts, no repeating task)
        final java.util.UUID id = p.getUniqueId();
        for (int k = 1; k <= 3; k++) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player pl = Bukkit.getPlayer(id);
                if (pl != null && pl.isOnline()) plugin.effects().particles(arcEffects, pl.getLocation().add(0, 1.0, 0));
            }, k * 2L);
        }
        plugin.effects().play(impactEffects, last);
        return true;
    }
}

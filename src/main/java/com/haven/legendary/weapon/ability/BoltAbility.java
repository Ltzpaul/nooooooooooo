package com.haven.legendary.weapon.ability;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.weapon.DamageUtil;
import com.haven.legendary.util.Shapes;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/** Staff: instant magic bolt (ray trace, no repeating task and no projectile entity). Hits the first enemy. */
public final class BoltAbility extends AbstractAbility {
    private final double hitRadius;

    public BoltAbility(HavenLegendary plugin, ConfigurationSection s) {
        super(plugin, s);
        this.hitRadius = clamp(s.getDouble("hit-radius", 0.6), 0.1, 2.0);
    }

    @Override
    public boolean cast(AbilityContext ctx) {
        Player p = ctx.player();
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Location start = eye.clone().add(dir.clone().multiply(0.8)).add(0, -0.2, 0);
        plugin.effects().play(castEffects, start);

        RayTraceResult r = w.rayTrace(eye, dir, range, FluidCollisionMode.NEVER, true, hitRadius,
                en -> en instanceof LivingEntity le && !en.equals(p) && DamageUtil.canHarm(p, le));
        Location end;
        LivingEntity target = null;
        if (r == null) {
            end = eye.clone().add(dir.clone().multiply(range));
        } else {
            Vector hp = r.getHitPosition();
            end = new Location(w, hp.getX(), hp.getY(), hp.getZ());
            if (r.getHitEntity() instanceof LivingEntity le) target = le;
        }

        Vector span = end.toVector().subtract(start.toVector());
        double dist = span.length();
        int n = (int) Math.min(24, Math.max(2, Math.ceil(dist / 0.8)));
        Vector[] basis = Shapes.basis(dir);
        for (int i = 0; i <= n; i++) {
            Location c = start.clone().add(span.clone().multiply((double) i / n));
            double ang = i * 0.9;
            double rad = 0.35;
            for (int strand = 0; strand < 2; strand++) {
                double a2 = ang + strand * Math.PI;
                plugin.effects().particles(arcEffects, c.clone()
                        .add(basis[0].clone().multiply(Math.cos(a2) * rad)).add(basis[1].clone().multiply(Math.sin(a2) * rad)));
            }
            if (i % 2 == 0) plugin.effects().particles(trailEffects, c);
        }
        Shapes.ring(plugin, arcEffects, end.clone().add(0, -0.1, 0), 0.9, 12);
        if (target != null) {
            hit(ctx, target, scaledDamage(ctx), dir);
        } else {
            plugin.effects().play(impactEffects, end);
        }
        return true;
    }
}

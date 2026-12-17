package com.haven.legendary.util;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.EffectService.EffectSet;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.util.Vector;

/** Bounded particle shapes (all loops are small and capped). Colours/types come from the config effect sets. */
public final class Shapes {
    private Shapes() {}

    /** Horizontal ring around a centre. */
    public static void ring(HavenLegendary plugin, EffectSet set, Location center, double radius, int points) {
        int n = Math.max(4, Math.min(40, points));
        for (int i = 0; i < n; i++) {
            double a = (Math.PI * 2.0 / n) * i;
            plugin.effects().particles(set, center.clone().add(Math.cos(a) * radius, 0.15, Math.sin(a) * radius));
        }
    }

    /** Three expanding rings over ~5 ticks (one-shot delayed tasks, no repeating task). */
    public static void expandingRings(HavenLegendary plugin, EffectSet set, Location center, double maxRadius) {
        Location c = center.clone();
        for (int k = 1; k <= 3; k++) {
            final double r = maxRadius * k / 3.0;
            final int pts = 10 + 6 * k;
            Bukkit.getScheduler().runTaskLater(plugin, () -> ring(plugin, set, c, r, pts), (k - 1) * 2L);
        }
    }

    /** Vertical column of particles. */
    public static void column(HavenLegendary plugin, EffectSet set, Location base, double height, int points) {
        int n = Math.max(2, Math.min(16, points));
        for (int i = 0; i < n; i++) {
            plugin.effects().particles(set, base.clone().add(0, height * i / (n - 1), 0));
        }
    }

    /** Crescent across the travel direction at a given point (bulging backwards at the tips). */
    public static void crescent(HavenLegendary plugin, EffectSet set, Location point, Vector dir, Vector side,
                                double spread, int halfPoints) {
        for (int k = -halfPoints; k <= halfPoints; k++) {
            double t = k / (double) Math.max(1, halfPoints);
            Location p = point.clone().add(side.clone().multiply(t * spread)).add(dir.clone().multiply(-t * t * 0.9));
            plugin.effects().particles(set, p);
        }
    }

    /** Right/up unit vectors perpendicular to a direction. */
    public static Vector[] basis(Vector dir) {
        Vector right = dir.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() < 1.0E-4) right = new Vector(1, 0, 0);
        right.normalize();
        Vector up = right.clone().crossProduct(dir).normalize();
        return new Vector[]{right, up};
    }
}

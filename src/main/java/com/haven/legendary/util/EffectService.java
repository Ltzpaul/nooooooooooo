package com.haven.legendary.util;

import com.haven.legendary.HavenLegendary;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Parses and plays particle/sound specs.
 *   particle spec: "NAME:count:dx:dy:dz:speed"   (NAME is the vanilla particle key, e.g. SWEEP_ATTACK)
 *   sound spec   : "vanilla.sound.key:volume:pitch"   (no namespace prefix)
 * DUST takes "...:speed:RRGGBB:size" and DUST_COLOR_TRANSITION "...:speed:FROM:TO:size" (hex colours).
 * Other particles that need extra data (block, item ...) are skipped with a warning.
 */
public final class EffectService {
    public record ParticleSpec(Particle particle, int count, double dx, double dy, double dz, double speed, Object data) {}

    public record SoundSpec(String key, float volume, float pitch) {}

    public record EffectSet(List<ParticleSpec> particles, List<SoundSpec> sounds) {
        public static final EffectSet EMPTY = new EffectSet(List.of(), List.of());

        public boolean isEmpty() {
            return particles.isEmpty() && sounds.isEmpty();
        }
    }

    private final HavenLegendary plugin;
    private final Set<String> warned = new HashSet<>();

    public EffectService(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    public EffectSet parse(ConfigurationSection section) {
        if (section == null) return EffectSet.EMPTY;
        List<ParticleSpec> particles = new ArrayList<>();
        for (String s : section.getStringList("particles")) {
            ParticleSpec ps = parseParticle(s);
            if (ps != null) particles.add(ps);
        }
        List<SoundSpec> sounds = new ArrayList<>();
        for (String s : section.getStringList("sounds")) {
            SoundSpec ss = parseSound(s);
            if (ss != null) sounds.add(ss);
        }
        return new EffectSet(List.copyOf(particles), List.copyOf(sounds));
    }

    private ParticleSpec parseParticle(String raw) {
        try {
            String[] p = raw.trim().split(":");
            String name = p[0].trim().toLowerCase(Locale.ROOT);
            Particle particle = Registry.PARTICLE_TYPE.get(NamespacedKey.minecraft(name));
            if (particle == null) {
                warnOnce("Unknown particle '" + p[0] + "' in effect spec '" + raw + "' (use the vanilla particle key)");
                return null;
            }
            int count = p.length > 1 ? Integer.parseInt(p[1].trim()) : 1;
            double dx = p.length > 2 ? Double.parseDouble(p[2].trim()) : 0;
            double dy = p.length > 3 ? Double.parseDouble(p[3].trim()) : 0;
            double dz = p.length > 4 ? Double.parseDouble(p[4].trim()) : 0;
            double speed = p.length > 5 ? Double.parseDouble(p[5].trim()) : 0;
            Class<?> type = particle.getDataType();
            Object data = null;
            if (type == Particle.DustOptions.class) {
                // DUST:count:dx:dy:dz:speed:RRGGBB:size
                Color c = p.length > 6 ? color(p[6]) : Color.WHITE;
                float size = p.length > 7 ? Float.parseFloat(p[7].trim()) : 1.0f;
                data = new Particle.DustOptions(c, Math.max(0.2f, Math.min(4.0f, size)));
            } else if (type == Particle.DustTransition.class) {
                // DUST_COLOR_TRANSITION:count:dx:dy:dz:speed:FROM:TO:size
                Color from = p.length > 6 ? color(p[6]) : Color.WHITE;
                Color to = p.length > 7 ? color(p[7]) : Color.WHITE;
                float size = p.length > 8 ? Float.parseFloat(p[8].trim()) : 1.0f;
                data = new Particle.DustTransition(from, to, Math.max(0.2f, Math.min(4.0f, size)));
            } else if (type != Void.class) {
                warnOnce("Particle '" + p[0] + "' needs extra data that is not supported; skipped.");
                return null;
            }
            return new ParticleSpec(particle, Math.max(0, count), dx, dy, dz, speed, data);
        } catch (RuntimeException e) {
            warnOnce("Invalid particle spec '" + raw + "': " + e.getMessage());
            return null;
        }
    }

    private static Color color(String hex) {
        String h = hex.trim();
        if (h.startsWith("#")) h = h.substring(1);
        return Color.fromRGB(Integer.parseInt(h, 16) & 0xFFFFFF);
    }

    private SoundSpec parseSound(String raw) {
        try {
            String[] p = raw.trim().split(":");
            if (p[0].isBlank()) return null;
            float vol = p.length > 1 ? Float.parseFloat(p[1].trim()) : 1.0f;
            float pitch = p.length > 2 ? Float.parseFloat(p[2].trim()) : 1.0f;
            return new SoundSpec(p[0].trim().toLowerCase(Locale.ROOT), vol, pitch);
        } catch (RuntimeException e) {
            warnOnce("Invalid sound spec '" + raw + "': " + e.getMessage());
            return null;
        }
    }

    private void warnOnce(String msg) {
        if (warned.add(msg)) plugin.getLogger().warning(msg);
    }

    /** Clears the warning cache (called on reload). */
    public void reset() {
        warned.clear();
    }

    public void play(EffectSet set, Location loc) {
        if (set == null || set.isEmpty() || loc == null || loc.getWorld() == null) return;
        if (!plugin.configs().main().getBoolean("effects.enabled", true)) return;
        particles(set, loc);
        sounds(set, loc);
    }

    public void particles(EffectSet set, Location loc) {
        if (set == null || loc == null || loc.getWorld() == null) return;
        var cfg = plugin.configs().main();
        if (!cfg.getBoolean("effects.enabled", true) || !cfg.getBoolean("effects.particles", true)) return;
        double density = Math.max(0.0, Math.min(1.0, cfg.getDouble("effects.particle-density", 1.0)));
        int max = Math.max(1, cfg.getInt("effects.max-particles-per-call", 40));
        World w = loc.getWorld();
        for (ParticleSpec ps : set.particles()) {
            int count = (int) Math.min(max, Math.ceil(ps.count() * density));
            if (ps.count() > 0 && count < 1) continue;
            w.spawnParticle(ps.particle(), loc, count, ps.dx(), ps.dy(), ps.dz(), ps.speed(), ps.data());
        }
    }

    public void sounds(EffectSet set, Location loc) {
        if (set == null || loc == null || loc.getWorld() == null) return;
        var cfg = plugin.configs().main();
        if (!cfg.getBoolean("effects.enabled", true) || !cfg.getBoolean("effects.sounds", true)) return;
        World w = loc.getWorld();
        for (SoundSpec ss : set.sounds()) {
            w.playSound(loc, ss.key(), SoundCategory.PLAYERS, ss.volume(), ss.pitch());
        }
    }
}

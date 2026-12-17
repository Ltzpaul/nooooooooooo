package com.haven.legendary.weapon.ability;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.EffectService;
import com.haven.legendary.util.EffectService.EffectSet;
import com.haven.legendary.weapon.DamageUtil;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Shared configuration parsing + hit handling for all abilities. Values are clamped by config.yml safety limits. */
public abstract class AbstractAbility implements WeaponAbility {
    protected record PotionSpec(PotionEffectType type, int ticks, int amplifier) {}

    protected final HavenLegendary plugin;
    private final String type;
    private final String name;
    private final List<String> description;
    protected final double damage;
    protected final double range;
    protected final int maxTargets;
    protected final double knockback;
    protected final double knockbackLift;
    private final double cooldownSeconds;
    protected final List<PotionSpec> potions = new ArrayList<>();
    protected final EffectSet castEffects;
    protected final EffectSet trailEffects;
    protected final EffectSet impactEffects;
    protected final EffectSet arcEffects;
    protected final int fireTicks;

    protected AbstractAbility(HavenLegendary plugin, ConfigurationSection s) {
        this.plugin = plugin;
        this.type = s.getString("type", "UNKNOWN").toUpperCase(Locale.ROOT);
        this.name = s.getString("name", "Ability");
        this.description = List.copyOf(s.getStringList("description"));
        var main = plugin.configs().main();
        this.damage = clamp(s.getDouble("damage", 5.0), 0.0, main.getDouble("abilities.max-damage", 30.0));
        this.range = clamp(s.getDouble("range", 6.0), 0.5, main.getDouble("abilities.max-range", 30.0));
        this.maxTargets = (int) clamp(s.getInt("max-targets", 1), 1, main.getInt("abilities.max-targets", 10));
        this.knockback = clamp(s.getDouble("knockback", 0.0), 0.0, 3.0);
        this.knockbackLift = clamp(s.getDouble("knockback-lift", 0.2), 0.0, 1.5);
        this.cooldownSeconds = clamp(s.getDouble("cooldown-seconds", 10.0), 0.5, 3600.0);
        for (String raw : s.getStringList("potion-effects")) {
            PotionSpec ps = parsePotion(raw);
            if (ps != null) potions.add(ps);
        }
        EffectService fx = plugin.effects();
        ConfigurationSection e = s.getConfigurationSection("effects");
        this.castEffects = fx.parse(e == null ? null : e.getConfigurationSection("cast"));
        this.trailEffects = fx.parse(e == null ? null : e.getConfigurationSection("trail"));
        this.impactEffects = fx.parse(e == null ? null : e.getConfigurationSection("impact"));
        EffectSet arc = fx.parse(e == null ? null : e.getConfigurationSection("arc"));
        this.arcEffects = arc.isEmpty() ? this.trailEffects : arc;
        this.fireTicks = (int) clamp(s.getInt("fire-ticks", 0), 0, 200);
    }

    protected static double clamp(double v, double min, double max) {
        if (Double.isNaN(v)) return min;
        return Math.max(min, Math.min(max, v));
    }

    private PotionSpec parsePotion(String raw) {
        try {
            String[] p = raw.trim().split(":");
            PotionEffectType t = Registry.EFFECT.get(NamespacedKey.minecraft(p[0].trim().toLowerCase(Locale.ROOT)));
            if (t == null) {
                plugin.getLogger().warning("Unknown potion effect '" + p[0] + "' in ability " + name);
                return null;
            }
            int ticks = p.length > 1 ? Integer.parseInt(p[1].trim()) : 40;
            int amp = p.length > 2 ? Integer.parseInt(p[2].trim()) : 0;
            return new PotionSpec(t, Math.max(1, Math.min(ticks, 20 * 30)), Math.max(0, Math.min(amp, 4)));
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("Invalid potion spec '" + raw + "' in ability " + name + ": " + ex.getMessage());
            return null;
        }
    }

    /** Applies damage, knockback, potion effects and impact effects. @return true if damage was dealt. */
    protected boolean hit(AbilityContext ctx, LivingEntity target, double dmg, Vector direction) {
        if (!DamageUtil.damage(ctx.player(), target, dmg)) return false;
        if (target.isDead()) {
            plugin.effects().play(impactEffects, target.getLocation().add(0, 1, 0));
            return true;
        }
        if (knockback > 0 || knockbackLift > 0) {
            Vector v = direction == null ? new Vector() : direction.clone().setY(0);
            if (v.lengthSquared() > 1.0E-6) v.normalize().multiply(knockback);
            else v = new Vector();
            v.setY(knockbackLift);
            if (Double.isFinite(v.getX()) && Double.isFinite(v.getY()) && Double.isFinite(v.getZ())) {
                target.setVelocity(target.getVelocity().add(v));
            }
        }
        for (PotionSpec ps : potions) {
            target.addPotionEffect(new PotionEffect(ps.type(), ps.ticks(), ps.amplifier()));
        }
        if (fireTicks > 0) target.setFireTicks(Math.max(target.getFireTicks(), fireTicks));
        plugin.effects().play(impactEffects, target.getLocation().add(0, 1, 0));
        return true;
    }

    protected double scaledDamage(AbilityContext ctx) {
        return Math.min(plugin.configs().main().getDouble("abilities.max-damage", 30.0) * 2.0,
                damage * ctx.damageScale());
    }

    @Override public String type() { return type; }
    @Override public String name() { return name; }
    @Override public List<String> description() { return description; }
    @Override public double damage() { return damage; }
    @Override public double range() { return range; }
    @Override public int maxTargets() { return maxTargets; }
    @Override public double cooldownSeconds() { return cooldownSeconds; }
}

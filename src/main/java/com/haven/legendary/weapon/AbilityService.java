package com.haven.legendary.weapon;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import com.haven.legendary.weapon.ability.AbilityContext;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

/** Central gate for casting abilities: permissions, worlds, cooldowns, error safety, feedback. */
public final class AbilityService {
    private final HavenLegendary plugin;

    public AbilityService(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    public long effectiveCooldownMs(LegendaryWeapon w, int level) {
        double f = plugin.weapons().upgrades().cooldownFactor(level);
        return Math.max(500L, Math.round(w.ability().cooldownSeconds() * 1000.0 * f));
    }

    public void tryCast(Player p, WeaponInstance wi) {
        var cfg = plugin.configs().main();
        LegendaryWeapon w = wi.weapon();
        if (!w.enabled()) return;
        if (!p.hasPermission("havenlegendary.use")) {
            plugin.messages().actionBar(p, "ability-no-permission");
            return;
        }
        List<String> disabled = cfg.getStringList("abilities.disabled-worlds");
        if (disabled.contains(p.getWorld().getName())) {
            plugin.messages().actionBar(p, "ability-world-disabled");
            return;
        }
        long cdMs = effectiveCooldownMs(w, wi.level());
        long rem = plugin.cooldowns().remainingMs(p, w.id(), cdMs);
        if (rem > 0) {
            showCooldown(p, w, rem, cdMs);
            return;
        }
        long globalMs = Math.max(0L, cfg.getLong("abilities.global-cooldown-ms", 750L));
        if (plugin.cooldowns().globalRemainingMs(p, globalMs) > 0) return;

        // start BEFORE casting so an exception or re-entrant event can never yield a free cast
        plugin.cooldowns().start(p, w.id(), cdMs);
        plugin.cooldowns().startGlobal(p, globalMs);
        boolean cast;
        try {
            double scale = plugin.weapons().upgrades().damageScale(wi.level());
            cast = w.ability().cast(new AbilityContext(plugin, p, w, wi.level(), scale));
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.SEVERE, "Ability '" + w.id() + "' threw an exception; cooldown refunded.", ex);
            plugin.cooldowns().clear(p, w.id());
            return;
        }
        if (!cast) {
            plugin.cooldowns().clear(p, w.id());
            return;
        }
        plugin.messages().actionBar(p, "ability-used", "{ability}", w.ability().name());
        if (cfg.getBoolean("abilities.notify-ready", true)) {
            UUID id = p.getUniqueId();
            String name = Text.strip(w.displayName());
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player pl = Bukkit.getPlayer(id);
                if (pl != null && pl.isOnline()) plugin.messages().actionBar(pl, "ability-ready", "{weapon}", name);
            }, Math.max(1L, cdMs / 50L + 1L));
        }
    }

    private void showCooldown(Player p, LegendaryWeapon w, long remMs, long totalMs) {
        var cfg = plugin.configs().main();
        double elapsed = 1.0 - ((double) remMs / (double) Math.max(1L, totalMs));
        String bar = Text.bar(elapsed, Math.max(3, cfg.getInt("abilities.cooldown-bar.length", 10)),
                cfg.getString("abilities.cooldown-bar.filled", "&a■"),
                cfg.getString("abilities.cooldown-bar.empty", "&8■"));
        plugin.messages().actionBar(p, "ability-cooldown",
                "{weapon}", Text.strip(w.displayName()), "{bar}", bar, "{time}", Text.decimal(remMs / 1000.0));
    }
}

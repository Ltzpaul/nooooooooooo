package com.haven.legendary.spawner;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Mob kill -> that mob's spawner, with anti-farm controls. */
public final class MobDropService {
    private final HavenLegendary plugin;
    private final Map<UUID, Long> lastDrop = new HashMap<>();
    private final Map<UUID, ArrayDeque<Long>> hourly = new HashMap<>();

    public MobDropService(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    /** Frees per-player state (called on quit and reload) - no memory leak. */
    public void forget(UUID id) {
        lastDrop.remove(id);
        hourly.remove(id);
    }

    public void clearAll() {
        lastDrop.clear();
        hourly.clear();
    }

    public void handle(EntityDeathEvent e) {
        SpawnerConfig c = plugin.spawnerConfig();
        if (!c.dropEnabled) return;
        LivingEntity victim = e.getEntity();
        if (victim instanceof Player) return;
        Player killer = victim.getKiller();
        if (c.playerKillOnly && killer == null) return;
        if (c.dropDisabledWorlds.contains(victim.getWorld().getName())) return;

        EntityType type = victim.getType();
        Double chance = c.mobChances.get(type);
        if (chance == null) {
            if (!c.useDefaultForUnlisted || !type.isSpawnable()) return;
            chance = c.defaultChance;
        }
        if (c.excludeSpawnerMobs
                && victim.getPersistentDataContainer().has(plugin.keys().excludedMob, PersistentDataType.BYTE)) return;
        if (c.excludeNamed && victim.customName() != null) return;

        double pct = chance;
        if (killer != null && c.lootingBonus > 0) {
            int looting = killer.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.LOOTING);
            pct += looting * c.lootingBonus;
        }
        pct = Math.min(pct, c.maxChance);
        if (pct <= 0 || ThreadLocalRandom.current().nextDouble() * 100.0 >= pct) return;

        if (c.antiFarmEnabled) {
            if (c.maxNearbySameType > 0) {
                long same = victim.getNearbyEntities(3, 3, 3).stream().filter(n -> n.getType() == type).count();
                if (same > c.maxNearbySameType) return;
            }
            if (killer != null && !allowAndRecord(killer.getUniqueId(), c)) return;
        }

        ItemStack item = plugin.spawnerItems().create(type, 1);
        if (c.giveDirectly && killer != null) {
            for (ItemStack left : killer.getInventory().addItem(item).values()) {
                victim.getWorld().dropItemNaturally(victim.getLocation(), left);
            }
        } else {
            e.getDrops().add(item);
        }
        plugin.effects().play(c.dropEffects, victim.getLocation().add(0, 0.5, 0));
        if (killer != null) {
            plugin.messages().send(killer, "spawner-drop-obtained", "{mob}", Text.pretty(MobTypes.key(type)));
        }
    }

    private boolean allowAndRecord(UUID id, SpawnerConfig c) {
        long now = System.currentTimeMillis();
        Long last = lastDrop.get(id);
        if (last != null && now - last < c.perPlayerCooldownSeconds * 1000L) return false;
        if (c.maxDropsPerHour > 0) {
            ArrayDeque<Long> q = hourly.computeIfAbsent(id, k -> new ArrayDeque<>());
            while (!q.isEmpty() && now - q.peekFirst() > 3_600_000L) q.pollFirst();
            if (q.size() >= c.maxDropsPerHour) return false;
            q.addLast(now);
        }
        lastDrop.put(id, now);
        return true;
    }
}

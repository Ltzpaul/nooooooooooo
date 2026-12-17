package com.haven.legendary.listener;

import com.haven.legendary.HavenLegendary;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;

public final class MobDropListener implements Listener {
    private final HavenLegendary plugin;

    public MobDropListener(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    /** Flags mobs that must never drop spawners (spawner/egg/breeding ...). Natural mobs are not touched. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (plugin.spawnerConfig().excludedReasons.contains(e.getSpawnReason())) {
            e.getEntity().getPersistentDataContainer().set(plugin.keys().excludedMob, PersistentDataType.BYTE, (byte) 1);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(EntityDeathEvent e) {
        plugin.mobDrops().handle(e);
    }
}

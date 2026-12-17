package com.haven.legendary.spawner;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.StackMath;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Reads/writes stack data on placed spawners. The LONG count lives in the spawner tile entity's
 * PersistentDataContainer, so it is saved with the chunk (survives unloads and restarts) - no database needed.
 */
public final class SpawnerService {
    private final HavenLegendary plugin;

    public SpawnerService(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    /** @return type + count of a placed spawner, or null when the block is no (typed) spawner. */
    public SpawnerStack read(Block b) {
        if (b == null || b.getType() != Material.SPAWNER) return null;
        BlockState st = b.getState(false);
        if (!(st instanceof CreatureSpawner cs)) return null;
        EntityType type = cs.getSpawnedType();
        if (type == null) return null;
        Long c = cs.getPersistentDataContainer().get(plugin.keys().spawnerCount, PersistentDataType.LONG);
        long count = (c == null || c < 1) ? 1L : c;
        return new SpawnerStack(type, count);
    }

    /** Writes type, count and nerf settings. @return false when the block is not a spawner (yet). */
    public boolean write(Block b, EntityType type, long count, boolean resetDelay) {
        if (b == null || b.getType() != Material.SPAWNER) return false;
        BlockState st = b.getState();
        if (!(st instanceof CreatureSpawner cs)) return false;
        cs.setSpawnedType(type);
        cs.getPersistentDataContainer().set(plugin.keys().spawnerCount, PersistentDataType.LONG, count);
        applyNerf(cs, type, count, resetDelay);
        cs.update(true, false);
        return true;
    }

    /**
     * Adds to the stack count of a placed spawner.
     * @throws ArithmeticException on overflow or when max-stack would be exceeded (nothing is written).
     * @throws IllegalStateException if the block is not a spawner
     */
    public long add(Block b, long amount) {
        BlockState st = b.getState();
        if (!(st instanceof CreatureSpawner cs) || cs.getSpawnedType() == null) {
            throw new IllegalStateException("not a typed spawner");
        }
        PersistentDataContainer pdc = cs.getPersistentDataContainer();
        Long cur = pdc.get(plugin.keys().spawnerCount, PersistentDataType.LONG);
        long current = (cur == null || cur < 1) ? 1L : cur;
        long next = StackMath.addExact(current, amount, plugin.spawnerConfig().maxStack);
        pdc.set(plugin.keys().spawnerCount, PersistentDataType.LONG, next);
        applyNerf(cs, cs.getSpawnedType(), next, false);
        cs.update(true, false);
        return next;
    }

    /** Applies the nerf values (+ optional stack-based speed formula). Caller must call cs.update(). */
    public void applyNerf(CreatureSpawner cs, EntityType type, long count, boolean resetDelay) {
        SpawnerConfig c = plugin.spawnerConfig();
        SpawnerSettings s = c.settingsFor(type);
        double factor = StackMath.speedFactor(c.stackMode, count, c.stackCoefficient, c.maxSpeedMultiplier);
        int min = StackMath.scaleDelay(s.minDelay(), factor, c.absoluteMinDelay);
        int max = Math.max(min, StackMath.scaleDelay(s.maxDelay(), factor, c.absoluteMinDelay));
        // Bukkit validates min <= max on every setter, so lower min first, then set max, then final min.
        cs.setMinSpawnDelay(1);
        cs.setMaxSpawnDelay(max);
        cs.setMinSpawnDelay(min);
        cs.setSpawnCount(s.spawnCount());
        cs.setMaxNearbyEntities(s.maxNearby());
        cs.setRequiredPlayerRange(s.requiredPlayerRange());
        cs.setSpawnRange(s.spawnRange());
        if (resetDelay) cs.setDelay(ThreadLocalRandom.current().nextInt(min, max + 1));
        cs.getPersistentDataContainer().set(plugin.keys().nerfVersion, PersistentDataType.INTEGER, c.nerfVersion);
    }

    /** Used on chunk load: nerfs spawners that never saw the current nerf version. */
    public void ensureNerfed(Block b) {
        BlockState st = b.getState();
        if (!(st instanceof CreatureSpawner cs)) return;
        EntityType type = cs.getSpawnedType();
        if (type == null) return;
        Integer v = cs.getPersistentDataContainer().get(plugin.keys().nerfVersion, PersistentDataType.INTEGER);
        if (v != null && v == plugin.spawnerConfig().nerfVersion) return;
        Long c = cs.getPersistentDataContainer().get(plugin.keys().spawnerCount, PersistentDataType.LONG);
        applyNerf(cs, type, (c == null || c < 1) ? 1L : c, false);
        cs.update(true, false);
    }
}

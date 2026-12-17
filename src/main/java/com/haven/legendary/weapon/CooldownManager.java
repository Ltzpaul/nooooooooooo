package com.haven.legendary.weapon;

import com.haven.legendary.HavenLegendary;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;

/**
 * Cooldowns live in the PLAYER's PersistentDataContainer (absolute expiry time), keyed by weapon id - not by item.
 * So swapping/duplicating items, dropping the weapon or relogging cannot reset them, and there is no
 * in-memory per-player cache that could leak.
 */
public final class CooldownManager {
    private static final String GLOBAL = "global";
    private final HavenLegendary plugin;
    private final Map<String, NamespacedKey> keyCache = new HashMap<>();

    public CooldownManager(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    private NamespacedKey key(String id) {
        return keyCache.computeIfAbsent(id, k -> new NamespacedKey(plugin, "cd_" + k));
    }

    public void clearKeyCache() {
        keyCache.clear();
    }

    /** @return remaining milliseconds (0 = ready). Clamped to maxMs to defuse clock rollbacks. */
    public long remainingMs(Player p, String id, long maxMs) {
        PersistentDataContainer pdc = p.getPersistentDataContainer();
        Long expiry = pdc.get(key(id), PersistentDataType.LONG);
        if (expiry == null) return 0L;
        long rem = expiry - System.currentTimeMillis();
        if (rem <= 0) {
            pdc.remove(key(id));
            return 0L;
        }
        return Math.min(rem, Math.max(1L, maxMs));
    }

    public void start(Player p, String id, long ms) {
        p.getPersistentDataContainer().set(key(id), PersistentDataType.LONG, System.currentTimeMillis() + Math.max(0L, ms));
    }

    public void clear(Player p, String id) {
        p.getPersistentDataContainer().remove(key(id));
    }

    public long globalRemainingMs(Player p, long globalMs) {
        return remainingMs(p, GLOBAL, globalMs);
    }

    public void startGlobal(Player p, long globalMs) {
        if (globalMs > 0) start(p, GLOBAL, globalMs);
    }
}

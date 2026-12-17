package com.haven.legendary.spawner;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** EntityType helpers independent of enum/registry representation. */
public final class MobTypes {
    private MobTypes() {}

    /** @return the spawnable living EntityType for a name like "zombie" / "WITHER_SKELETON" or null. */
    public static EntityType parse(String name) {
        if (name == null || name.isBlank()) return null;
        String k = name.trim().toLowerCase(Locale.ROOT);
        if (k.startsWith("minecraft:")) k = k.substring("minecraft:".length());
        NamespacedKey key = NamespacedKey.minecraft(k);
        EntityType t = Registry.ENTITY_TYPE.get(key);
        if (t == null || !t.isSpawnable() || !t.isAlive()) return null;
        return t;
    }

    public static String key(EntityType type) {
        return type.getKey().getKey();
    }

    /** All spawnable living mobs, for tab completion. */
    public static List<String> allKeys() {
        List<String> out = new ArrayList<>();
        for (EntityType t : Registry.ENTITY_TYPE) {
            if (t.isSpawnable() && t.isAlive()) out.add(t.getKey().getKey());
        }
        return out;
    }
}

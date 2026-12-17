package com.haven.legendary.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/** All PersistentDataContainer keys used by the plugin. */
public final class Keys {
    public final NamespacedKey weaponId;
    public final NamespacedKey weaponLevel;
    public final NamespacedKey weaponSerial;
    public final NamespacedKey itemSignature;
    public final NamespacedKey spawnerType;
    public final NamespacedKey spawnerCount;
    public final NamespacedKey spawnerSignature;
    public final NamespacedKey nerfVersion;
    public final NamespacedKey excludedMob;
    public final NamespacedKey guiItem;
    public final NamespacedKey hologram;

    public Keys(Plugin plugin) {
        weaponId = new NamespacedKey(plugin, "weapon_id");
        weaponLevel = new NamespacedKey(plugin, "weapon_level");
        weaponSerial = new NamespacedKey(plugin, "weapon_serial");
        itemSignature = new NamespacedKey(plugin, "weapon_sig");
        spawnerType = new NamespacedKey(plugin, "spawner_type");
        spawnerCount = new NamespacedKey(plugin, "spawner_count");
        spawnerSignature = new NamespacedKey(plugin, "spawner_sig");
        nerfVersion = new NamespacedKey(plugin, "nerf_version");
        excludedMob = new NamespacedKey(plugin, "excluded_mob");
        guiItem = new NamespacedKey(plugin, "gui_item");
        hologram = new NamespacedKey(plugin, "hologram");
    }
}

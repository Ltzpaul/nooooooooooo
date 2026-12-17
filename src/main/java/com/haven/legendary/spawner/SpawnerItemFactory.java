package com.haven.legendary.spawner;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Keys;
import com.haven.legendary.util.Text;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Creates/reads signed spawner items. A renamed vanilla spawner carries no data and is never treated as a Haven spawner. */
public final class SpawnerItemFactory {
    private final HavenLegendary plugin;

    public SpawnerItemFactory(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    private Keys keys() { return plugin.keys(); }

    private static String payload(String type, long count) {
        return "S|" + type + "|" + count;
    }

    public ItemStack create(EntityType type, long count) {
        ItemStack it = new ItemStack(Material.SPAWNER);
        ItemMeta raw = it.getItemMeta();
        if (raw instanceof BlockStateMeta bsm) {
            BlockState state = bsm.getBlockState();
            if (state instanceof CreatureSpawner cs) {
                cs.setSpawnedType(type);
                bsm.setBlockState(cs);
            }
            raw = bsm;
        }
        decorate(raw, type, count);
        PersistentDataContainer pdc = raw.getPersistentDataContainer();
        String key = MobTypes.key(type);
        pdc.set(keys().spawnerType, PersistentDataType.STRING, key);
        pdc.set(keys().spawnerCount, PersistentDataType.LONG, count);
        pdc.set(keys().spawnerSignature, PersistentDataType.STRING, plugin.signer().sign(payload(key, count)));
        it.setItemMeta(raw);
        return it;
    }

    /** Unsigned preview item for GUIs (cannot be placed as a stack even if it leaks). */
    public ItemStack createDisplay(EntityType type, long count) {
        ItemStack it = new ItemStack(Material.SPAWNER);
        ItemMeta meta = it.getItemMeta();
        decorate(meta, type, count);
        it.setItemMeta(meta);
        return it;
    }

    private void decorate(ItemMeta meta, EntityType type, long count) {
        SpawnerConfig c = plugin.spawnerConfig();
        String mob = Text.pretty(MobTypes.key(type));
        String num = Text.number(count);
        meta.displayName(Text.c(Text.replace(c.itemName, "{mob}", mob, "{count}", num)));
        List<String> lore = new ArrayList<>();
        for (String l : c.itemLore) lore.add(Text.replace(l, "{mob}", mob, "{count}", num));
        meta.lore(Text.lines(lore));
    }

    /** @return verified stack data, or null if the item is not a genuine Haven spawner. */
    public SpawnerStack read(ItemStack item) {
        if (item == null || item.getType() != Material.SPAWNER || !item.hasItemMeta()) return null;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String type = pdc.get(keys().spawnerType, PersistentDataType.STRING);
        Long count = pdc.get(keys().spawnerCount, PersistentDataType.LONG);
        if (type == null || count == null || count < 1) return null;
        String sig = pdc.get(keys().spawnerSignature, PersistentDataType.STRING);
        if (plugin.configs().main().getBoolean("security.sign-items", true)
                && !plugin.signer().verify(payload(type, count), sig)) {
            return null;
        }
        EntityType et = MobTypes.parse(type);
        return et == null ? null : new SpawnerStack(et, count);
    }

    /** @return true if the item carries Haven spawner data (valid or forged). */
    public boolean claimsToBeStack(ItemStack item) {
        if (item == null || item.getType() != Material.SPAWNER || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(keys().spawnerType, PersistentDataType.STRING);
    }

    /** Mob type baked into a plain (vanilla) spawner item, or null. */
    public EntityType vanillaType(ItemStack item) {
        if (item == null || item.getType() != Material.SPAWNER || !item.hasItemMeta()) return null;
        if (item.getItemMeta() instanceof BlockStateMeta bsm && bsm.getBlockState() instanceof CreatureSpawner cs) {
            return cs.getSpawnedType();
        }
        return null;
    }
}

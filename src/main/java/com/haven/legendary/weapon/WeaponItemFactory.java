package com.haven.legendary.weapon;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Keys;
import com.haven.legendary.util.Text;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Creates and verifies legendary weapon items. Identity = PDC (weapon_id, level, serial) + HMAC signature.
 * The display name is NEVER used for identification.
 */
public final class WeaponItemFactory {
    private final HavenLegendary plugin;
    private final Set<String> spoofLogged = new HashSet<>();

    public WeaponItemFactory(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    private Keys keys() { return plugin.keys(); }

    private static String payload(String id, int level, String serial) {
        return "W|" + id + "|" + level + "|" + serial;
    }

    /** @return a signed weapon or null if the weapon is disabled. */
    public ItemStack create(LegendaryWeapon w, int level) {
        if (plugin.weapons().unavailableReason(w) != null) return null;
        return apply(base(w), w, level, UUID.randomUUID().toString());
    }

    /** Plain item of the configured material carrying the vanilla item_model component (resource-pack model). */
    private ItemStack base(LegendaryWeapon w) {
        ItemStack it = new ItemStack(w.material());
        ItemMeta meta = it.getItemMeta();
        meta.setItemModel(w.itemModel());
        it.setItemMeta(meta);
        return it;
    }

    private ItemStack apply(ItemStack base, LegendaryWeapon w, int level, String serial) {
        int lvl = Math.max(1, Math.min(level, plugin.weapons().upgrades().effectiveMax()));
        ItemMeta meta = base.getItemMeta();
        decorate(meta, w, lvl);
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(keys().weaponId, PersistentDataType.STRING, w.id());
        pdc.set(keys().weaponLevel, PersistentDataType.INTEGER, lvl);
        pdc.set(keys().weaponSerial, PersistentDataType.STRING, serial);
        pdc.set(keys().itemSignature, PersistentDataType.STRING, plugin.signer().sign(payload(w.id(), lvl, serial)));
        base.setItemMeta(meta);
        base.setAmount(1);
        return base;
    }

    private void decorate(ItemMeta meta, LegendaryWeapon w, int level) {
        meta.displayName(Text.c(w.displayName()));
        meta.lore(Text.lines(buildLore(w, level)));
        if (w.unbreakable()) {
            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        }
        if (w.hideAttributes()) meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
    }

    /** Un-signed copy for GUIs: carries NO weapon identity, so a leaked GUI item is worthless. */
    public ItemStack createDisplay(LegendaryWeapon w, int level) {
        if (plugin.weapons().unavailableReason(w) != null) return null;
        ItemStack base = base(w);
        ItemMeta meta = base.getItemMeta();
        decorate(meta, w, level);
        base.setItemMeta(meta);
        base.setAmount(1);
        return base;
    }

    public List<String> buildLore(LegendaryWeapon w, int level) {
        UpgradeSettings up = plugin.weapons().upgrades();
        double dmg = w.ability().damage() * up.damageScale(level);
        double cd = w.ability().cooldownSeconds() * up.cooldownFactor(level);
        String[] kv = {
                "{rarity}", w.rarity().colored(),
                "{ability}", w.ability().name(),
                "{damage}", Text.decimal(dmg),
                "{cooldown}", Text.decimal(cd),
                "{level}", String.valueOf(level),
                "{max_level}", String.valueOf(up.effectiveMax()),
                "{range}", Text.decimal(w.ability().range()),
                "{max_targets}", String.valueOf(w.ability().maxTargets())
        };
        List<String> out = new ArrayList<>();
        for (String line : plugin.weapons().loreTemplate()) {
            if (line.contains("{description}")) {
                for (String d : w.description()) out.add(Text.replace(line, "{description}", Text.replace(d, kv)));
            } else if (line.contains("{ability_desc}")) {
                for (String d : w.ability().description()) out.add(Text.replace(line, "{ability_desc}", Text.replace(d, kv)));
            } else {
                out.add(Text.replace(line, kv));
            }
        }
        return out;
    }

    /** Verifies and decodes a weapon. Returns null for anything that is not a genuine, signed legendary item. */
    public WeaponInstance identify(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(keys().weaponId, PersistentDataType.STRING);
        if (id == null) return null;
        Integer lvl = pdc.get(keys().weaponLevel, PersistentDataType.INTEGER);
        String serial = pdc.get(keys().weaponSerial, PersistentDataType.STRING);
        String sig = pdc.get(keys().itemSignature, PersistentDataType.STRING);
        if (lvl == null || serial == null) {
            spoof(id, "missing level/serial");
            return null;
        }
        var cfg = plugin.configs().main();
        if (cfg.getBoolean("security.sign-items", true) && !plugin.signer().verify(payload(id, lvl, serial), sig)) {
            spoof(id, "invalid signature");
            return null;
        }
        LegendaryWeapon w = plugin.weapons().get(id);
        if (w == null) return null; // weapon removed from config: item is inert
        // the visual model is re-applied from config so old items follow model changes
        if (item.getType() != w.material()) {
            spoof(id, "unexpected base material " + item.getType());
            return null;
        }
        int level = Math.max(1, Math.min(lvl, plugin.weapons().upgrades().effectiveMax()));
        return new WeaponInstance(w, level, serial);
    }

    /** @return true when the item carries a weapon id at all (valid or not). */
    public boolean claimsToBeWeapon(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(keys().weaponId, PersistentDataType.STRING);
    }

    /** Returns a copy of the (already verified) item at a new level, re-signed with the same serial. */
    public ItemStack withLevel(ItemStack item, WeaponInstance wi, int newLevel) {
        return apply(item.clone(), wi.weapon(), newLevel, wi.serial());
    }

    private void spoof(String id, String why) {
        if (plugin.configs().main().getBoolean("security.log-spoof-attempts", true) && spoofLogged.add(id + "|" + why)) {
            plugin.getLogger().warning("Rejected an item claiming to be legendary weapon '" + id + "': " + why + ".");
        }
    }

    /** Fallback icon material for menus when the model is unavailable. */
    public Material fallbackIcon() {
        return Material.BARRIER;
    }
}

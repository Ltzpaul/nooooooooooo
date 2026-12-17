package com.haven.legendary.gui;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Base class of every menu. The listener cancels ALL clicks/drags while a HavenMenu is the top inventory,
 * and every icon is tagged so stray icons can be purged. Menu icons never carry weapon/spawner identity.
 */
public abstract class HavenMenu implements InventoryHolder {
    protected final HavenLegendary plugin;
    protected final Player viewer;
    protected Inventory inv;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();

    protected HavenMenu(HavenLegendary plugin, Player viewer) {
        this.plugin = plugin;
        this.viewer = viewer;
    }

    protected abstract Component title();

    protected abstract int rows();

    protected abstract void build();

    @Override
    public Inventory getInventory() {
        return inv;
    }

    public void open() {
        inv = Bukkit.createInventory(this, rows() * 9, title());
        build();
        viewer.openInventory(inv);
    }

    public void handleClick(InventoryClickEvent e) {
        Consumer<InventoryClickEvent> c = actions.get(e.getRawSlot());
        if (c == null) return;
        String snd = plugin.configs().gui().getString("settings.click-sound", "ui.button.click");
        viewer.playSound(viewer.getLocation(), snd, SoundCategory.MASTER, 0.6f, 1.2f);
        c.accept(e);
    }

    protected ItemStack tag(ItemStack item) {
        ItemMeta m = item.getItemMeta();
        if (m != null) {
            m.getPersistentDataContainer().set(plugin.keys().guiItem, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(m);
        }
        return item;
    }

    protected void set(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        if (slot < 0 || slot >= inv.getSize()) return;
        inv.setItem(slot, tag(item));
        if (action != null) actions.put(slot, action);
    }

    protected ItemStack make(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.c(name));
        if (lore != null && !lore.isEmpty()) meta.lore(Text.lines(lore));
        it.setItemMeta(meta);
        return it;
    }

    protected Material material(String name, Material def) {
        Material m = name == null ? null : Material.matchMaterial(name.toUpperCase(Locale.ROOT));
        return m == null ? def : m;
    }

    /** Builds an icon from a gui.yml section {material,name,lore}. */
    protected ItemStack fromConfig(String path, String... kv) {
        ConfigurationSection s = plugin.configs().gui().getConfigurationSection(path);
        if (s == null) return make(Material.PAPER, "&c[missing gui path " + path + "]", null);
        return fromSection(s, kv);
    }

    protected ItemStack fromSection(ConfigurationSection s, String... kv) {
        List<String> lore = new ArrayList<>();
        for (String l : s.getStringList("lore")) lore.add(Text.replace(l, kv));
        return make(material(s.getString("material"), Material.PAPER), Text.replace(s.getString("name", " "), kv), lore);
    }

    protected ItemStack appendLore(ItemStack item, List<String> extra) {
        ItemMeta meta = item.getItemMeta();
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.addAll(Text.lines(extra));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    protected void fillBorder() {
        var g = plugin.configs().gui();
        Material border = material(g.getString("settings.border"), Material.GRAY_STAINED_GLASS_PANE);
        Material filler = material(g.getString("settings.filler"), Material.BLACK_STAINED_GLASS_PANE);
        int size = inv.getSize();
        for (int i = 0; i < size; i++) {
            boolean edge = i < 9 || i >= size - 9 || i % 9 == 0 || i % 9 == 8;
            inv.setItem(i, tag(make(edge ? border : filler, " ", null)));
        }
    }

    protected void backButton(int slot, Supplier<HavenMenu> target) {
        var s = plugin.configs().gui().getConfigurationSection("settings.back");
        set(slot, s == null ? make(Material.ARROW, "&cBack", null) : fromSection(s), e -> target.get().open());
    }

    protected void closeButton(int slot) {
        var s = plugin.configs().gui().getConfigurationSection("settings.close");
        set(slot, s == null ? make(Material.BARRIER, "&cClose", null) : fromSection(s), e -> viewer.closeInventory());
    }
}

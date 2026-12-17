package com.haven.legendary.listener;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.gui.HavenMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Makes menus read-only: every click/drag is cancelled, stray icons are purged. */
public final class MenuListener implements Listener {
    private final HavenLegendary plugin;

    public MenuListener(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof HavenMenu menu)) return;
        e.setCancelled(true); // covers shift-click, number keys, offhand swap, drop, double-click collect
        if (e.getClickedInventory() == e.getView().getTopInventory()) menu.handleClick(e);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof HavenMenu) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof HavenMenu && e.getPlayer() instanceof Player p) purge(p);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        purge(e.getPlayer());
    }

    /** Defence in depth: removes any menu icon that somehow reached a player inventory or cursor. */
    private void purge(Player p) {
        var inv = p.getInventory();
        ItemStack[] c = inv.getContents();
        for (int i = 0; i < c.length; i++) {
            if (isIcon(c[i])) inv.setItem(i, null);
        }
        if (isIcon(p.getItemOnCursor())) p.setItemOnCursor(null);
    }

    private boolean isIcon(ItemStack it) {
        return it != null && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(plugin.keys().guiItem, PersistentDataType.BYTE);
    }
}

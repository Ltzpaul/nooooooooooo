package com.haven.legendary.gui;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.spawner.MobTypes;
import com.haven.legendary.spawner.SpawnerStack;
import com.haven.legendary.util.Text;
import com.haven.legendary.weapon.WeaponInstance;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Lists the verified legendary items in the viewer's inventory (display copies only, nothing can be taken). */
public final class OwnedItemsMenu extends HavenMenu {
    public OwnedItemsMenu(HavenLegendary plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override protected Component title() { return Text.c(plugin.configs().gui().getString("my-items.title", "&8My Custom Items")); }

    @Override protected int rows() { return 6; }

    @Override
    protected void build() {
        fillBorder();
        int shown = 0;
        int[] slots = new int[28];
        int n = 0;
        for (int r = 1; r <= 4; r++) for (int c = 1; c <= 7; c++) slots[n++] = r * 9 + c;

        for (ItemStack it : viewer.getInventory().getContents()) {
            if (it == null || it.getType().isAir() || shown >= slots.length) continue;
            WeaponInstance wi = plugin.weaponItems().identify(it);
            if (wi != null) {
                ItemStack icon = plugin.weaponItems().createDisplay(wi.weapon(), wi.level());
                if (icon == null) icon = make(Material.BARRIER, wi.weapon().displayName(), List.of("&cModel unavailable"));
                String serial = wi.serial().length() > 8 ? wi.serial().substring(0, 8) : wi.serial();
                set(slots[shown++], appendLore(icon, List.of("", "&7Level: &f" + wi.level(), "&8Serial: " + serial)), null);
                continue;
            }
            SpawnerStack st = plugin.spawnerItems().read(it);
            if (st != null) {
                ItemStack icon = plugin.spawnerItems().createDisplay(st.type(), st.count());
                set(slots[shown++], appendLore(icon, List.of("", "&7Items in stack: &f" + it.getAmount(),
                        "&7Mob: &f" + Text.pretty(MobTypes.key(st.type())))), null);
            }
        }
        if (shown == 0) {
            set(22, make(Material.BARRIER, plugin.configs().gui().getString("my-items.empty", "&7Nothing here"), null), null);
        }
        backButton(49, () -> new MainMenu(plugin, viewer));
    }
}

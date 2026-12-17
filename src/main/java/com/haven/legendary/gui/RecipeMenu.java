package com.haven.legendary.gui;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import com.haven.legendary.weapon.LegendaryWeapon;
import com.haven.legendary.weapon.RecipeDefinition;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class RecipeMenu extends HavenMenu {
    private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    private final LegendaryWeapon w;

    public RecipeMenu(HavenLegendary plugin, Player viewer, LegendaryWeapon w) {
        super(plugin, viewer);
        this.w = w;
    }

    @Override
    protected Component title() {
        return Text.c(Text.replace(plugin.configs().gui().getString("recipe.title", "&8Recipe: {weapon}"),
                "{weapon}", Text.strip(w.displayName())));
    }

    @Override protected int rows() { return 5; }

    @Override
    protected void build() {
        fillBorder();
        RecipeDefinition rd = w.recipe();
        if (!rd.enabled()) {
            set(22, make(Material.BARRIER, plugin.configs().gui().getString("recipe.no-recipe", "&cNo recipe"), null), null);
        } else {
            for (int r = 0; r < 3; r++) {
                String row = r < rd.shape().size() ? rd.shape().get(r) : "";
                for (int c = 0; c < 3; c++) {
                    char ch = c < row.length() ? row.charAt(c) : ' ';
                    ItemStack icon = ch == ' ' ? null : ingredient(rd.ingredients().get(ch));
                    int slot = GRID[r * 3 + c];
                    if (icon == null) inv.setItem(slot, tag(make(Material.LIGHT_GRAY_STAINED_GLASS_PANE, " ", null)));
                    else set(slot, icon, null);
                }
            }
            set(23, make(Material.ARROW, "&7→", null), null);
            ItemStack out = plugin.weapons().unavailableReason(w) == null ? plugin.weaponItems().createDisplay(w, 1) : null;
            set(24, out != null ? out : make(Material.BARRIER, w.displayName(), List.of("&cUnavailable")), null);
        }
        backButton(40, () -> new WeaponListMenu(plugin, viewer, WeaponListMenu.Mode.CRAFTING, 0));
    }

    private ItemStack ingredient(String raw) {
        if (raw == null) return make(Material.BARRIER, "&cInvalid", null);
        Material m = Material.matchMaterial(raw.trim());
        if (m == null || !m.isItem()) return make(Material.BARRIER, "&cInvalid: " + raw, null);
        return make(m, "&f" + Text.pretty(m.name()), null);
    }
}

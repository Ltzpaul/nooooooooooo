package com.haven.legendary.gui;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import com.haven.legendary.weapon.LegendaryWeapon;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class WeaponListMenu extends HavenMenu {
    public enum Mode { WEAPONS, CRAFTING }

    private static final int PAGE_SIZE = 28;
    private final Mode mode;
    private final int page;

    public WeaponListMenu(HavenLegendary plugin, Player viewer, Mode mode, int page) {
        super(plugin, viewer);
        this.mode = mode;
        this.page = Math.max(0, page);
    }

    @Override
    protected Component title() {
        String key = mode == Mode.WEAPONS ? "weapon-list.title" : "weapon-list.crafting-title";
        return Text.c(plugin.configs().gui().getString(key, "&8Weapons"));
    }

    @Override protected int rows() { return 6; }

    @Override
    protected void build() {
        fillBorder();
        var g = plugin.configs().gui();
        List<LegendaryWeapon> all = new ArrayList<>(plugin.weapons().all());
        int maxPage = Math.max(0, (all.size() - 1) / PAGE_SIZE);
        int p = Math.min(page, maxPage);
        int from = p * PAGE_SIZE;
        int slotIdx = 0;
        for (int i = from; i < Math.min(all.size(), from + PAGE_SIZE); i++) {
            LegendaryWeapon w = all.get(i);
            int row = slotIdx / 7 + 1;
            int col = slotIdx % 7 + 1;
            slotIdx++;
            String reason = plugin.weapons().unavailableReason(w);
            ItemStack icon = reason == null ? plugin.weaponItems().createDisplay(w, 1) : null;
            if (icon == null) {
                Material bm = material(g.getString("weapon-list.unavailable-material"), Material.BARRIER);
                icon = make(bm, w.displayName(), List.of("&cUnavailable: &7" + (reason == null ? "unknown" : reason)));
            } else {
                String hintKey = mode == Mode.WEAPONS ? "weapon-list.click-hint-weapons" : "weapon-list.click-hint-crafting";
                icon = appendLore(icon, List.of("", g.getString(hintKey, "&eClick")));
            }
            final LegendaryWeapon weapon = w;
            set(row * 9 + col, icon, e -> {
                if (mode == Mode.WEAPONS) new WeaponDetailMenu(plugin, viewer, weapon).open();
                else new RecipeMenu(plugin, viewer, weapon).open();
            });
        }
        if (p > 0) set(45, fromSection(g.getConfigurationSection("settings.previous")),
                e -> new WeaponListMenu(plugin, viewer, mode, p - 1).open());
        if (p < maxPage) set(53, fromSection(g.getConfigurationSection("settings.next")),
                e -> new WeaponListMenu(plugin, viewer, mode, p + 1).open());
        backButton(49, () -> new MainMenu(plugin, viewer));
    }
}

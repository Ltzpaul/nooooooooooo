package com.haven.legendary.gui;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public final class MainMenu extends HavenMenu {
    public MainMenu(HavenLegendary plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override protected Component title() { return Text.c(plugin.configs().gui().getString("main.title", "&6Haven Legendary")); }

    @Override protected int rows() { return Math.max(3, Math.min(6, plugin.configs().gui().getInt("main.rows", 5))); }

    @Override
    protected void build() {
        fillBorder();
        ConfigurationSection b = plugin.configs().gui().getConfigurationSection("main.buttons");
        if (b == null) return;
        put(b, "weapons", () -> new WeaponListMenu(plugin, viewer, WeaponListMenu.Mode.WEAPONS, 0).open());
        put(b, "crafting", () -> new WeaponListMenu(plugin, viewer, WeaponListMenu.Mode.CRAFTING, 0).open());
        put(b, "weapon-info", () -> new InfoMenu(plugin, viewer).open());
        put(b, "spawner-info", () -> new SpawnerInfoMenu(plugin, viewer, null).open());
        put(b, "my-items", () -> new OwnedItemsMenu(plugin, viewer).open());
        closeButton(rows() * 9 - 5);
    }

    private void put(ConfigurationSection buttons, String key, Runnable action) {
        ConfigurationSection s = buttons.getConfigurationSection(key);
        if (s == null) return;
        set(s.getInt("slot", 0), fromSection(s), e -> action.run());
    }
}

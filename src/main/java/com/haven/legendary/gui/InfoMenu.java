package com.haven.legendary.gui;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public final class InfoMenu extends HavenMenu {
    public InfoMenu(HavenLegendary plugin, Player viewer) {
        super(plugin, viewer);
    }

    @Override protected Component title() { return Text.c(plugin.configs().gui().getString("weapon-info.title", "&8Weapon Information")); }

    @Override protected int rows() { return 4; }

    @Override
    protected void build() {
        fillBorder();
        set(10, fromConfig("weapon-info.rarities"), null);
        set(12, fromConfig("weapon-info.cooldowns"), null);
        set(14, fromConfig("weapon-info.upgrades"), null);
        set(16, fromConfig("weapon-info.security"), null);
        backButton(31, () -> new MainMenu(plugin, viewer));
    }
}

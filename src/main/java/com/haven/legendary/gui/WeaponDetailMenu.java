package com.haven.legendary.gui;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import com.haven.legendary.weapon.LegendaryWeapon;
import com.haven.legendary.weapon.UpgradeSettings;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class WeaponDetailMenu extends HavenMenu {
    private final LegendaryWeapon w;

    public WeaponDetailMenu(HavenLegendary plugin, Player viewer, LegendaryWeapon w) {
        super(plugin, viewer);
        this.w = w;
    }

    @Override
    protected Component title() {
        return Text.c(Text.replace(plugin.configs().gui().getString("weapon-detail.title", "&8{weapon}"),
                "{weapon}", Text.strip(w.displayName())));
    }

    @Override protected int rows() { return 5; }

    @Override
    protected void build() {
        fillBorder();
        String reason = plugin.weapons().unavailableReason(w);
        ItemStack display = reason == null ? plugin.weaponItems().createDisplay(w, 1) : null;
        if (display == null) {
            display = make(Material.BARRIER, w.displayName(), List.of("&cUnavailable: &7" + (reason == null ? "unknown" : reason)));
        }
        set(13, display, null);

        UpgradeSettings up = plugin.weapons().upgrades();
        String[] kv = {
                "{damage}", Text.decimal(w.ability().damage()),
                "{melee}", Text.decimal(w.meleeMultiplier()),
                "{cooldown}", Text.decimal(w.ability().cooldownSeconds()),
                "{ability}", w.ability().name()
        };
        set(20, fromConfig("weapon-detail.damage", kv), null);

        ItemStack ability = fromConfig("weapon-detail.ability", kv);
        List<String> lore = new ArrayList<>(w.ability().description());
        for (int i = 0; i < lore.size(); i++) {
            lore.set(i, Text.replace(lore.get(i), "{range}", Text.decimal(w.ability().range()),
                    "{max_targets}", String.valueOf(w.ability().maxTargets())));
        }
        set(21, appendLore(ability, lore), null);
        set(22, fromConfig("weapon-detail.cooldown", kv), null);
        set(23, fromConfig("weapon-detail.recipe"), e -> new RecipeMenu(plugin, viewer, w).open());

        var g = plugin.configs().gui();
        String loreKey = up.enabled() ? "weapon-detail.upgrade.lore-enabled" : "weapon-detail.upgrade.lore-disabled";
        List<String> upLore = new ArrayList<>();
        for (String l : g.getStringList(loreKey)) {
            upLore.add(Text.replace(l, "{max}", String.valueOf(up.effectiveMax()),
                    "{dmg}", Text.decimal(up.damageBonusPerLevel() * 100.0),
                    "{cd}", Text.decimal(up.cooldownReductionPerLevel() * 100.0)));
        }
        set(24, make(material(g.getString("weapon-detail.upgrade.material"), Material.ANVIL),
                g.getString("weapon-detail.upgrade.name", "&dUpgrades"), upLore), null);
        backButton(40, () -> new WeaponListMenu(plugin, viewer, WeaponListMenu.Mode.WEAPONS, 0));
    }
}

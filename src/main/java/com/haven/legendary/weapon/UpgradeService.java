package com.haven.legendary.weapon;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;

/** Upgrade framework: raises the (signed) weapon level for configured material costs. */
public final class UpgradeService {
    private final HavenLegendary plugin;

    public UpgradeService(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    public void upgradeHeld(Player p) {
        UpgradeSettings up = plugin.weapons().upgrades();
        if (!up.enabled()) {
            plugin.messages().send(p, "upgrade-disabled");
            return;
        }
        ItemStack hand = p.getInventory().getItemInMainHand();
        WeaponInstance wi = plugin.weaponItems().identify(hand);
        if (wi == null) {
            plugin.messages().send(p, "upgrade-hold");
            return;
        }
        int next = wi.level() + 1;
        if (next > up.effectiveMax()) {
            plugin.messages().send(p, "upgrade-max");
            return;
        }
        PlayerInventory inv = p.getInventory();
        List<UpgradeSettings.Cost> costs = up.costsFor(next);
        List<String> missing = new ArrayList<>();
        for (UpgradeSettings.Cost c : costs) {
            int have = count(inv, c.material());
            if (have < c.amount()) missing.add((c.amount() - have) + "x " + Text.pretty(c.material().name()));
        }
        if (!missing.isEmpty()) {
            plugin.messages().send(p, "upgrade-missing", "{level}", String.valueOf(next), "{missing}", String.join(", ", missing));
            return;
        }
        for (UpgradeSettings.Cost c : costs) remove(inv, c.material(), c.amount());
        ItemStack upgraded = plugin.weaponItems().withLevel(hand, wi, next);
        inv.setItemInMainHand(upgraded);
        plugin.messages().send(p, "upgrade-success",
                "{weapon}", wi.weapon().displayName(), "{level}", String.valueOf(next));
    }

    /** Counts plain items only (no custom meta) so special/legendary items are never consumed as currency. */
    private int count(PlayerInventory inv, Material m) {
        int n = 0;
        for (ItemStack it : inv.getStorageContents()) {
            if (it != null && it.getType() == m && !it.hasItemMeta()) n += it.getAmount();
        }
        return n;
    }

    private void remove(PlayerInventory inv, Material m, int amount) {
        int left = amount;
        ItemStack[] contents = inv.getStorageContents();
        for (int i = 0; i < contents.length && left > 0; i++) {
            ItemStack it = contents[i];
            if (it == null || it.getType() != m || it.hasItemMeta()) continue;
            int take = Math.min(left, it.getAmount());
            left -= take;
            if (it.getAmount() - take <= 0) inv.setItem(i, null);
            else {
                it.setAmount(it.getAmount() - take);
                inv.setItem(i, it);
            }
        }
    }
}

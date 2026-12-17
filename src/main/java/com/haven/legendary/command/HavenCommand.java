package com.haven.legendary.command;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.gui.MainMenu;
import com.haven.legendary.gui.SpawnerInfoMenu;
import com.haven.legendary.gui.WeaponListMenu;
import com.haven.legendary.spawner.MobTypes;
import com.haven.legendary.spawner.SpawnerStack;
import com.haven.legendary.util.Text;
import com.haven.legendary.weapon.LegendaryWeapon;
import com.haven.legendary.weapon.WeaponInstance;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HavenCommand implements CommandExecutor, TabCompleter {
    private static final List<String> SUBS = List.of("help", "menu", "weapons", "upgrade", "give", "spawner", "reload", "inspect", "debug");
    private static final List<String> ADMIN_SUBS = List.of("give", "spawner", "reload", "inspect", "debug");

    private final HavenLegendary plugin;

    public HavenCommand(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        String sub = a.length == 0 ? "menu" : a[0].toLowerCase(Locale.ROOT);
        if (ADMIN_SUBS.contains(sub) && !s.hasPermission("havenlegendary.admin")) {
            plugin.messages().send(s, "no-permission");
            return true;
        }
        switch (sub) {
            case "help" -> plugin.messages().sendList(s, "help", "{version}", plugin.getPluginMeta().getVersion());
            case "menu" -> menu(s, false);
            case "weapons" -> menu(s, true);
            case "upgrade" -> {
                if (!(s instanceof Player p)) { plugin.messages().send(s, "player-only"); return true; }
                if (!p.hasPermission("havenlegendary.use")) { plugin.messages().send(s, "no-permission"); return true; }
                plugin.upgrades().upgradeHeld(p);
            }
            case "give" -> give(s, a);
            case "spawner" -> spawner(s, a);
            case "reload" -> {
                boolean ok = plugin.reloadAll();
                if (ok) plugin.messages().send(s, "reload-success",
                        "{weapons}", String.valueOf(plugin.weapons().all().size()),
                        "{recipes}", String.valueOf(plugin.recipes().count()));
                else plugin.messages().send(s, "reload-failed");
            }
            case "inspect" -> inspect(s);
            case "debug" -> debug(s);
            default -> plugin.messages().send(s, "unknown-subcommand");
        }
        return true;
    }

    private void menu(CommandSender s, boolean weapons) {
        if (!(s instanceof Player p)) { plugin.messages().send(s, "player-only"); return; }
        if (!p.hasPermission("havenlegendary.menu")) { plugin.messages().send(s, "no-permission"); return; }
        if (weapons) new WeaponListMenu(plugin, p, WeaponListMenu.Mode.WEAPONS, 0).open();
        else new MainMenu(plugin, p).open();
    }

    private void give(CommandSender s, String[] a) {
        if (a.length < 3) { plugin.messages().send(s, "unknown-subcommand"); return; }
        Player target = Bukkit.getPlayerExact(a[1]);
        if (target == null) { plugin.messages().send(s, "player-not-found", "{player}", a[1]); return; }
        LegendaryWeapon w = plugin.weapons().get(a[2]);
        if (w == null) {
            plugin.messages().send(s, "weapon-unknown", "{weapon}", a[2], "{list}", String.join(", ", plugin.weapons().ids()));
            return;
        }
        ItemStack item = plugin.weaponItems().create(w, 1);
        if (item == null) {
            plugin.messages().send(s, "weapon-unavailable", "{weapon}", w.id(), "{reason}", String.valueOf(plugin.weapons().unavailableReason(w)));
            return;
        }
        giveItem(target, item);
        plugin.messages().send(s, "give-success", "{weapon}", w.displayName(), "{player}", target.getName());
        plugin.messages().send(target, "give-received", "{weapon}", w.displayName());
    }

    private void spawner(CommandSender s, String[] a) {
        if (a.length < 3) { plugin.messages().send(s, "unknown-subcommand"); return; }
        Player target = Bukkit.getPlayerExact(a[1]);
        if (target == null) { plugin.messages().send(s, "player-not-found", "{player}", a[1]); return; }
        EntityType type = MobTypes.parse(a[2]);
        if (type == null) { plugin.messages().send(s, "mob-unknown", "{mob}", a[2]); return; }
        long max = Math.max(1L, plugin.configs().main().getLong("commands.max-give-amount", 1_000_000_000L));
        long amount = 1L;
        if (a.length >= 4) {
            try {
                amount = Long.parseLong(a[3]);
            } catch (NumberFormatException e) {
                amount = -1L;
            }
            if (amount < 1 || amount > max) {
                plugin.messages().send(s, "amount-invalid", "{max}", Text.number(max));
                return;
            }
        }
        giveItem(target, plugin.spawnerItems().create(type, amount));
        String mob = Text.pretty(MobTypes.key(type));
        plugin.messages().send(s, "spawner-given", "{player}", target.getName(), "{mob}", mob, "{count}", Text.number(amount));
        plugin.messages().send(target, "spawner-received", "{mob}", mob, "{count}", Text.number(amount));
    }

    private void giveItem(Player p, ItemStack item) {
        for (ItemStack left : p.getInventory().addItem(item).values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), left);
        }
    }

    private void inspect(CommandSender s) {
        if (!(s instanceof Player p)) { plugin.messages().send(s, "player-only"); return; }
        ItemStack hand = p.getInventory().getItemInMainHand();
        WeaponInstance wi = plugin.weaponItems().identify(hand);
        if (wi != null) {
            plugin.messages().sendList(p, "inspect-weapon", "{weapon}", wi.weapon().displayName(), "{id}", wi.weapon().id(),
                    "{level}", String.valueOf(wi.level()), "{valid}", "&aVALID", "{serial}", wi.serial());
            return;
        }
        if (plugin.weaponItems().claimsToBeWeapon(hand) || plugin.spawnerItems().claimsToBeStack(hand)
                && plugin.spawnerItems().read(hand) == null) {
            plugin.messages().send(p, "inspect-invalid");
            return;
        }
        SpawnerStack held = plugin.spawnerItems().read(hand);
        if (held != null) {
            plugin.messages().send(p, "inspect-spawner-item", "{mob}", Text.pretty(MobTypes.key(held.type())),
                    "{count}", Text.number(held.count()), "{valid}", "&aVALID");
            new SpawnerInfoMenu(plugin, p, held).open();
            return;
        }
        Block target = p.getTargetBlockExact(6);
        if (target != null && target.getType() == Material.SPAWNER) {
            SpawnerStack st = plugin.spawnerService().read(target);
            if (st != null) {
                plugin.messages().send(p, "inspect-spawner-block", "{mob}", Text.pretty(MobTypes.key(st.type())),
                        "{count}", Text.number(st.count()));
                new SpawnerInfoMenu(plugin, p, st).open();
                return;
            }
        }
        plugin.messages().send(p, "inspect-nothing");
    }

    private void debug(CommandSender s) {
        if (s instanceof Player p) {
            boolean on = !plugin.isDebug(p.getUniqueId());
            plugin.setDebug(p.getUniqueId(), on);
            plugin.messages().send(s, on ? "debug-on" : "debug-off");
        }
        long unavailable = plugin.weapons().all().stream().filter(w -> plugin.weapons().unavailableReason(w) != null).count();
        plugin.messages().sendList(s, "debug-status",
                "{pack}", "item_model + resource pack",
                "{weapons}", String.valueOf(plugin.weapons().all().size()),
                "{unavailable}", String.valueOf(unavailable),
                "{recipes}", String.valueOf(plugin.recipes().count()),
                "{mode}", plugin.spawnerConfig().stackMode.name(),
                "{stacking}", String.valueOf(plugin.spawnerConfig().stackingEnabled));
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            for (String sub : SUBS) {
                if (ADMIN_SUBS.contains(sub) && !s.hasPermission("havenlegendary.admin")) continue;
                out.add(sub);
            }
        } else if (s.hasPermission("havenlegendary.admin")) {
            String sub = a[0].toLowerCase(Locale.ROOT);
            if ((sub.equals("give") || sub.equals("spawner")) && a.length == 2) {
                for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            } else if (sub.equals("give") && a.length == 3) {
                out.addAll(plugin.weapons().ids());
            } else if (sub.equals("spawner") && a.length == 3) {
                out.addAll(MobTypes.allKeys());
            } else if (sub.equals("spawner") && a.length == 4) {
                out.addAll(List.of("1", "10", "100", "1000"));
            }
        }
        String prefix = a.length == 0 ? "" : a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(prefix));
        return out;
    }
}

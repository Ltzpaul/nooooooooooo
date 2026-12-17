package com.haven.legendary.listener;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import com.haven.legendary.weapon.DamageUtil;
import com.haven.legendary.weapon.WeaponInstance;
import org.bukkit.Keyed;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import com.haven.legendary.weapon.MeleeBurst;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class WeaponListener implements Listener {
    private final HavenLegendary plugin;

    public WeaponListener(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        if (e.useItemInHand() == Event.Result.DENY) return;
        ItemStack item = e.getItem();
        if (item == null || item.getType().isAir()) return;
        Player p = e.getPlayer();
        WeaponInstance wi = plugin.weaponItems().identify(item);
        if (wi == null) {
            if (plugin.weaponItems().claimsToBeWeapon(item)) plugin.messages().actionBar(p, "ability-invalid-item");
            return;
        }
        Block b = e.getClickedBlock();
        if (b != null && !p.isSneaking() && b.getType().isInteractable()) return; // let chests/doors work
        plugin.abilities().tryCast(p, wi);
    }

    /** Melee damage scaling (weapon multiplier x upgrade level). Ability hits are excluded to avoid double scaling. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMelee(EntityDamageByEntityEvent e) {
        if (DamageUtil.abilityActive()) return;
        if (e.getCause() != DamageCause.ENTITY_ATTACK) return;
        if (!(e.getDamager() instanceof Player p)) return;
        WeaponInstance wi = plugin.weaponItems().identify(p.getInventory().getItemInMainHand());
        if (wi == null) return;
        double m = wi.weapon().meleeMultiplier() * plugin.weapons().upgrades().damageScale(wi.level());
        if (Math.abs(m - 1.0) > 1.0E-9) e.setDamage(e.getDamage() * m);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFeedback(EntityDamageByEntityEvent e) {
        if (!plugin.configs().main().getBoolean("feedback.damage-actionbar", true)) return;
        if (!(e.getDamager() instanceof Player p)) return;
        if (!DamageUtil.abilityActive() && plugin.weaponItems().identify(p.getInventory().getItemInMainHand()) == null) return;
        if (e.getFinalDamage() <= 0) return;
        plugin.messages().actionBar(p, "damage-feedback", "{damage}", Text.decimal(e.getFinalDamage()));
    }

    /** Wind-burst passive (e.g. Wrathbone Hammer): runs only for hits that were really applied (MONITOR). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBurst(EntityDamageByEntityEvent e) {
        if (DamageUtil.abilityActive() || e.getCause() != DamageCause.ENTITY_ATTACK) return;
        if (!(e.getDamager() instanceof Player p) || !(e.getEntity() instanceof LivingEntity victim)) return;
        WeaponInstance wi = plugin.weaponItems().identify(p.getInventory().getItemInMainHand());
        if (wi == null) return;
        MeleeBurst b = wi.weapon().burst();
        if (!b.enabled() || !DamageUtil.canHarm(p, victim)) return;
        String key = "burst_" + wi.weapon().id();
        if (plugin.cooldowns().remainingMs(p, key, b.cooldownMs()) > 0) return;
        plugin.cooldowns().start(p, key, b.cooldownMs());

        boolean bounce = b.attackerBounce() > 0 && p.getFallDistance() >= b.minFallDistance();
        // velocity is applied next tick, otherwise vanilla knockback of this very hit overwrites it
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (victim.isValid()) victim.setVelocity(victim.getVelocity().setY(b.targetLaunch()));
            int n = 0;
            for (var en : victim.getNearbyEntities(b.radius(), b.radius(), b.radius())) {
                if (n >= b.maxTargets()) break;
                if (en instanceof LivingEntity le && !le.equals(victim) && DamageUtil.canHarm(p, le)) {
                    le.setVelocity(le.getVelocity().setY(b.nearbyLaunch()));
                    n++;
                }
            }
            if (bounce && p.isOnline()) {
                p.setVelocity(p.getVelocity().setY(b.attackerBounce()));
                p.setFallDistance(0f);
            }
        });
        plugin.effects().play(b.effects(), victim.getLocation().add(0, 0.2, 0));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKill(EntityDeathEvent e) {
        String mode = plugin.configs().main().getString("feedback.kill-notification", "ACTIONBAR");
        if ("OFF".equalsIgnoreCase(mode)) return;
        Player killer = e.getEntity().getKiller();
        if (killer == null) return;
        WeaponInstance wi = plugin.weaponItems().identify(killer.getInventory().getItemInMainHand());
        if (wi == null) return;
        String victim = e.getEntity() instanceof Player vp ? vp.getName()
                : Text.pretty(e.getEntity().getType().getKey().getKey());
        if ("CHAT".equalsIgnoreCase(mode)) {
            plugin.messages().send(killer, "kill-notification", "{victim}", victim, "{weapon}", wi.weapon().displayName());
        } else {
            plugin.messages().actionBar(killer, "kill-notification", "{victim}", victim, "{weapon}", wi.weapon().displayName());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent e) {
        if (!(e.getRecipe() instanceof Keyed k) || !plugin.recipes().isOurs(k.getKey())) return;
        if (!e.getWhoClicked().hasPermission("havenlegendary.use")) {
            e.setCancelled(true);
            plugin.messages().send(e.getWhoClicked(), "no-permission");
        }
    }
}

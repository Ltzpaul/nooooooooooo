package com.haven.legendary.listener;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.spawner.MobTypes;
import com.haven.legendary.spawner.SpawnerConfig;
import com.haven.legendary.spawner.SpawnerStack;
import com.haven.legendary.util.StackMath;
import com.haven.legendary.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;

public final class SpawnerListener implements Listener {
    private final HavenLegendary plugin;
    /** True while we fire our own synthetic BlockPlaceEvent (protection check) so our handlers ignore it. */
    private boolean suppressPlace = false;

    public SpawnerListener(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    private SpawnerConfig cfg() { return plugin.spawnerConfig(); }

    // ------------------------------------------------------------------ placing

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlaceCheck(BlockPlaceEvent e) {
        if (suppressPlace || e.getBlockPlaced().getType() != Material.SPAWNER) return;
        ItemStack inHand = e.getItemInHand();
        if (plugin.spawnerItems().read(inHand) != null) return;
        if (plugin.spawnerItems().claimsToBeStack(inHand)) { // carries Haven data but signature is wrong
            e.setCancelled(true);
            plugin.messages().send(e.getPlayer(), "ability-invalid-item");
            return;
        }
        if (!cfg().allowVanillaItems) {
            e.setCancelled(true);
            plugin.messages().send(e.getPlayer(), "vanilla-spawner-blocked");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaceApply(BlockPlaceEvent e) {
        if (suppressPlace) return;
        Block b = e.getBlockPlaced();
        if (b.getType() != Material.SPAWNER) return;
        ItemStack inHand = e.getItemInHand();
        EntityType type;
        long count;
        SpawnerStack st = plugin.spawnerItems().read(inHand);
        if (st != null) {
            type = st.type();
            count = st.count();
        } else {
            type = plugin.spawnerItems().vanillaType(inHand);
            count = 1L;
            if (type == null) return;
        }
        final EntityType t = type;
        final long c = count;
        plugin.spawnerService().write(b, t, c, true);
        plugin.holograms().update(b);
        // Vanilla may still apply the item's block-entity data after this event: re-assert on the next tick.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (b.getType() == Material.SPAWNER) {
                plugin.spawnerService().write(b, t, c, true);
                plugin.holograms().update(b);
            }
        });
    }

    // ------------------------------------------------------------------ stacking / egg protection

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block b = e.getClickedBlock();
        if (b == null || b.getType() != Material.SPAWNER) return;
        ItemStack item = e.getItem();
        if (item == null || item.getType().isAir()) return;
        Player p = e.getPlayer();

        if (item.getType().name().endsWith("_SPAWN_EGG") && cfg().blockSpawnEggChanges) {
            e.setCancelled(true);
            plugin.messages().send(p, "spawn-egg-blocked");
            return;
        }
        if (item.getType() != Material.SPAWNER) return;
        if (!cfg().stackingEnabled) return;
        if (e.useInteractedBlock() == Event.Result.DENY) return; // a protection plugin already said no
        if (p.isSneaking() && cfg().sneakPlaces) return;           // normal block placement

        SpawnerStack held = plugin.spawnerItems().read(item);
        if (held == null) return; // vanilla/forged item: never merges
        e.setCancelled(true);

        if (!p.hasPermission("havenlegendary.use")) {
            plugin.messages().send(p, "stack-permission");
            return;
        }
        if (p.getGameMode() == GameMode.CREATIVE && !cfg().allowInCreative) {
            plugin.messages().send(p, "stack-creative");
            return;
        }
        SpawnerStack cur = plugin.spawnerService().read(b);
        if (cur == null) {
            plugin.messages().send(p, "stack-no-type");
            return;
        }
        if (cur.type() != held.type()) {
            plugin.messages().send(p, "stack-mismatch",
                    "{stack}", Text.pretty(MobTypes.key(cur.type())), "{item}", Text.pretty(MobTypes.key(held.type())));
            return;
        }
        if (cfg().checkBuildPermission && !buildAllowed(p, b, item)) {
            plugin.messages().send(p, "stack-denied");
            return;
        }
        // re-read the hand: never trust the event's item reference
        ItemStack hand = p.getInventory().getItemInMainHand();
        SpawnerStack now = plugin.spawnerItems().read(hand);
        if (now == null || !now.equals(held)) return;
        int consume = cfg().consumeWholeHand ? hand.getAmount() : 1;
        long total;
        try {
            long amount = StackMath.multiplyExact(held.count(), consume);
            total = plugin.spawnerService().add(b, amount);
            // block updated successfully -> now remove the items (same tick, nothing can interleave)
            if (hand.getAmount() <= consume) {
                p.getInventory().setItemInMainHand(null);
            } else {
                hand.setAmount(hand.getAmount() - consume);
                p.getInventory().setItemInMainHand(hand);
            }
            plugin.messages().send(p, "stack-added", "{added}", Text.number(amount), "{total}", Text.number(total),
                    "{mob}", Text.pretty(MobTypes.key(cur.type())));
        } catch (ArithmeticException ex) {
            plugin.messages().send(p, "stack-overflow");
            return;
        }
        plugin.holograms().update(b);
        plugin.effects().play(cfg().stackEffects, b.getLocation().add(0.5, 0.8, 0.5));
    }

    private boolean buildAllowed(Player p, Block b, ItemStack item) {
        suppressPlace = true;
        try {
            BlockPlaceEvent ev = new BlockPlaceEvent(b, b.getState(), b, item, p, true, EquipmentSlot.HAND);
            Bukkit.getPluginManager().callEvent(ev);
            return !ev.isCancelled() && ev.canBuild();
        } finally {
            suppressPlace = false;
        }
    }

    // ------------------------------------------------------------------ breaking

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreakCheck(BlockBreakEvent e) {
        if (e.getBlock().getType() != Material.SPAWNER || !cfg().requireSilkTouch) return;
        Player p = e.getPlayer();
        if (p.getGameMode() == GameMode.CREATIVE) return;
        if (p.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.SILK_TOUCH) <= 0) {
            e.setCancelled(true);
            plugin.messages().send(p, "silk-required");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreakDrop(BlockBreakEvent e) {
        Block b = e.getBlock();
        if (b.getType() != Material.SPAWNER) return;
        SpawnerStack st = plugin.spawnerService().read(b);
        if (st == null) return;
        e.setDropItems(false);
        e.setExpToDrop(0);
        Player p = e.getPlayer();
        boolean creativeNoDrop = p.getGameMode() == GameMode.CREATIVE && !cfg().creativeDrops;
        Location loc = b.getLocation().add(0.5, 0.5, 0.5);
        // Deliver one tick later and ONLY if the block is really gone: synthetic BlockBreakEvents fired by
        // other plugins (without an actual break) can therefore never duplicate the spawner.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (b.getType() == Material.SPAWNER) return;
            plugin.holograms().remove(b);
            if (creativeNoDrop) return;
            ItemStack drop = plugin.spawnerItems().create(st.type(), st.count());
            if (cfg().dropToInventory && p.isOnline()) {
                for (ItemStack left : p.getInventory().addItem(drop).values()) loc.getWorld().dropItemNaturally(loc, left);
            } else {
                loc.getWorld().dropItemNaturally(loc, drop);
            }
            plugin.effects().play(cfg().breakEffects, loc);
        });
    }

    // ------------------------------------------------------------------ explosions, pistons, entities

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent e) {
        handleExplosion(e.blockList());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        handleExplosion(e.blockList());
    }

    private void handleExplosion(List<Block> blocks) {
        String mode = cfg().explosionMode;
        if ("VANILLA".equals(mode)) return;
        Iterator<Block> it = blocks.iterator();
        while (it.hasNext()) {
            Block b = it.next();
            if (b.getType() != Material.SPAWNER) continue;
            it.remove(); // never lost to the blast
            if ("DROP".equals(mode)) {
                SpawnerStack st = plugin.spawnerService().read(b);
                if (st == null) continue;
                Location loc = b.getLocation().add(0.5, 0.5, 0.5);
                plugin.holograms().remove(b);
                b.setType(Material.AIR, false);
                loc.getWorld().dropItemNaturally(loc, plugin.spawnerItems().create(st.type(), st.count()));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent e) {
        if (cfg().blockPistons && containsSpawner(e.getBlocks())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent e) {
        if (cfg().blockPistons && containsSpawner(e.getBlocks())) e.setCancelled(true);
    }

    private boolean containsSpawner(List<Block> blocks) {
        for (Block b : blocks) if (b.getType() == Material.SPAWNER) return true;
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent e) {
        if (cfg().protectEntityChange && e.getBlock().getType() == Material.SPAWNER) e.setCancelled(true);
    }

    // ------------------------------------------------------------------ spawning control

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawnerSpawn(SpawnerSpawnEvent e) {
        CreatureSpawner sp = e.getSpawner();
        if (sp == null || !cfg().areaCapEnabled) return;
        double r = cfg().areaRadius;
        EntityType type = e.getEntityType();
        Location center = sp.getLocation().add(0.5, 0.5, 0.5);
        int active = center.getWorld().getNearbyEntities(center, r, r, r, en -> en.getType() == type
                && en != e.getEntity()).size();
        if (active >= cfg().areaMaxMobs) e.setCancelled(true);
    }

    // ------------------------------------------------------------------ chunk load

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent e) {
        SpawnerConfig c = cfg();
        if (!c.applyToExisting && !c.hologramEnabled) return;
        Chunk chunk = e.getChunk();
        Collection<BlockState> tiles = chunk.getTileEntities(b -> b.getType() == Material.SPAWNER, false);
        if (tiles.isEmpty()) return;
        List<Block> blocks = new ArrayList<>();
        for (BlockState bs : tiles) blocks.add(bs.getBlock());
        if (c.applyToExisting) for (Block b : blocks) plugin.spawnerService().ensureNerfed(b);
        if (c.hologramEnabled) {
            // spawning entities is deferred: not allowed while the chunk is still being loaded
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!chunk.isLoaded()) return;
                for (Block b : blocks) plugin.holograms().update(b);
            });
        }
    }
}

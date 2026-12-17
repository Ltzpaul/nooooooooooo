package com.haven.legendary;

import com.haven.legendary.command.HavenCommand;
import com.haven.legendary.config.ConfigManager;
import com.haven.legendary.config.Messages;
import com.haven.legendary.gui.HavenMenu;
import com.haven.legendary.listener.MenuListener;
import com.haven.legendary.listener.MobDropListener;
import com.haven.legendary.listener.PlayerListener;
import com.haven.legendary.listener.SpawnerListener;
import com.haven.legendary.listener.WeaponListener;
import com.haven.legendary.spawner.HologramManager;
import com.haven.legendary.spawner.MobDropService;
import com.haven.legendary.spawner.SpawnerConfig;
import com.haven.legendary.spawner.SpawnerItemFactory;
import com.haven.legendary.spawner.SpawnerService;
import com.haven.legendary.util.EffectService;
import com.haven.legendary.util.ItemSigner;
import com.haven.legendary.util.Keys;
import com.haven.legendary.weapon.AbilityService;
import com.haven.legendary.weapon.CooldownManager;
import com.haven.legendary.weapon.UpgradeService;
import com.haven.legendary.weapon.WeaponItemFactory;
import com.haven.legendary.weapon.WeaponRegistry;
import com.haven.legendary.weapon.recipe.WeaponRecipeManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/** HAVEN LEGENDARY 1.0.0-BETA - entry point and service locator. */
public final class HavenLegendary extends JavaPlugin {
    private ConfigManager configs;
    private Messages messages;
    private Keys keys;
    private ItemSigner signer;
    private EffectService effects;
    private WeaponRegistry weapons;
    private WeaponItemFactory weaponItems;
    private WeaponRecipeManager recipes;
    private CooldownManager cooldowns;
    private AbilityService abilities;
    private UpgradeService upgrades;
    private SpawnerConfig spawnerConfig;
    private SpawnerItemFactory spawnerItems;
    private SpawnerService spawnerService;
    private HologramManager holograms;
    private MobDropService mobDrops;
    private final Set<UUID> debugViewers = new HashSet<>();

    @Override
    public void onEnable() {
        configs = new ConfigManager(this);
        configs.load();
        keys = new Keys(this);
        messages = new Messages(this);
        try {
            signer = new ItemSigner(getDataFolder(), getLogger());
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "Cannot initialise the signing key - disabling plugin.", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        effects = new EffectService(this);
        cooldowns = new CooldownManager(this);
        weapons = new WeaponRegistry(this);
        weaponItems = new WeaponItemFactory(this);
        recipes = new WeaponRecipeManager(this);
        abilities = new AbilityService(this);
        upgrades = new UpgradeService(this);
        spawnerConfig = new SpawnerConfig(this);
        spawnerItems = new SpawnerItemFactory(this);
        spawnerService = new SpawnerService(this);
        holograms = new HologramManager(this);
        mobDrops = new MobDropService(this);

        weapons.load();
        spawnerConfig.load();

        var pm = getServer().getPluginManager();
        pm.registerEvents(new WeaponListener(this), this);
        pm.registerEvents(new SpawnerListener(this), this);
        pm.registerEvents(new MobDropListener(this), this);
        pm.registerEvents(new MenuListener(this), this);
        pm.registerEvents(new PlayerListener(this), this);

        PluginCommand cmd = getCommand("havenlegendary");
        if (cmd != null) {
            HavenCommand handler = new HavenCommand(this);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }
        weapons.revalidate();
        recipes.registerAll();
        getLogger().info("HavenLegendary " + getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        closeMenus();
        if (recipes != null) recipes.unregisterAll();
    }

    /** @return true if all YAML files parsed. */
    public boolean reloadAll() {
        boolean ok = configs.load();
        effects.reset();
        weapons.load();
        spawnerConfig.load();
        mobDrops.clearAll();
        closeMenus();
        weapons.revalidate();
        recipes.registerAll();
        return ok;
    }

    private void closeMenus() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof HavenMenu) p.closeInventory();
        }
    }

    public boolean isDebug(UUID id) { return debugViewers.contains(id); }

    public void setDebug(UUID id, boolean on) {
        if (on) debugViewers.add(id); else debugViewers.remove(id);
    }

    public ConfigManager configs() { return configs; }
    public Messages messages() { return messages; }
    public Keys keys() { return keys; }
    public ItemSigner signer() { return signer; }
    public EffectService effects() { return effects; }
    public WeaponRegistry weapons() { return weapons; }
    public WeaponItemFactory weaponItems() { return weaponItems; }
    public WeaponRecipeManager recipes() { return recipes; }
    public CooldownManager cooldowns() { return cooldowns; }
    public AbilityService abilities() { return abilities; }
    public UpgradeService upgrades() { return upgrades; }
    public SpawnerConfig spawnerConfig() { return spawnerConfig; }
    public SpawnerItemFactory spawnerItems() { return spawnerItems; }
    public SpawnerService spawnerService() { return spawnerService; }
    public HologramManager holograms() { return holograms; }
    public MobDropService mobDrops() { return mobDrops; }
}

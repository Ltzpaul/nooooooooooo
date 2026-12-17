package com.haven.legendary.spawner;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.EffectService.EffectSet;
import com.haven.legendary.util.StackMath;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Typed snapshot of spawners.yml. Rebuilt on every reload. */
public final class SpawnerConfig {
    private final HavenLegendary plugin;

    // drop
    public boolean dropEnabled;
    public boolean playerKillOnly;
    public double defaultChance;
    public boolean useDefaultForUnlisted;
    public double maxChance;
    public double lootingBonus;
    public boolean giveDirectly;
    public Set<String> dropDisabledWorlds = new HashSet<>();
    public boolean excludeSpawnerMobs;
    public Set<SpawnReason> excludedReasons = new HashSet<>();
    public boolean excludeNamed;
    public boolean antiFarmEnabled;
    public int perPlayerCooldownSeconds;
    public int maxDropsPerHour;
    public int maxNearbySameType;
    public Map<EntityType, Double> mobChances = new LinkedHashMap<>();
    public EffectSet dropEffects = EffectSet.EMPTY;

    // item
    public String itemName;
    public List<String> itemLore;

    // stacking
    public boolean stackingEnabled;
    public long maxStack;
    public boolean consumeWholeHand;
    public boolean sneakPlaces;
    public boolean checkBuildPermission;
    public boolean blockSpawnEggChanges;
    public boolean allowInCreative;
    public boolean allowVanillaItems;
    public EffectSet stackEffects = EffectSet.EMPTY;

    // breaking
    public boolean dropToInventory;
    public boolean creativeDrops;
    public boolean requireSilkTouch;
    public EffectSet breakEffects = EffectSet.EMPTY;

    // protection
    public String explosionMode;
    public boolean blockPistons;
    public boolean protectEntityChange;

    // nerf
    public boolean applyToExisting;
    public int nerfVersion;
    public SpawnerSettings base;
    public Map<EntityType, SpawnerSettings> overrides = new LinkedHashMap<>();
    public boolean areaCapEnabled;
    public int areaRadius;
    public int areaMaxMobs;
    public StackMath.Mode stackMode;
    public double stackCoefficient;
    public double maxSpeedMultiplier;
    public int absoluteMinDelay;

    // hologram
    public boolean hologramEnabled;
    public String hologramFormat;
    public double hologramYOffset;
    public long hologramMinCount;

    public SpawnerConfig(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    public SpawnerSettings settingsFor(EntityType type) {
        SpawnerSettings s = overrides.get(type);
        return s != null ? s : base;
    }

    public void load() {
        YamlConfiguration y = plugin.configs().spawners();
        var fx = plugin.effects();

        dropEnabled = y.getBoolean("spawner-drop.enabled", true);
        playerKillOnly = y.getBoolean("spawner-drop.player-kill-only", true);
        defaultChance = Math.max(0, y.getDouble("spawner-drop.global-default-chance-percent", 0.2));
        useDefaultForUnlisted = y.getBoolean("spawner-drop.use-default-for-unlisted-mobs", false);
        maxChance = Math.max(0, Math.min(100, y.getDouble("spawner-drop.max-chance-percent", 5.0)));
        lootingBonus = Math.max(0, y.getDouble("spawner-drop.looting-bonus-percent-per-level", 0.05));
        giveDirectly = y.getBoolean("spawner-drop.give-directly-to-inventory", false);
        dropDisabledWorlds = new HashSet<>(y.getStringList("spawner-drop.disabled-worlds"));
        excludeSpawnerMobs = y.getBoolean("spawner-drop.exclude-spawner-mobs", true);
        excludedReasons = new HashSet<>();
        if (excludeSpawnerMobs) {
            for (String r : y.getStringList("spawner-drop.excluded-spawn-reasons")) {
                try {
                    excludedReasons.add(SpawnReason.valueOf(r.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("spawners.yml: unknown spawn reason '" + r + "' ignored.");
                }
            }
            excludedReasons.add(SpawnReason.SPAWNER);
        }
        excludeNamed = y.getBoolean("spawner-drop.exclude-named-mobs", true);
        antiFarmEnabled = y.getBoolean("spawner-drop.anti-farm.enabled", true);
        perPlayerCooldownSeconds = Math.max(0, y.getInt("spawner-drop.anti-farm.per-player-cooldown-seconds", 20));
        maxDropsPerHour = Math.max(0, y.getInt("spawner-drop.anti-farm.max-drops-per-hour", 6));
        maxNearbySameType = Math.max(0, y.getInt("spawner-drop.anti-farm.max-nearby-same-type", 12));
        mobChances = new LinkedHashMap<>();
        ConfigurationSection mobs = y.getConfigurationSection("spawner-drop.mobs");
        if (mobs != null) {
            for (String name : mobs.getKeys(false)) {
                EntityType t = MobTypes.parse(name);
                if (t == null) {
                    plugin.getLogger().warning("spawners.yml: '" + name + "' is not a spawnable mob - ignored.");
                    continue;
                }
                double chance = mobs.getDouble(name + ".chance-percent", defaultChance);
                mobChances.put(t, Math.max(0, Math.min(100, chance)));
            }
        }
        dropEffects = fx.parse(y.getConfigurationSection("spawner-drop.effects"));

        itemName = y.getString("spawner-item.name", "&e&l{mob} Spawner");
        itemLore = List.copyOf(y.getStringList("spawner-item.lore"));

        stackingEnabled = y.getBoolean("stacking.enabled", true);
        long ms = y.getLong("stacking.max-stack", -1L);
        maxStack = ms <= 0 ? -1L : ms;
        consumeWholeHand = y.getBoolean("stacking.consume-whole-hand", false);
        sneakPlaces = y.getBoolean("stacking.sneak-places-normally", true);
        checkBuildPermission = y.getBoolean("stacking.check-build-permission", true);
        blockSpawnEggChanges = y.getBoolean("stacking.block-spawn-egg-changes", true);
        allowInCreative = y.getBoolean("stacking.allow-in-creative", false);
        allowVanillaItems = !"BLOCK".equalsIgnoreCase(y.getString("stacking.vanilla-spawner-items", "ALLOW"));
        stackEffects = fx.parse(y.getConfigurationSection("stacking.effects"));

        dropToInventory = "INVENTORY_OR_DROP".equalsIgnoreCase(y.getString("breaking.drop-mode", "DROP"));
        creativeDrops = y.getBoolean("breaking.creative-drops", false);
        requireSilkTouch = y.getBoolean("breaking.require-silk-touch", false);
        breakEffects = fx.parse(y.getConfigurationSection("breaking.effects"));

        explosionMode = y.getString("protection.explosions", "PROTECT").toUpperCase(Locale.ROOT);
        blockPistons = y.getBoolean("protection.block-piston-movement", true);
        protectEntityChange = y.getBoolean("protection.protect-from-entity-block-changes", true);

        applyToExisting = y.getBoolean("nerf.apply-to-existing-chunks", true);
        nerfVersion = y.getInt("nerf.version", 1);
        base = SpawnerSettings.load(y.getConfigurationSection("nerf.base"), SpawnerSettings.vanillaDefaults());
        overrides = new LinkedHashMap<>();
        ConfigurationSection ov = y.getConfigurationSection("nerf.overrides");
        if (ov != null) {
            for (String name : ov.getKeys(false)) {
                EntityType t = MobTypes.parse(name);
                if (t == null) {
                    plugin.getLogger().warning("spawners.yml: nerf override for unknown mob '" + name + "' ignored.");
                    continue;
                }
                overrides.put(t, SpawnerSettings.load(ov.getConfigurationSection(name), base));
            }
        }
        areaCapEnabled = y.getBoolean("nerf.area-cap.enabled", true);
        areaRadius = Math.max(1, Math.min(64, y.getInt("nerf.area-cap.radius", 12)));
        areaMaxMobs = Math.max(1, y.getInt("nerf.area-cap.max-active-mobs", 20));
        stackMode = StackMath.Mode.parse(y.getString("nerf.stack-mode.mode", "LOG"), StackMath.Mode.LOG);
        stackCoefficient = Math.max(0, y.getDouble("nerf.stack-mode.coefficient", 0.5));
        maxSpeedMultiplier = Math.max(1.0, y.getDouble("nerf.stack-mode.max-speed-multiplier", 2.5));
        absoluteMinDelay = Math.max(1, y.getInt("nerf.stack-mode.absolute-min-delay-ticks", 160));

        hologramEnabled = y.getBoolean("hologram.enabled", false);
        hologramFormat = y.getString("hologram.format", "&e{mob} Spawner &7x&a{count}");
        hologramYOffset = y.getDouble("hologram.y-offset", 1.3);
        hologramMinCount = Math.max(1, y.getLong("hologram.min-count", 2L));
    }
}

package com.haven.legendary.weapon;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.weapon.ability.AbilityFactory;
import com.haven.legendary.weapon.ability.WeaponAbility;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Loads weapon definitions from weapons.yml and reports which ones can really be created. */
public final class WeaponRegistry {
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,32}");

    private final HavenLegendary plugin;
    private Map<String, LegendaryWeapon> weapons = Map.of();
    private List<String> loreTemplate = List.of();
    private UpgradeSettings upgrades = UpgradeSettings.DISABLED;

    public WeaponRegistry(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    public void load() {
        YamlConfiguration cfg = plugin.configs().weapons();
        loreTemplate = List.copyOf(cfg.getStringList("lore-template"));
        upgrades = parseUpgrades(cfg.getConfigurationSection("upgrades"));

        Map<String, LegendaryWeapon> map = new LinkedHashMap<>();
        ConfigurationSection root = cfg.getConfigurationSection("weapons");
        if (root == null) {
            plugin.getLogger().warning("weapons.yml has no 'weapons' section - no legendary weapons loaded.");
        } else {
            for (String id : root.getKeys(false)) {
                ConfigurationSection s = root.getConfigurationSection(id);
                if (s == null) continue;
                try {
                    map.put(id, parseWeapon(id, s));
                } catch (RuntimeException e) {
                    plugin.getLogger().warning("Weapon '" + id + "' skipped: " + e.getMessage());
                }
            }
        }
        weapons = Collections.unmodifiableMap(map);
        plugin.cooldowns().clearKeyCache();
        plugin.getLogger().info("Loaded " + weapons.size() + " weapon definition(s).");
    }

    private LegendaryWeapon parseWeapon(String id, ConfigurationSection s) {
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("id must match [a-z0-9_]{1,32}");
        }
        Material material = Material.matchMaterial(s.getString("material", ""));
        if (material == null || material.isAir() || !material.isItem()) {
            throw new IllegalArgumentException("'material' must be a valid item material (e.g. NETHERITE_SWORD)");
        }
        NamespacedKey model = NamespacedKey.fromString(s.getString("item-model", "").toLowerCase(Locale.ROOT));
        if (model == null) {
            throw new IllegalArgumentException("'item-model' must look like namespace:name (see resourcepack/assets/<namespace>/items)");
        }
        WeaponAbility ability = AbilityFactory.create(plugin, id, s.getConfigurationSection("ability"));
        return new LegendaryWeapon(
                id,
                material,
                model,
                s.getString("display-name", "&f" + id),
                Rarity.parse(s.getString("rarity"), Rarity.RARE),
                List.copyOf(s.getStringList("description")),
                s.getBoolean("unbreakable", true),
                s.getBoolean("hide-attributes", false),
                Math.max(0.1, Math.min(3.0, s.getDouble("melee-damage-multiplier", 1.0))),
                ability,
                parseRecipe(id, s.getConfigurationSection("recipe")),
                s.getBoolean("enabled", true),
                parseBurst(s.getConfigurationSection("melee-burst")));
    }

    private MeleeBurst parseBurst(ConfigurationSection s) {
        if (s == null || !s.getBoolean("enabled", false)) return MeleeBurst.NONE;
        return new MeleeBurst(true,
                Math.max(200L, s.getLong("cooldown-ms", 1500L)),
                Math.max(0.0, Math.min(2.5, s.getDouble("target-launch", 1.0))),
                Math.max(0.0, Math.min(8.0, s.getDouble("radius", 3.0))),
                Math.max(0.0, Math.min(2.0, s.getDouble("nearby-launch", 0.8))),
                Math.max(0, Math.min(16, s.getInt("max-targets", 6))),
                Math.max(0.0, Math.min(1.5, s.getDouble("attacker-bounce", 0.0))),
                Math.max(0.0, s.getDouble("min-fall-distance", 1.5)),
                plugin.effects().parse(s.getConfigurationSection("effects")));
    }

    private RecipeDefinition parseRecipe(String id, ConfigurationSection s) {
        if (s == null || !s.getBoolean("enabled", true)) return RecipeDefinition.NONE;
        List<String> shape = s.getStringList("shape");
        ConfigurationSection ing = s.getConfigurationSection("ingredients");
        if (shape.isEmpty() || shape.size() > 3 || ing == null) {
            throw new IllegalArgumentException("recipe needs 1-3 shape rows and an ingredients section");
        }
        Map<Character, String> map = new LinkedHashMap<>();
        for (String key : ing.getKeys(false)) {
            if (key.length() != 1) throw new IllegalArgumentException("ingredient key '" + key + "' must be one character");
            map.put(key.charAt(0), ing.getString(key, ""));
        }
        for (String row : shape) {
            if (row.isEmpty() || row.length() > 3) throw new IllegalArgumentException("each shape row needs 1-3 characters");
            for (char ch : row.toCharArray()) {
                if (ch != ' ' && !map.containsKey(ch)) {
                    throw new IllegalArgumentException("shape character '" + ch + "' has no ingredient");
                }
            }
        }
        return new RecipeDefinition(true, List.copyOf(shape), Collections.unmodifiableMap(map));
    }

    private UpgradeSettings parseUpgrades(ConfigurationSection s) {
        if (s == null || !s.getBoolean("enabled", false)) return UpgradeSettings.DISABLED;
        Map<Integer, List<UpgradeSettings.Cost>> costs = new LinkedHashMap<>();
        ConfigurationSection cs = s.getConfigurationSection("costs");
        if (cs != null) {
            for (String lvl : cs.getKeys(false)) {
                try {
                    int level = Integer.parseInt(lvl);
                    List<UpgradeSettings.Cost> list = new ArrayList<>();
                    for (String raw : cs.getStringList(lvl)) {
                        String[] p = raw.split(":");
                        Material m = Material.matchMaterial(p[0].trim());
                        int amount = p.length > 1 ? Integer.parseInt(p[1].trim()) : 1;
                        if (m == null || !m.isItem() || amount < 1) {
                            plugin.getLogger().warning("Upgrade cost '" + raw + "' (level " + lvl + ") is invalid - skipped.");
                            continue;
                        }
                        list.add(new UpgradeSettings.Cost(m, amount));
                    }
                    costs.put(level, List.copyOf(list));
                } catch (NumberFormatException e) {
                    plugin.getLogger().warning("Upgrade cost level '" + lvl + "' is not a number - skipped.");
                }
            }
        }
        return new UpgradeSettings(true,
                Math.max(1, Math.min(20, s.getInt("max-level", 3))),
                Math.max(0.0, Math.min(1.0, s.getDouble("damage-bonus-per-level", 0.1))),
                Math.max(0.0, Math.min(0.2, s.getDouble("cooldown-reduction-per-level", 0.05))),
                Collections.unmodifiableMap(costs));
    }

    /**
     * @return null when the weapon can be created, otherwise a reason. The server cannot see which models the
     * client resource pack contains, so the only runtime check is the configuration itself.
     */
    public String unavailableReason(LegendaryWeapon w) {
        if (!w.enabled()) return "disabled in weapons.yml";
        return null;
    }

    /** Logs every loaded weapon with the item model its resource-pack entry must provide. */
    public void revalidate() {
        int ok = 0;
        for (LegendaryWeapon w : weapons.values()) {
            if (unavailableReason(w) == null) {
                ok++;
                plugin.getLogger().info("Weapon '" + w.id() + "' ready: " + w.material() + " + item_model " + w.itemModel()
                        + " (the resource pack must contain assets/" + w.itemModel().getNamespace() + "/items/"
                        + w.itemModel().getKey() + ".json)");
            } else {
                plugin.getLogger().warning("Weapon '" + w.id() + "' is UNAVAILABLE: " + unavailableReason(w) + ".");
            }
        }
        plugin.getLogger().info(ok + "/" + weapons.size() + " weapon(s) available.");
    }

    public LegendaryWeapon get(String id) {
        return id == null ? null : weapons.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<LegendaryWeapon> all() { return weapons.values(); }

    public List<String> ids() { return new ArrayList<>(weapons.keySet()); }

    public List<String> loreTemplate() { return loreTemplate; }

    public UpgradeSettings upgrades() { return upgrades; }
}

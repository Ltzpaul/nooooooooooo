package com.haven.legendary.weapon.recipe;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.weapon.LegendaryWeapon;
import com.haven.legendary.weapon.RecipeDefinition;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.recipe.CraftingBookCategory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Registers one shaped recipe per weapon. Every (re)registration first removes the previous keys: no duplicates. */
public final class WeaponRecipeManager {
    private final HavenLegendary plugin;
    private final Set<NamespacedKey> registered = new LinkedHashSet<>();

    public WeaponRecipeManager(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    public NamespacedKey keyFor(String weaponId) {
        return new NamespacedKey(plugin, "weapon_" + weaponId);
    }

    public boolean isOurs(NamespacedKey key) {
        return registered.contains(key);
    }

    public int count() {
        return registered.size();
    }

    /** @return the weapon id for one of our recipe keys or null. */
    public String weaponIdOf(NamespacedKey key) {
        if (key == null || !registered.contains(key)) return null;
        String k = key.getKey();
        return k.startsWith("weapon_") ? k.substring("weapon_".length()) : null;
    }

    public void unregisterAll() {
        for (NamespacedKey k : registered) Bukkit.removeRecipe(k);
        registered.clear();
    }

    public void registerAll() {
        unregisterAll();
        if (!plugin.configs().main().getBoolean("recipes.enabled", true)) return;
        for (LegendaryWeapon w : plugin.weapons().all()) {
            if (!w.enabled() || !w.recipe().enabled()) continue;
            try {
                register(w);
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Recipe for '" + w.id() + "' not registered: " + e.getMessage());
            }
        }
        plugin.getLogger().info("Registered " + registered.size() + " weapon recipe(s).");
        for (Player p : Bukkit.getOnlinePlayers()) discover(p);
    }

    private void register(LegendaryWeapon w) {
        ItemStack result = plugin.weaponItems().create(w, 1);
        if (result == null) {
            plugin.getLogger().warning("Recipe for '" + w.id() + "' skipped: weapon could not be created");
            return;
        }
        RecipeDefinition rd = w.recipe();
        NamespacedKey key = keyFor(w.id());
        Bukkit.removeRecipe(key); // defensive: guarantees there is never a duplicate registration
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(rd.shape().toArray(new String[0]));
        recipe.setCategory(CraftingBookCategory.EQUIPMENT);
        Set<Character> used = new LinkedHashSet<>();
        for (String row : rd.shape()) for (char c : row.toCharArray()) if (c != ' ') used.add(c);
        for (Map.Entry<Character, String> e : rd.ingredients().entrySet()) {
            if (!used.contains(e.getKey())) continue;
            RecipeChoice choice = parseChoice(e.getValue());
            if (choice == null) throw new IllegalArgumentException("ingredient '" + e.getValue() + "' is invalid/unavailable");
            recipe.setIngredient(e.getKey(), choice);
        }
        if (Bukkit.addRecipe(recipe)) {
            registered.add(key);
        } else {
            plugin.getLogger().warning("Bukkit refused recipe '" + key + "'.");
        }
    }

    /** Ingredient = vanilla Material name, e.g. NETHERITE_INGOT. */
    public RecipeChoice parseChoice(String raw) {
        if (raw == null || raw.isBlank()) return null;
        Material m = Material.matchMaterial(raw.trim());
        if (m == null || !m.isItem() || m.isAir()) return null;
        return new RecipeChoice.MaterialChoice(m);
    }

    public void discover(Player p) {
        if (!plugin.configs().main().getBoolean("recipes.auto-discover", true)) return;
        for (NamespacedKey k : registered) p.discoverRecipe(k);
    }
}

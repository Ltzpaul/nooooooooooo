package com.haven.legendary.weapon;

import com.haven.legendary.weapon.ability.WeaponAbility;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;

import java.util.List;

public record LegendaryWeapon(String id,
                              Material material,
                              NamespacedKey itemModel,
                              String displayName,
                              Rarity rarity,
                              List<String> description,
                              boolean unbreakable,
                              boolean hideAttributes,
                              double meleeMultiplier,
                              WeaponAbility ability,
                              RecipeDefinition recipe,
                              boolean enabled,
                              MeleeBurst burst) {
}

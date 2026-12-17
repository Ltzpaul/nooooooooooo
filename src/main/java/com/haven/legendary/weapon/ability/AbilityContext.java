package com.haven.legendary.weapon.ability;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.weapon.LegendaryWeapon;
import org.bukkit.entity.Player;

public record AbilityContext(HavenLegendary plugin, Player player, LegendaryWeapon weapon, int level, double damageScale) {
}

package com.haven.legendary.weapon.ability;

import com.haven.legendary.HavenLegendary;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;

public final class AbilityFactory {
    private AbilityFactory() {}

    public static WeaponAbility create(HavenLegendary plugin, String weaponId, ConfigurationSection s) {
        if (s == null) throw new IllegalArgumentException("missing 'ability' section");
        String type = s.getString("type", "").toUpperCase(Locale.ROOT);
        return switch (type) {
            case "SLASH" -> new SlashAbility(plugin, s);
            case "BOLT" -> new BoltAbility(plugin, s);
            case "SLAM" -> new SlamAbility(plugin, s);
            case "DASH" -> new DashAbility(plugin, s);
            default -> throw new IllegalArgumentException("unknown ability type '" + type + "' (use SLASH, BOLT, SLAM or DASH)");
        };
    }
}

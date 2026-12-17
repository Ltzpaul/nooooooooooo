package com.haven.legendary.weapon;

import java.util.Locale;

public enum Rarity {
    COMMON("&f", "Common"),
    UNCOMMON("&a", "Uncommon"),
    RARE("&9", "Rare"),
    EPIC("&5", "Epic"),
    LEGENDARY("&6", "Legendary"),
    MYTHIC("&d", "Mythic");

    private final String color;
    private final String label;

    Rarity(String color, String label) {
        this.color = color;
        this.label = label;
    }

    public String color() { return color; }

    public String label() { return label; }

    /** Coloured label such as "&6&lLEGENDARY". */
    public String colored() { return color + "&l" + label.toUpperCase(Locale.ROOT); }

    public static Rarity parse(String s, Rarity def) {
        if (s == null) return def;
        try {
            return valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return def;
        }
    }
}

package com.haven.legendary.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Text helpers: legacy '&' colours (+ &#RRGGBB), number formatting, placeholder replacement. */
public final class Text {
    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.builder().character('&').hexColors().build();

    private Text() {}

    /** Parses a legacy coloured string into a non-italic component (item names/lore are italic by default). */
    public static Component c(String s) {
        return LEGACY.deserialize(s == null ? "" : s).decoration(TextDecoration.ITALIC, false);
    }

    public static List<Component> lines(Collection<String> in) {
        List<Component> out = new ArrayList<>(in.size());
        for (String s : in) out.add(c(s));
        return out;
    }

    public static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    /** Removes colour codes from a legacy string. */
    public static String strip(String legacy) {
        return plain(LEGACY.deserialize(legacy == null ? "" : legacy));
    }

    public static String number(long n) {
        return NumberFormat.getIntegerInstance(Locale.US).format(n);
    }

    public static String decimal(double d) {
        return String.format(Locale.US, "%.1f", d);
    }

    /** "WITHER_SKELETON" / "wither_skeleton" -> "Wither Skeleton". */
    public static String pretty(String key) {
        if (key == null || key.isEmpty()) return "";
        String[] parts = key.toLowerCase(Locale.ROOT).split("[_ ]");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    /** Replaces placeholder pairs: replace(s, "{a}", "1", "{b}", "2"). */
    public static String replace(String s, String... kv) {
        if (s == null) return "";
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = s.replace(kv[i], kv[i + 1] == null ? "" : kv[i + 1]);
        }
        return s;
    }

    public static String bar(double fraction, int length, String filled, String empty) {
        double f = Math.max(0.0, Math.min(1.0, fraction));
        int n = (int) Math.round(f * length);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) sb.append(i < n ? filled : empty);
        return sb.toString();
    }
}

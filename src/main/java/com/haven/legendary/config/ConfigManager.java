package com.haven.legendary.config;

import com.haven.legendary.HavenLegendary;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/** Loads the five YAML files. A broken file never replaces a previously working configuration. */
public final class ConfigManager {
    private final HavenLegendary plugin;
    private YamlConfiguration main;
    private YamlConfiguration weapons;
    private YamlConfiguration spawners;
    private YamlConfiguration messages;
    private YamlConfiguration gui;

    public ConfigManager(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    /** @return true if every file parsed correctly. */
    public boolean load() {
        boolean ok = true;
        YamlConfiguration c;
        c = read("config.yml", main);
        ok &= (c != null && c != main);
        main = c != null ? c : main;
        c = read("weapons.yml", weapons);
        ok &= (c != null && c != weapons);
        weapons = c != null ? c : weapons;
        c = read("spawners.yml", spawners);
        ok &= (c != null && c != spawners);
        spawners = c != null ? c : spawners;
        c = read("messages.yml", messages);
        ok &= (c != null && c != messages);
        messages = c != null ? c : messages;
        c = read("gui.yml", gui);
        ok &= (c != null && c != gui);
        gui = c != null ? c : gui;
        return ok;
    }

    /** Returns the freshly parsed file, or the previous one (or bundled default) when parsing fails. */
    private YamlConfiguration read(String name, YamlConfiguration previous) {
        File f = new File(plugin.getDataFolder(), name);
        if (!f.exists()) plugin.saveResource(name, false);
        YamlConfiguration cfg = new YamlConfiguration();
        try {
            cfg.load(f);
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Could not parse " + name + " - keeping the previous/bundled values", e);
            if (previous != null) return previous;
            cfg = new YamlConfiguration();
            applyDefaults(cfg, name);
            return cfg;
        }
        applyDefaults(cfg, name);
        return cfg;
    }

    private void applyDefaults(YamlConfiguration cfg, String name) {
        try (InputStream in = plugin.getResource(name)) {
            if (in != null) {
                YamlConfiguration def = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
                cfg.setDefaults(def);
            }
        } catch (IOException ignored) {
            // defaults are optional
        }
    }

    public YamlConfiguration main() { return main; }
    public YamlConfiguration weapons() { return weapons; }
    public YamlConfiguration spawners() { return spawners; }
    public YamlConfiguration messages() { return messages; }
    public YamlConfiguration gui() { return gui; }
}

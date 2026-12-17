package com.haven.legendary.config;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Access to messages.yml with placeholder replacement. */
public final class Messages {
    private final HavenLegendary plugin;

    public Messages(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    private String prefix() {
        return plugin.configs().messages().getString("prefix", "&6&lHaven &8» &r");
    }

    public String raw(String key, String... kv) {
        String s = plugin.configs().messages().getString(key);
        if (s == null) s = "&c[missing message: " + key + "]";
        return Text.replace(s, kv);
    }

    public List<String> rawList(String key, String... kv) {
        List<String> out = new ArrayList<>();
        for (String s : plugin.configs().messages().getStringList(key)) out.add(Text.replace(s, kv));
        return out;
    }

    public Component get(String key, String... kv) {
        return Text.c(raw(key, kv));
    }

    public void send(CommandSender to, String key, String... kv) {
        String s = raw(key, kv);
        if (s.isEmpty()) return;
        to.sendMessage(Text.c(prefix() + s));
    }

    public void sendList(CommandSender to, String key, String... kv) {
        for (String s : rawList(key, kv)) to.sendMessage(Text.c(s));
    }

    public void actionBar(Player p, String key, String... kv) {
        String s = raw(key, kv);
        if (!s.isEmpty()) p.sendActionBar(Text.c(s));
    }
}

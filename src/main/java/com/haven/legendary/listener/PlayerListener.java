package com.haven.legendary.listener;

import com.haven.legendary.HavenLegendary;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerListener implements Listener {
    private final HavenLegendary plugin;

    public PlayerListener(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        plugin.recipes().discover(e.getPlayer());
        var cfg = plugin.configs().main();
        String url = cfg.getString("resource-pack.url", "");
        if (!url.isBlank()) {
            e.getPlayer().setResourcePack(url.trim(), cfg.getString("resource-pack.sha1", "").trim(),
                    cfg.getBoolean("resource-pack.required", false),
                    com.haven.legendary.util.Text.c(cfg.getString("resource-pack.prompt", "")));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.mobDrops().forget(e.getPlayer().getUniqueId());
        plugin.setDebug(e.getPlayer().getUniqueId(), false);
    }
}

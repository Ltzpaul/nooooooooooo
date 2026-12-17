package com.haven.legendary.spawner;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.util.Text;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Optional stack hologram. The TextDisplay is NON-persistent: it is never written to disk, so it cannot orphan
 * after a crash; it is recreated when the chunk loads. Lookup is a small bounding-box query (no map -> no leak).
 */
public final class HologramManager {
    private final HavenLegendary plugin;

    public HologramManager(HavenLegendary plugin) {
        this.plugin = plugin;
    }

    private Location anchor(Block b) {
        return b.getLocation().add(0.5, plugin.spawnerConfig().hologramYOffset, 0.5);
    }

    private List<TextDisplay> find(Block b) {
        Collection<Entity> near = b.getWorld().getNearbyEntities(anchor(b), 0.4, 0.6, 0.4,
                e -> e instanceof TextDisplay && e.getPersistentDataContainer().has(plugin.keys().hologram, PersistentDataType.BYTE));
        List<TextDisplay> out = new ArrayList<>();
        for (Entity e : near) out.add((TextDisplay) e);
        return out;
    }

    public void remove(Block b) {
        if (b == null || b.getWorld() == null) return;
        for (TextDisplay td : find(b)) td.remove();
    }

    public void update(Block b) {
        SpawnerConfig c = plugin.spawnerConfig();
        if (!c.hologramEnabled) {
            remove(b);
            return;
        }
        SpawnerStack st = plugin.spawnerService().read(b);
        if (st == null || st.count() < c.hologramMinCount) {
            remove(b);
            return;
        }
        var text = Text.c(Text.replace(c.hologramFormat,
                "{mob}", Text.pretty(MobTypes.key(st.type())), "{count}", Text.number(st.count())));
        List<TextDisplay> existing = find(b);
        if (!existing.isEmpty()) {
            existing.get(0).text(text);
            for (int i = 1; i < existing.size(); i++) existing.get(i).remove(); // de-duplicate
            return;
        }
        b.getWorld().spawn(anchor(b), TextDisplay.class, td -> {
            td.text(text);
            td.setBillboard(Display.Billboard.CENTER);
            td.setPersistent(false);
            td.getPersistentDataContainer().set(plugin.keys().hologram, PersistentDataType.BYTE, (byte) 1);
        });
    }
}

package com.haven.legendary.gui;

import com.haven.legendary.HavenLegendary;
import com.haven.legendary.spawner.MobTypes;
import com.haven.legendary.spawner.SpawnerConfig;
import com.haven.legendary.spawner.SpawnerSettings;
import com.haven.legendary.spawner.SpawnerStack;
import com.haven.legendary.util.StackMath;
import com.haven.legendary.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** General spawner rules, plus the concrete stack when opened from /hl inspect or a held spawner. */
public final class SpawnerInfoMenu extends HavenMenu {
    private final SpawnerStack stack;

    public SpawnerInfoMenu(HavenLegendary plugin, Player viewer, SpawnerStack stack) {
        super(plugin, viewer);
        this.stack = stack;
    }

    @Override protected Component title() { return Text.c(plugin.configs().gui().getString("spawner-info.title", "&8Spawner Information")); }

    @Override protected int rows() { return 4; }

    @Override
    protected void build() {
        fillBorder();
        SpawnerConfig c = plugin.spawnerConfig();
        set(11, fromConfig("spawner-info.overview"), null);

        SpawnerStack shown = stack;
        if (shown == null) shown = plugin.spawnerItems().read(viewer.getInventory().getItemInMainHand());
        SpawnerSettings s = shown == null ? c.base : c.settingsFor(shown.type());
        long count = shown == null ? 1L : shown.count();
        double factor = StackMath.speedFactor(c.stackMode, count, c.stackCoefficient, c.maxSpeedMultiplier);
        int min = StackMath.scaleDelay(s.minDelay(), factor, c.absoluteMinDelay);
        int max = Math.max(min, StackMath.scaleDelay(s.maxDelay(), factor, c.absoluteMinDelay));

        if (shown != null) {
            String mob = Text.pretty(MobTypes.key(shown.type()));
            ItemStack icon = plugin.spawnerItems().createDisplay(shown.type(), shown.count());
            List<String> lore = new ArrayList<>();
            for (String l : plugin.configs().gui().getStringList("spawner-info.stack.lore")) {
                lore.add(Text.replace(l, "{mob}", mob, "{count}", Text.number(shown.count())));
            }
            set(13, appendLore(icon, lore), null);
        }
        set(15, fromConfig("spawner-info.nerf",
                "{min}", String.valueOf(min), "{max}", String.valueOf(max),
                "{spawncount}", String.valueOf(s.spawnCount()), "{nearby}", String.valueOf(s.maxNearby()),
                "{range}", String.valueOf(s.requiredPlayerRange()), "{spawnrange}", String.valueOf(s.spawnRange()),
                "{areamax}", c.areaCapEnabled ? String.valueOf(c.areaMaxMobs) : "off",
                "{area}", String.valueOf(c.areaRadius),
                "{mode}", c.stackMode.name(), "{maxmult}", Text.decimal(c.maxSpeedMultiplier)), null);
        backButton(31, () -> new MainMenu(plugin, viewer));
    }
}

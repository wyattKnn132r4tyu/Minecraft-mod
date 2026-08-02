package com.wyatt.speedsters.ui;

import com.wyatt.speedsters.config.SpeedstersConfig;
import com.wyatt.speedsters.data.SpeedsterData;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Speed Force meter (boss bar) plus the live speed read-out (action bar). */
public final class SpeedForceBar {

    private final Map<UUID, BossBar> bars = new HashMap<>();

    public void update(Player player, SpeedsterData data, SpeedstersConfig config) {
        if (config.bossBar) {
            BossBar bar = bars.get(player.getUniqueId());
            if (bar == null) {
                bar = BossBar.bossBar(Component.empty(), 1.0F, BossBar.Color.YELLOW, BossBar.Overlay.NOTCHED_10);
                bars.put(player.getUniqueId(), bar);
                player.showBossBar(bar);
            }
            float progress = 1.0F;
            if (config.energyEnabled) {
                progress = (float) Math.max(0.0D, Math.min(1.0D, data.energy() / config.energyMax));
            }
            bar.progress(progress);
            bar.color(barColor(data));
            bar.name(title(data, config));
        } else {
            remove(player);
        }

        if (config.actionBar) {
            player.sendActionBar(actionBar(data));
        }
    }

    private BossBar.Color barColor(SpeedsterData data) {
        if (data.isBurnedOut()) {
            return BossBar.Color.RED;
        }
        if (data.charge() >= 0.99D) {
            return BossBar.Color.BLUE;
        }
        return BossBar.Color.YELLOW;
    }

    private Component title(SpeedsterData data, SpeedstersConfig config) {
        if (data.isBurnedOut()) {
            return Component.text("SPEED FORCE DEPLETED", NamedTextColor.RED);
        }
        return Component.text("⚡ ", NamedTextColor.YELLOW)
                .append(Component.text("T" + data.tier() + " " + config.tierName(data.tier()), NamedTextColor.GOLD))
                .append(Component.text("  │  ", NamedTextColor.DARK_GRAY))
                .append(Component.text("Charge ", NamedTextColor.GRAY))
                .append(Component.text(chargeBar(data.charge()), chargeColor(data.charge())));
    }

    private Component actionBar(SpeedsterData data) {
        double blocksPerSecond = data.lastSpeed() * 20.0D;
        NamedTextColor color = blocksPerSecond >= 20.0D ? NamedTextColor.AQUA
                : blocksPerSecond >= 10.0D ? NamedTextColor.YELLOW : NamedTextColor.GRAY;
        return Component.text(String.format("%.1f", blocksPerSecond), color)
                .append(Component.text(" blocks/s", NamedTextColor.DARK_GRAY));
    }

    private String chargeBar(double charge) {
        int filled = (int) Math.round(charge * 10.0D);
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(i < filled ? '▌' : '░');
        }
        return sb.toString();
    }

    private NamedTextColor chargeColor(double charge) {
        if (charge >= 0.99D) {
            return NamedTextColor.AQUA;
        }
        if (charge >= 0.5D) {
            return NamedTextColor.YELLOW;
        }
        return NamedTextColor.GRAY;
    }

    public void remove(Player player) {
        BossBar bar = bars.remove(player.getUniqueId());
        if (bar != null) {
            player.hideBossBar(bar);
        }
    }

    public void removeAll(Iterable<? extends Player> players) {
        for (Player player : players) {
            remove(player);
        }
        bars.clear();
    }
}

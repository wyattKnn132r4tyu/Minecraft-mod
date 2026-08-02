package com.wyatt.speedsters.data;

import com.wyatt.speedsters.SpeedstersPlugin;
import com.wyatt.speedsters.util.TrailColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/** Flat-file persistence for speedster records (players.yml). */
public final class PlayerDataStore {

    private final SpeedstersPlugin plugin;
    private final File file;
    private final Map<UUID, SpeedsterData> cache = new ConcurrentHashMap<>();

    public PlayerDataStore(SpeedstersPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
        load();
    }

    public SpeedsterData get(UUID uuid) {
        return cache.computeIfAbsent(uuid, SpeedsterData::new);
    }

    public Collection<SpeedsterData> all() {
        return cache.values();
    }

    private void load() {
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Skipping malformed player entry '" + key + "' in players.yml");
                continue;
            }
            ConfigurationSection section = yaml.getConfigurationSection(key);
            if (section == null) {
                continue;
            }
            SpeedsterData data = new SpeedsterData(uuid);
            data.setSpeedster(section.getBoolean("speedster", false));
            data.setPowersEnabled(section.getBoolean("powers-enabled", true));
            data.setTier(section.getInt("tier", 1));
            data.setDistanceRun(section.getDouble("distance-run", 0.0D));
            data.setTrailColor(TrailColor.byName(section.getString("trail", "GOLD")));
            cache.put(uuid, data);
        }
        plugin.getLogger().info("Loaded " + cache.size() + " speedster record(s).");
    }

    public void saveAll() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (SpeedsterData data : cache.values()) {
            // Don't persist rows for players who were never granted anything.
            if (!data.isSpeedster() && data.distanceRun() <= 0.0D) {
                continue;
            }
            String key = data.uuid().toString();
            yaml.set(key + ".speedster", data.isSpeedster());
            yaml.set(key + ".powers-enabled", data.isPowersEnabled());
            yaml.set(key + ".tier", data.tier());
            yaml.set(key + ".distance-run", data.distanceRun());
            yaml.set(key + ".trail", data.trailColor().name());
        }
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                plugin.getLogger().warning("Could not create the plugin data folder; player data was not saved.");
                return;
            }
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save players.yml", ex);
        }
    }
}

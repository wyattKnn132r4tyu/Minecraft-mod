package com.wyatt.speedsters;

import com.wyatt.speedsters.command.SpeedsterCommand;
import com.wyatt.speedsters.config.SpeedstersConfig;
import com.wyatt.speedsters.data.PlayerDataStore;
import com.wyatt.speedsters.listener.PlayerListener;
import com.wyatt.speedsters.power.PowerManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpeedstersPlugin extends JavaPlugin {

    private SpeedstersConfig config;
    private PlayerDataStore store;
    private PowerManager powers;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.config = new SpeedstersConfig(this);
        this.store = new PlayerDataStore(this);
        this.powers = new PowerManager(this);
        this.powers.start();

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);

        PluginCommand command = getCommand("speedster");
        if (command == null) {
            getLogger().severe("Command 'speedster' is missing from plugin.yml - disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        SpeedsterCommand executor = new SpeedsterCommand(this);
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        // Autosave so a crash doesn't cost anyone their tier progress.
        getServer().getScheduler().runTaskTimer(this, () -> store.saveAll(), 6000L, 6000L);

        getLogger().info("Speed Force online.");
    }

    @Override
    public void onDisable() {
        if (powers != null) {
            powers.shutdown();
        }
        if (store != null) {
            store.saveAll();
        }
    }

    public SpeedstersConfig config() {
        return config;
    }

    public PlayerDataStore store() {
        return store;
    }

    public PowerManager powers() {
        return powers;
    }
}

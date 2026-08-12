package com.wyattk.hunterswrath;

import com.wyattk.hunterswrath.ability.Bloodlust;
import com.wyattk.hunterswrath.ability.DeadlyPursuit;
import com.wyattk.hunterswrath.ability.FearOfTheHunt;
import com.wyattk.hunterswrath.ability.Ravage;
import com.wyattk.hunterswrath.command.WrathCommand;
import com.wyattk.hunterswrath.fx.Fx;
import com.wyattk.hunterswrath.fx.Sfx;
import com.wyattk.hunterswrath.listener.CombatListener;
import com.wyattk.hunterswrath.listener.InteractListener;
import com.wyattk.hunterswrath.state.CooldownManager;
import com.wyattk.hunterswrath.state.MarkManager;
import com.wyattk.hunterswrath.state.RuinManager;
import com.wyattk.hunterswrath.task.AuraTask;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Entry point. Owns the shared state and wires the abilities together. */
public final class HuntersWrathPlugin extends JavaPlugin {

    private Settings settings;
    private WrathItem wrathItem;

    private CooldownManager cooldowns;
    private RuinManager ruin;
    private MarkManager marks;

    private Ravage ravage;
    private FearOfTheHunt fearOfTheHunt;
    private DeadlyPursuit deadlyPursuit;
    private Bloodlust bloodlust;

    private final Map<UUID, Long> lastHitMillis = new HashMap<>();
    private final Map<UUID, Long> notifyUntil = new HashMap<>();
    private BukkitTask auraTask;

    @Override
    public void onEnable() {
        Keys.init(this);
        saveDefaultConfig();
        buildState();

        this.ravage = new Ravage(this);
        this.fearOfTheHunt = new FearOfTheHunt(this);
        this.deadlyPursuit = new DeadlyPursuit(this);
        this.bloodlust = new Bloodlust(this);

        getServer().getPluginManager().registerEvents(new InteractListener(this), this);
        getServer().getPluginManager().registerEvents(new CombatListener(this), this);

        PluginCommand command = getCommand("hunterswrath");
        if (command != null) {
            WrathCommand executor = new WrathCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        this.auraTask = new AuraTask(this).runTaskTimer(this, 1L, 1L);
        getLogger().info("Hunter's Wrath is awake.");
    }

    @Override
    public void onDisable() {
        if (auraTask != null) {
            auraTask.cancel();
        }
        if (marks != null) {
            marks.clearAll();
        }
        lastHitMillis.clear();
        notifyUntil.clear();
    }

    /** Rebuilds settings and state from disk. */
    public void reload() {
        reloadConfig();
        if (marks != null) {
            marks.clearAll();
        }
        buildState();
    }

    private void buildState() {
        this.settings = new Settings(getConfig());
        this.wrathItem = new WrathItem(settings);
        this.cooldowns = new CooldownManager();
        this.marks = new MarkManager(settings);
        this.ruin = new RuinManager(settings.ruinMaxStacks, settings.ruinDecayTicks);
        this.ruin.setCollapseHandler(this::playRuinCollapse);
    }

    /** The burst of black particles when accumulated Ruin caves in. */
    private void playRuinCollapse(Player player, int lostStacks) {
        Location core = player.getLocation().add(0.0D, 1.0D, 0.0D);
        Sfx.collapse(core, 0.5F + lostStacks * 0.12F);
        int density = 12 + lostStacks * 9;
        for (int i = 0; i < density; i++) {
            Vector direction = Fx.randomUnit().multiply(Fx.random(0.1D, 0.45D));
            direction.setY(direction.getY() * 0.5D - 0.08D);
            Fx.dust(core.clone(), Fx.chance(0.9D) ? settings.black : settings.offWhite, 1.5F, direction);
        }
        for (int i = 0; i < lostStacks; i++) {
            Fx.square(core, 0.4D + i * 0.18D, settings.black, 1.4F, 4, new Vector(0.0D, -0.08D, 0.0D));
        }
    }

    public Settings settings() {
        return settings;
    }

    public WrathItem wrathItem() {
        return wrathItem;
    }

    public CooldownManager cooldowns() {
        return cooldowns;
    }

    public RuinManager ruin() {
        return ruin;
    }

    public MarkManager marks() {
        return marks;
    }

    public Ravage ravage() {
        return ravage;
    }

    public FearOfTheHunt fearOfTheHunt() {
        return fearOfTheHunt;
    }

    public DeadlyPursuit deadlyPursuit() {
        return deadlyPursuit;
    }

    public Bloodlust bloodlust() {
        return bloodlust;
    }

    /** Records that an axe hit landed, so a swing in the same tick is not read as a miss. */
    public void recordHit(UUID player) {
        lastHitMillis.put(player, System.currentTimeMillis());
    }

    public long lastHit(UUID player) {
        return lastHitMillis.getOrDefault(player, 0L);
    }

    /** Sends a short action bar notice and suppresses the Ruin readout while it shows. */
    public void notify(Player player, Component message) {
        player.sendActionBar(message);
        notifyUntil.put(player.getUniqueId(), System.currentTimeMillis() + 1200L);
    }

    public boolean isNotifying(UUID player) {
        Long until = notifyUntil.get(player);
        return until != null && until > System.currentTimeMillis();
    }

    public void forget(UUID player) {
        lastHitMillis.remove(player);
        notifyUntil.remove(player);
        cooldowns.clear(player);
        ruin.clear(player);
        marks.remove(player);
    }
}

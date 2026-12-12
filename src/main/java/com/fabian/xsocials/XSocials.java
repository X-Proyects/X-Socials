package com.fabian.xsocials;

import com.fabian.xapi.XAPI;
import com.fabian.xapi.colors.TextUtil;
import com.fabian.xapi.config.ConfigManager;
import com.fabian.xapi.listeners.CommandFilterListener;
import com.fabian.xapi.metrics.Metrics;
import com.fabian.xapi.update.UpdateChecker;
import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.bootstrap.XAPIBootstrapper;
import com.fabian.xsocials.commands.SocialsCommand;
import com.fabian.xsocials.hooks.XSocialsExpansion;
import com.fabian.xsocials.listeners.PlayerJoinListener;
import com.fabian.xsocials.managers.BroadcastManager;
import com.fabian.xsocials.managers.GUIManager;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.managers.SocialManager;
import com.fabian.xsocials.managers.StatsManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Locale;

public class XSocials extends JavaPlugin {

    private static final int SPIGOT_RESOURCE_ID = 132425;
    private static final int BSTATS_PLUGIN_ID = 24072;

    private static XSocials instance;
    private boolean xapiReady = false;

    private DebugLogger.Context debugLogger;
    private ConfigManager configManager;
    private LanguageManager languageManager;
    private SocialManager socialManager;
    private GUIManager guiManager;
    private BroadcastManager broadcastManager;
    private StatsManager statsManager;
    private Metrics metrics;
    private UpdateChecker updateChecker;
    private CommandFilterListener commandFilterListener;

    @Override
    public void onLoad() {
        instance = this;
        this.xapiReady = XAPIBootstrapper.ensurePresent(this);
        if (xapiReady) {
            try {
                XAPI.init(this);
                XAPI.loadAdventureLibraries();
            } catch (Throwable t) {
                logWarning("Could not pre-load Adventure libraries via X-API: " + t.getMessage());
            }
        }
    }

    @Override
    public void onEnable() {
        instance = this;

        if (!xapiReady) {
            this.xapiReady = XAPIBootstrapper.ensurePresentOnEnable(this);
        }
        if (!xapiReady) {
            getLogger().severe("X-API is required to run X-Socials. Please restart the server if X-API was just installed.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        try {
            XAPI.init(this);
            XAPI.loadAdventureLibraries();
        } catch (Throwable t) {
            logWarning("Could not load Adventure libraries via X-API: " + t.getMessage());
        }

        this.debugLogger = XAPI.createDebugLogger(this, "X-Socials");

        try {
            this.configManager = XAPI.createConfigManager(this, "code");
            this.debugLogger.setDebug(getConfig().getBoolean("debug", false));
            debugLogger.debug("Config", "ConfigManager initialized via X-API");

            this.languageManager = new LanguageManager(this);
            debugLogger.debug("Config", "LanguageManager initialized via X-API");
        } catch (Exception e) {
            debugLogger.debug("Config", "Failed to initialize config/language managers", e);
            e.printStackTrace();
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        try {
            debugLogger.debug("Init", "Initializing remaining managers...");
            this.socialManager = new SocialManager(this);
            debugLogger.debug("Init", "SocialManager initialized");
            this.statsManager = new StatsManager(this);
            debugLogger.debug("Init", "StatsManager initialized");
            this.guiManager = new GUIManager(this);
            debugLogger.debug("Init", "GUIManager initialized");
            this.broadcastManager = new BroadcastManager(this);
            debugLogger.debug("Init", "BroadcastManager initialized");

            debugLogger.debug("Command", "Registering commands...");
            registerCommands();

            Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this), this);
            this.commandFilterListener = new CommandFilterListener(
                    this,
                    Arrays.asList("xsocials", "x-socials"),
                    false, false, false, false,
                    null,
                    () -> null
            );
            debugLogger.debug("Init", "Commands and listeners registered");

            if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                debugLogger.debug("PAPI", "PlaceholderAPI found, registering expansion");
                new XSocialsExpansion(this).register();
            } else {
                debugLogger.debug("PAPI", "PlaceholderAPI not found, skipping expansion");
            }

        } catch (Exception e) {
            debugLogger.debug("Init", "Failed to initialize managers", e);
            e.printStackTrace();
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        if (getConfig().getBoolean("updates.check", true)) {
            debugLogger.debug("Update", "Update checker enabled via X-API");
            this.updateChecker = XAPI.createUpdateChecker(this, SPIGOT_RESOURCE_ID, key -> languageManager.getRawForUpdater(key));
            this.updateChecker.checkForUpdates();
        }

        setupMetrics();

        Bukkit.getConsoleSender().sendMessage(TextUtil.translateColors(
                "&8[&bX-Socials&8] &7----------------------------------------------"));
        Bukkit.getConsoleSender().sendMessage(TextUtil.translateColors(
                "&8[&bX-Socials&8]   &aEnabled v" + getDescription().getVersion() + "! Socials are ready."));
        Bukkit.getConsoleSender().sendMessage(TextUtil.translateColors(
                "&8[&bX-Socials&8]   &7Language: &f" + getConfig().getString("language", "EN").toUpperCase(Locale.ROOT)));
        Bukkit.getConsoleSender().sendMessage(TextUtil.translateColors(
                "&8[&bX-Socials&8] &7----------------------------------------------"));
    }

    @Override
    public void onDisable() {
        if (!xapiReady) {
            return;
        }

        if (debugLogger != null) {
            debugLogger.debug("Init", "Plugin disabling...");
        }

        if (broadcastManager != null) {
            broadcastManager.shutdown();
        }
        if (guiManager != null) {
            guiManager.shutdown();
        }
        if (socialManager != null) {
            socialManager.unregisterSocialCommands();
        }
        if (commandFilterListener != null) {
            try {
                commandFilterListener.unregister();
            } catch (Throwable ignored) {
            }
            commandFilterListener = null;
        }
        if (metrics != null) {
            try {
                metrics.shutdown();
            } catch (Throwable ignored) {
            }
            metrics = null;
        }
        try {
            DebugLogger.unregister(this);
        } catch (Throwable ignored) {
        }

        Bukkit.getConsoleSender().sendMessage(TextUtil.translateColors(
                "&8[&bX-Socials&8] &7----------------------------------------------"));
        Bukkit.getConsoleSender().sendMessage(TextUtil.translateColors(
                "&8[&bX-Socials&8]   &cDisabled v" + getDescription().getVersion() + "! Out."));
        Bukkit.getConsoleSender().sendMessage(TextUtil.translateColors(
                "&8[&bX-Socials&8] &7----------------------------------------------"));
    }

    private void setupMetrics() {
        if (getConfig().getBoolean("metrics", true)) {
            try {
                this.metrics = XAPI.createMetrics(this, BSTATS_PLUGIN_ID);
                this.metrics.addCustomChart(new Metrics.SingleLineChart("total_uses", () -> statsManager.getTotalUses()));
                this.metrics.addCustomChart(new Metrics.SimpleBarChart("social_uses", statsManager::getAllSocialUses));
            } catch (Exception e) {
                logWarning("Could not start bStats Metrics: " + e.getMessage());
            }
        }
    }

    public void logInfo(String message) {
        getLogger().info(message);
    }

    public void logWarning(String message) {
        getLogger().warning(message);
    }

    public void logError(String message) {
        getLogger().severe(message);
    }

    private void registerCommands() {
        SocialsCommand socialsCommand = new SocialsCommand(this);
        PluginCommand mainCmd = getCommand("xsocials");
        if (mainCmd != null) {
            mainCmd.setExecutor(socialsCommand);
            mainCmd.setTabCompleter(socialsCommand);
        }
        PluginCommand playerMenuCmd = getCommand("socials");
        if (playerMenuCmd != null) {
            playerMenuCmd.setExecutor(socialsCommand);
            playerMenuCmd.setTabCompleter(socialsCommand);
        }
        socialManager.registerSocialCommands();
    }

    public void reload() {
        debugLogger.debug("Reload", "Starting full plugin reload...");
        configManager.reload();
        debugLogger.setDebug(getConfig().getBoolean("debug", false));
        debugLogger.debug("Reload", "Config reloaded");

        languageManager.reload();
        debugLogger.debug("Reload", "LanguageManager reloaded");

        socialManager.reload();
        debugLogger.debug("Reload", "SocialManager reloaded");

        broadcastManager.reload();
        debugLogger.debug("Reload", "BroadcastManager reloaded");

        statsManager.reload();
        debugLogger.debug("Reload", "StatsManager reloaded");
        debugLogger.debug("Reload", "Full reload complete");
    }

    public static XSocials getInstance() {
        return instance;
    }

    public DebugLogger.Context getDebugLogger() {
        return debugLogger;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    public SocialManager getSocialManager() {
        return socialManager;
    }

    public GUIManager getGUIManager() {
        return guiManager;
    }

    public BroadcastManager getBroadcastManager() {
        return broadcastManager;
    }

    public StatsManager getStatsManager() {
        return statsManager;
    }

    public UpdateChecker getUpdateChecker() {
        return updateChecker;
    }
}
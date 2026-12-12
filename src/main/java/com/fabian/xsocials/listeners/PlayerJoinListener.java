package com.fabian.xsocials.listeners;

import com.fabian.xapi.update.UpdateChecker;
import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerJoinListener implements Listener {

    private final XSocials plugin;
    private final DebugLogger.Context debug;

    public PlayerJoinListener(XSocials plugin) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.isOp() && !player.hasPermission("xsocials.admin")) {
            return;
        }
        if (!plugin.getConfig().getBoolean("updates.notify-on-join", true)) {
            return;
        }

        UpdateChecker updateChecker = plugin.getUpdateChecker();
        if (updateChecker == null || !updateChecker.isUpdateAvailable()) {
            return;
        }

        debug.debug("UpdateListener", "Notifying admin " + player.getName() + " about update");
        LanguageManager lang = plugin.getLanguageManager();
        String current = plugin.getDescription().getVersion();
        String latest = updateChecker.getLatestVersion();
        String url = updateChecker.getDownloadUrl();

        String availMsg = lang.getMessage(player, "update-available", current, latest)
                .replace("%current%", current)
                .replace("%latest%", latest != null ? latest : "?");
        String downloadMsg = lang.getMessage(player, "update-download", url)
                .replace("%url%", url);

        ColorUtils.send(player, lang.getPrefix() + " " + availMsg);
        ColorUtils.send(player, lang.getPrefix() + " " + downloadMsg);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (plugin.getStatsManager() != null) {
            plugin.getStatsManager().clearCooldowns(player.getUniqueId());
        }
        if (plugin.getGUIManager() != null) {
            plugin.getGUIManager().cleanupPlayer(player.getUniqueId());
        }
        if (player.getUniqueId().equals(debug.getDebugPlayer())) {
            debug.setDebugPlayer(null);
        }
    }
}

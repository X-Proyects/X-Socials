package com.fabian.xsocials.managers;

import com.fabian.xapi.XAPI;
import com.fabian.xapi.input.ChatInputManager;
import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.menus.AdminSocialsMenu;
import com.fabian.xsocials.menus.ConfirmDeleteMenu;
import com.fabian.xsocials.menus.GlobalSettingsMenu;
import com.fabian.xsocials.menus.PlayerSocialsMenu;
import com.fabian.xsocials.menus.SocialEditorMenu;
import com.fabian.xsocials.menus.StatsMenu;
import com.fabian.xsocials.models.SocialNetwork;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GUIManager {

    private final XSocials plugin;
    private final DebugLogger.Context debug;
    private final ChatInputManager chatInputManager;
    private final Map<UUID, SocialNetworkEditorSession> editorSessions = new ConcurrentHashMap<>();
    private final Map<UUID, Long> closeConfirmTimestamps = new ConcurrentHashMap<>();

    public GUIManager(XSocials plugin) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
        this.chatInputManager = XAPI.createChatInputManager(plugin);
        XAPI.registerMenuListener(plugin);
    }

    public void openPlayerMenu(Player player) {
        if (player == null) return;
        debug.debug("GUIManager", "Opening player socials menu for " + player.getName());
        new PlayerSocialsMenu(plugin, player).open(player);
    }

    public void openMainGUI(Player player) {
        if (player == null) return;
        debug.debug("GUIManager", "Opening admin main GUI for " + player.getName());
        new AdminSocialsMenu(plugin, this, player).open(player);
    }

    public void openStatsMenu(Player player) {
        if (player == null) return;
        debug.debug("GUIManager", "Opening stats GUI for " + player.getName());
        new StatsMenu(plugin, this, player).open(player);
    }

    public void openSettingsMenu(Player player) {
        if (player == null) return;
        debug.debug("GUIManager", "Opening global settings GUI for " + player.getName());
        new GlobalSettingsMenu(plugin, this, player).open(player);
    }

    public void openEditor(Player player, String socialName) {
        if (player == null || socialName == null) return;
        debug.debug("GUIManager", "Opening editor for '" + socialName + "' for " + player.getName());

        SocialNetwork social = plugin.getSocialManager().getSocialNetworkByName(socialName);
        if (social == null) {
            ColorUtils.send(player, plugin.getLanguageManager().getMessage("gui-error-not-found"));
            return;
        }

        File file = plugin.getSocialManager().getSocialFile(social.getName());
        if (file == null) {
            ColorUtils.send(player, plugin.getLanguageManager().getMessage("gui-error-file-not-found"));
            return;
        }

        SocialNetworkEditorSession session = editorSessions.computeIfAbsent(
                player.getUniqueId(),
                k -> new SocialNetworkEditorSession(plugin, social, file)
        );
        new SocialEditorMenu(plugin, this, player, session).open(player);
    }

    public void openConfirmDelete(Player player, String socialName) {
        if (player == null || socialName == null) return;
        SocialNetwork social = plugin.getSocialManager().getSocialNetworkByName(socialName);
        if (social == null) {
            ColorUtils.send(player, plugin.getLanguageManager().getMessage("gui-error-not-found"));
            player.closeInventory();
            return;
        }
        new ConfirmDeleteMenu(plugin, this, player, social).open(player);
    }

    public ChatInputManager getChatInputManager() {
        return chatInputManager;
    }

    public boolean hasSession(UUID uuid) {
        return uuid != null && editorSessions.containsKey(uuid);
    }

    public Long getCloseConfirmTimestamp(UUID uuid) {
        return uuid != null ? closeConfirmTimestamps.get(uuid) : null;
    }

    public void setCloseConfirmTimestamp(UUID uuid, long timestamp) {
        if (uuid != null) {
            closeConfirmTimestamps.put(uuid, timestamp);
        }
    }

    public void cleanupPlayer(UUID uuid) {
        if (uuid == null) return;
        editorSessions.remove(uuid);
        closeConfirmTimestamps.remove(uuid);
    }

    public void shutdown() {
        chatInputManager.unregister();
        editorSessions.clear();
        closeConfirmTimestamps.clear();
    }
}

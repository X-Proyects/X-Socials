package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.Menu;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.GUIManager;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.models.SocialNetwork;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

import java.io.File;

/**
 * Confirmation menu before permanently deleting a social network YAML file.
 */
public final class ConfirmDeleteMenu extends Menu {

    private final XSocials plugin;
    private final GUIManager guiManager;
    private final SocialNetwork social;

    public ConfirmDeleteMenu(XSocials plugin, GUIManager guiManager, Player viewer, SocialNetwork social) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
        this.social = social;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-confirm-delete-title");
    }

    @Override
    public int getSize() {
        return 27;
    }

    @Override
    public void setMenuItems() {
        MenuHelper.fillAlternatingBorders(this, getSize());
        LanguageManager lang = plugin.getLanguageManager();

        setItem(11, ItemBuilder.of(Material.EMERALD_BLOCK)
                .name(lang.getMessage("gui-item-confirm-name"))
                .lore("&7Permanently delete &c" + social.getName() + ".yml")
                .build());

        setItem(13, ItemBuilder.of(MenuHelper.resolveSocialItem(social))
                .name(ChatColor.RED + social.getName())
                .build());

        setItem(15, ItemBuilder.of(Material.REDSTONE_BLOCK)
                .name(lang.getMessage("gui-item-cancel-name"))
                .lore("&7Return to editor")
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        LanguageManager lang = plugin.getLanguageManager();

        if (event.getRawSlot() == 11) {
            MenuHelper.playSuccess(player);
            File file = plugin.getSocialManager().getSocialFile(social.getName());
            if (file != null && file.delete()) {
                ColorUtils.send(player, lang.getPrefix() + " " + lang.getMessage("gui-message-deleted"));
                plugin.getSocialManager().reload();
            }
            guiManager.cleanupPlayer(player.getUniqueId());
            setSuppressNextClose(true);
            guiManager.openMainGUI(player);
        } else if (event.getRawSlot() == 15) {
            MenuHelper.playClick(player);
            setSuppressNextClose(true);
            guiManager.openEditor(player, social.getName());
        }
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player) {
            guiManager.cleanupPlayer(event.getPlayer().getUniqueId());
        }
    }
}

package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.PaginatedMenu;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.GUIManager;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.managers.SocialNetworkEditorSession;
import com.fabian.xsocials.models.SocialNetwork;
import com.fabian.xsocials.utils.ColorUtils;
import com.fabian.xsocials.utils.ConfigUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Admin main dashboard (/xsocials -gui): displays all social networks (enabled and disabled),
 * quick-toggle, player preview, analytics, global settings, reload, and creation.
 */
public final class AdminSocialsMenu extends PaginatedMenu {

    private final XSocials plugin;
    private final GUIManager guiManager;

    public AdminSocialsMenu(XSocials plugin, GUIManager guiManager, Player viewer) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-main-title");
    }

    @Override
    public int getSize() {
        return 54;
    }

    @Override
    protected void setDecorations() {
        MenuHelper.fillAlternatingBorders(this, getSize());
    }

    @Override
    protected List<MenuItem> getEntries() {
        LanguageManager lang = plugin.getLanguageManager();
        List<MenuItem> items = new ArrayList<>();

        for (SocialNetwork social : plugin.getSocialManager().getAllSocialNetworks()) {
            int uses = plugin.getStatsManager().getSocialUses(social.getName());
            int rewardCount = social.getRewardCommands() != null ? social.getRewardCommands().size() : 0;
            String status = social.isEnabled() ? "&aENABLED" : "&cDISABLED";

            List<String> lore = new ArrayList<>();
            lore.add("&7Status: " + status);
            lore.add(lang.getMessage("gui-item-social-command", social.getCommand()));
            lore.add(lang.getMessage("gui-item-social-link", social.getLink()));
            lore.add("&7Uses: &b" + uses + " &8| &7Rewards: &6" + rewardCount);
            lore.add("");
            lore.add(lang.getMessage("gui-item-social-edit"));
            lore.add("&bRight-Click &7to toggle " + (social.isEnabled() ? "&cDisable" : "&aEnable"));
            lore.add("&dShift-Right-Click &7to preview in chat");

            ItemBuilder builder = ItemBuilder.of(MenuHelper.resolveSocialItem(social))
                    .name((social.isEnabled() ? "&b&l" : "&7&l") + social.getName())
                    .lore(lore)
                    .hideAllFlags();
            if (social.isEnabled()) {
                builder.glow();
            }

            final SocialNetwork target = social;
            items.add(MenuItem.of(builder.build(), event -> {
                if (!(event.getWhoClicked() instanceof Player)) return;
                Player clicker = (Player) event.getWhoClicked();
                MenuHelper.playClick(clicker);

                if (event.getClick() == ClickType.SHIFT_RIGHT) {
                    clicker.closeInventory();
                    SocialNetworkEditorSession previewSession = new SocialNetworkEditorSession(plugin, target,
                            plugin.getSocialManager().getSocialFile(target.getName()));
                    plugin.getSocialManager().executeSocialCommand(clicker, previewSession.toPreviewSnapshot());
                    return;
                }

                if (event.isRightClick()) {
                    File file = plugin.getSocialManager().getSocialFile(target.getName());
                    if (file != null && file.exists()) {
                        ConfigUtils.updateBoolean(file, "enabled", !target.isEnabled());
                        plugin.getSocialManager().reload();
                        MenuHelper.playSuccess(clicker);
                        setSuppressNextClose(true);
                        guiManager.openMainGUI(clicker);
                    }
                    return;
                }

                setSuppressNextClose(true);
                guiManager.openEditor(clicker, target.getName());
            }));
        }
        return items;
    }

    @Override
    protected void onAfterRender() {
        LanguageManager lang = plugin.getLanguageManager();

        // Slot 45: Preview Player Menu
        ItemStack previewBtn = ItemBuilder.of(MenuHelper.mat("ENDER_EYE", "EYE_OF_ENDER"))
                .name("&b&lPlayer Menu Preview")
                .lore("&7See what regular players see", "&7when running /socials or /xs menu.", "", "&e▸ Click to preview")
                .build();
        setItem(45, previewBtn, event -> {
            if (event.getWhoClicked() instanceof Player) {
                Player clicker = (Player) event.getWhoClicked();
                MenuHelper.playClick(clicker);
                setSuppressNextClose(true);
                guiManager.openPlayerMenu(clicker);
            }
        });

        // Slot 47: Global Settings
        ItemStack settingsBtn = ItemBuilder.of(MenuHelper.mat("COMPARATOR", "REDSTONE_COMPARATOR"))
                .name("&e&lGlobal Settings")
                .lore("&7Configure language, broadcasts,", "&7global rewards, cooldown & debug.", "", "&e▸ Click to configure")
                .build();
        setItem(47, settingsBtn, event -> {
            if (event.getWhoClicked() instanceof Player) {
                Player clicker = (Player) event.getWhoClicked();
                MenuHelper.playClick(clicker);
                setSuppressNextClose(true);
                guiManager.openSettingsMenu(clicker);
            }
        });

        // Slot 49: Create New Social
        ItemStack createBtn = ItemBuilder.of(Material.EMERALD_BLOCK)
                .name(lang.getMessage("gui-item-create-name"))
                .lore(lang.getMessage("gui-item-create-lore"))
                .build();
        setItem(49, createBtn, event -> {
            if (!(event.getWhoClicked() instanceof Player)) return;
            Player clicker = (Player) event.getWhoClicked();
            MenuHelper.playClick(clicker);
            setSuppressNextClose(true);
            clicker.closeInventory();

            String promptMsg = lang.getPrefix() + " " + lang.getMessage("chat-input-create");
            guiManager.getChatInputManager().prompt(clicker, promptMsg, "cancel", input -> {
                if (input == null || !input.matches("^[a-zA-Z0-9_]+$")) {
                    ColorUtils.send(clicker, lang.getMessage("chat-input-invalid-name"));
                    guiManager.openMainGUI(clicker);
                    return;
                }
                String socialName = input.toLowerCase(Locale.ROOT);
                SchedulerUtil.runAsync(plugin, () -> {
                    boolean created = plugin.getSocialManager().createNewSocial(socialName);
                    SchedulerUtil.runEntity(plugin, clicker, () -> {
                        if (!clicker.isOnline()) return;
                        if (created) {
                            plugin.getSocialManager().reload();
                        }
                        guiManager.openEditor(clicker, socialName);
                    });
                });
            }, () -> guiManager.openMainGUI(clicker));
        });

        // Slot 51: Analytics & Stats
        ItemStack statsBtn = ItemBuilder.of(Material.NETHER_STAR)
                .name("&6&lAnalytics & Stats")
                .lore(
                        "&7Total All-Time Uses: &b" + plugin.getStatsManager().getTotalUses(),
                        "&7Active Socials: &a" + countEnabled(),
                        "",
                        "&e▸ Click to view breakdown"
                )
                .build();
        setItem(51, statsBtn, event -> {
            if (event.getWhoClicked() instanceof Player) {
                Player clicker = (Player) event.getWhoClicked();
                MenuHelper.playClick(clicker);
                setSuppressNextClose(true);
                guiManager.openStatsMenu(clicker);
            }
        });

        // Slot 53: Reload Plugin
        ItemStack reloadBtn = ItemBuilder.of(MenuHelper.mat("CLOCK", "WATCH"))
                .name("&a&lReload Plugin")
                .lore("&7Reload config, messages, socials", "&7and broadcasts from disk.", "", "&e▸ Click to reload")
                .build();
        setItem(53, reloadBtn, event -> {
            if (event.getWhoClicked() instanceof Player) {
                Player clicker = (Player) event.getWhoClicked();
                plugin.reload();
                MenuHelper.playSuccess(clicker);
                ColorUtils.send(clicker, lang.getPrefix() + " " + lang.getMessage("config-reloaded"));
                setSuppressNextClose(true);
                guiManager.openMainGUI(clicker);
            }
        });
    }

    private int countEnabled() {
        int count = 0;
        for (SocialNetwork s : plugin.getSocialManager().getAllSocialNetworks()) {
            if (s.isEnabled()) count++;
        }
        return count;
    }
}

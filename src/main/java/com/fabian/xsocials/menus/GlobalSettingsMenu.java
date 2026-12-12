package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.Menu;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.GUIManager;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Interactive Global Settings GUI (/xs settings) to edit config.yml toggles and values in-game.
 */
public final class GlobalSettingsMenu extends Menu {

    private static final List<String> BROADCAST_TYPES = Arrays.asList("CHAT", "BOSSBAR", "ACTIONBAR", "CHAT, BOSSBAR", "ALL");
    private static final List<String> BOSSBAR_COLORS = Arrays.asList("BLUE", "GREEN", "PINK", "PURPLE", "RED", "YELLOW", "WHITE");

    private final XSocials plugin;
    private final GUIManager guiManager;
    private final Map<Integer, Runnable> slotActions = new HashMap<>();

    public GlobalSettingsMenu(XSocials plugin, GUIManager guiManager, Player viewer) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-settings-title");
    }

    @Override
    public int getSize() {
        return 45;
    }

    @Override
    public void setMenuItems() {
        slotActions.clear();
        MenuHelper.fillAlternatingBorders(this, getSize());

        boolean broadcastsEnabled = plugin.getConfig().getBoolean("broadcasts.enable", true);
        boolean broadcastsRandom = plugin.getConfig().getBoolean("broadcasts.random", false);
        long broadcastInterval = plugin.getConfig().getLong("broadcasts.interval", 300);
        String defaultBroadcastType = plugin.getConfig().getString("broadcasts.default-type", "CHAT");
        String bossbarColor = plugin.getConfig().getString("broadcasts.bossbar.color", "BLUE");
        boolean bossbarProgress = plugin.getConfig().getBoolean("broadcasts.bossbar.progress-animation", true);
        boolean rewardsEnabled = plugin.getConfig().getBoolean("rewards.enable", true);
        long globalCooldown = plugin.getConfig().getLong("cooldown.seconds", 0);
        boolean debugEnabled = plugin.getConfig().getBoolean("debug", false);
        boolean updateCheck = plugin.getConfig().getBoolean("updates.check", true);
        String currentLang = plugin.getLanguageManager().getCurrentLanguage();

        // Slot 10: Language cycle
        setAction(10, ItemBuilder.of(MenuHelper.mat("FILLED_MAP", "MAP", "PAPER"))
                .name("&b&lPlugin Language")
                .lore(
                        "&7Active: &e" + currentLang.toUpperCase(),
                        "&7Available: &f" + String.join(", ", plugin.getLanguageManager().getAvailableLanguages()),
                        "",
                        "&e▸ Click to switch language"
                )
                .build(), () -> {
            List<String> langs = plugin.getLanguageManager().getAvailableLanguages();
            if (!langs.isEmpty()) {
                int idx = langs.indexOf(currentLang);
                String next = langs.get((idx + 1) % langs.size());
                plugin.getConfigManager().setValuePreservingComments("language", next);
                plugin.reload();
                MenuHelper.playSuccess(viewer);
                refreshSelf();
            }
        });

        // Slot 11: Broadcasts Toggle
        setAction(11, ItemBuilder.of(MenuHelper.mat(broadcastsEnabled ? "LIME_DYE" : "GRAY_DYE", "INK_SACK"))
                .name("&e&lAuto-Broadcasts")
                .lore(
                        "&7Status: " + (broadcastsEnabled ? "&aENABLED" : "&cDISABLED"),
                        "",
                        "&e▸ Click to toggle"
                )
                .build(), () -> {
            plugin.getConfigManager().setValuePreservingComments("broadcasts.enable", !broadcastsEnabled);
            plugin.getBroadcastManager().reload();
            MenuHelper.playSuccess(viewer);
            refreshSelf();
        });

        // Slot 12: Broadcasts Mode (Sequential vs Random)
        setAction(12, ItemBuilder.of(MenuHelper.mat("REPEATER", "DIODE"))
                .name("&d&lBroadcast Order")
                .lore(
                        "&7Mode: " + (broadcastsRandom ? "&dRandom" : "&bSequential"),
                        "",
                        "&e▸ Click to switch mode"
                )
                .build(), () -> {
            plugin.getConfigManager().setValuePreservingComments("broadcasts.random", !broadcastsRandom);
            plugin.getBroadcastManager().reload();
            MenuHelper.playSuccess(viewer);
            refreshSelf();
        });

        // Slot 13: Broadcast Interval
        setAction(13, ItemBuilder.of(MenuHelper.mat("CLOCK", "WATCH"))
                .name("&e&lBroadcast Interval")
                .lore(
                        "&7Current: &f" + broadcastInterval + "s",
                        "",
                        "&e▸ Click to set seconds"
                )
                .build(), () -> promptInt("broadcasts.interval", "chat-input-interval", 1));

        // Slot 14: Global Rewards Toggle
        setAction(14, ItemBuilder.of(Material.GOLD_INGOT)
                .name("&6&lFirst-Visit Rewards")
                .lore(
                        "&7Status: " + (rewardsEnabled ? "&aENABLED" : "&cDISABLED"),
                        "&7Controls global first-click rewards.",
                        "",
                        "&e▸ Click to toggle"
                )
                .build(), () -> {
            plugin.getConfigManager().setValuePreservingComments("rewards.enable", !rewardsEnabled);
            MenuHelper.playSuccess(viewer);
            refreshSelf();
        });

        // Slot 15: Global Cooldown
        setAction(15, ItemBuilder.of(MenuHelper.mat("HOPPER", "BUCKET"))
                .name("&c&lGlobal Cooldown")
                .lore(
                        "&7Current: &f" + (globalCooldown > 0 ? globalCooldown + "s" : "Disabled (0s)"),
                        "&7Used when a social has cooldown 0.",
                        "",
                        "&e▸ Click to set seconds"
                )
                .build(), () -> promptInt("cooldown.seconds", "chat-input-cooldown", 0));

        // Slot 16: Update Checker + Debug toggle
        setAction(16, ItemBuilder.of(Material.REDSTONE_TORCH)
                .name("&c&lDebug & Updates")
                .lore(
                        "&7Debug Logs: " + (debugEnabled ? "&aON" : "&cOFF"),
                        "&7Update Check: " + (updateCheck ? "&aON" : "&cOFF"),
                        "",
                        "&eLeft-Click &7to toggle Debug",
                        "&bRight-Click &7to toggle Update Check"
                )
                .build(), null);

        // Slot 20: Default Broadcast Channel (CHAT / BOSSBAR / ACTIONBAR / ALL)
        setAction(20, ItemBuilder.of(MenuHelper.mat("BELL", "NOTE_BLOCK"))
                .name("&b&lDefault Broadcast Channel")
                .lore(
                        "&7Current: &e" + defaultBroadcastType,
                        "&7Used if an entry in broadcasts.yml",
                        "&7does not specify its own 'type'.",
                        "",
                        "&e▸ Click to cycle channel"
                )
                .build(), () -> {
            int idx = BROADCAST_TYPES.indexOf(defaultBroadcastType.toUpperCase());
            String next = BROADCAST_TYPES.get((idx + 1) % BROADCAST_TYPES.size());
            plugin.getConfigManager().setValuePreservingComments("broadcasts.default-type", next);
            plugin.getBroadcastManager().reload();
            MenuHelper.playSuccess(viewer);
            refreshSelf();
        });

        // Slot 22: BossBar Color & Progress Animation
        setAction(22, ItemBuilder.of(MenuHelper.mat("DRAGON_BREATH", "BLAZE_POWDER"))
                .name("&d&lBossBar Broadcast Style")
                .lore(
                        "&7Color: &b" + bossbarColor,
                        "&7Countdown Bar: " + (bossbarProgress ? "&aAnimated" : "&cStatic"),
                        "",
                        "&eLeft-Click &7to cycle Color",
                        "&bRight-Click &7to toggle Countdown Bar"
                )
                .build(), null);

        // Slot 40: Back
        setAction(40, ItemBuilder.of(Material.ARROW)
                .name(plugin.getLanguageManager().getMessage("gui-item-back-name"))
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            guiManager.openMainGUI(viewer);
        });
    }

    private void setAction(int slot, org.bukkit.inventory.ItemStack item, Runnable action) {
        setItem(slot, item);
        if (action != null) {
            slotActions.put(slot, action);
        }
    }

    private void refreshSelf() {
        setSuppressNextClose(true);
        open(viewer);
    }

    private void promptInt(String configKey, String messageKey, long minVal) {
        LanguageManager lang = plugin.getLanguageManager();
        MenuHelper.playClick(viewer);
        setSuppressNextClose(true);
        viewer.closeInventory();

        guiManager.getChatInputManager().prompt(viewer, lang.getPrefix() + " " + lang.getMessage(messageKey), "cancel", input -> {
            try {
                long parsed = Long.parseLong(input.trim());
                if (parsed < minVal) {
                    ColorUtils.send(viewer, lang.getPrefix() + " " + lang.getMessage("chat-input-invalid-number"));
                } else {
                    plugin.getConfigManager().setValuePreservingComments(configKey, parsed);
                    if (configKey.startsWith("broadcasts.")) {
                        plugin.getBroadcastManager().reload();
                    }
                    MenuHelper.playSuccess(viewer);
                }
            } catch (NumberFormatException e) {
                ColorUtils.send(viewer, lang.getPrefix() + " " + lang.getMessage("chat-input-invalid-number"));
            }
            guiManager.openSettingsMenu(viewer);
        }, () -> guiManager.openSettingsMenu(viewer));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        int slot = event.getRawSlot();
        if (slot == 16) {
            if (event.isRightClick()) {
                boolean current = plugin.getConfig().getBoolean("updates.check", true);
                plugin.getConfigManager().setValuePreservingComments("updates.check", !current);
            } else {
                boolean current = plugin.getConfig().getBoolean("debug", false);
                plugin.getConfigManager().setValuePreservingComments("debug", !current);
                if (plugin.getDebugLogger() != null) {
                    plugin.getDebugLogger().setDebug(!current);
                }
            }
            MenuHelper.playSuccess(viewer);
            refreshSelf();
            return;
        }
        if (slot == 22) {
            if (event.isRightClick()) {
                boolean current = plugin.getConfig().getBoolean("broadcasts.bossbar.progress-animation", true);
                plugin.getConfigManager().setValuePreservingComments("broadcasts.bossbar.progress-animation", !current);
            } else {
                String currentColor = plugin.getConfig().getString("broadcasts.bossbar.color", "BLUE").toUpperCase();
                int idx = BOSSBAR_COLORS.indexOf(currentColor);
                String nextColor = BOSSBAR_COLORS.get((idx + 1) % BOSSBAR_COLORS.size());
                plugin.getConfigManager().setValuePreservingComments("broadcasts.bossbar.color", nextColor);
            }
            plugin.getBroadcastManager().reload();
            MenuHelper.playSuccess(viewer);
            refreshSelf();
            return;
        }
        Runnable action = slotActions.get(slot);
        if (action != null) {
            action.run();
        }
    }
}

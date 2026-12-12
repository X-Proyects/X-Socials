package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.Menu;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.FileUtil;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.GUIManager;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.managers.SocialNetworkEditorSession;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Complete 45-slot social network editor menu linking to appearance, messages,
 * rewards, sound/title effects, aliases, cooldown, live preview, save, and delete.
 */
public final class SocialEditorMenu extends Menu {

    private final XSocials plugin;
    private final GUIManager guiManager;
    private final SocialNetworkEditorSession session;
    private final Map<Integer, Runnable> slotActions = new HashMap<>();

    public SocialEditorMenu(XSocials plugin, GUIManager guiManager, Player viewer, SocialNetworkEditorSession session) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
        this.session = session;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-editor-title", session.getOriginalName());
    }

    @Override
    public int getSize() {
        return 45;
    }

    @Override
    public void setMenuItems() {
        slotActions.clear();
        MenuHelper.fillAlternatingBorders(this, getSize());
        LanguageManager lang = plugin.getLanguageManager();

        // Slot 4: Info preview
        boolean dirty = session.hasChanges();
        ItemStack infoItem = ItemBuilder.of(MenuHelper.resolveSocialItem(session.getItemType(), session.getItemValue()))
                .name("&b&l" + session.getName() + (dirty ? " &e*" : ""))
                .lore(
                        lang.getMessage("gui-item-edit-info-lore"),
                        "&7Status: " + (session.isEnabled() ? "&aEnabled" : "&cDisabled"),
                        "&7Register Cmd: " + (session.isRegisterCommand() ? "&aYes" : "&cNo"),
                        dirty ? "&e⚠ Unsaved changes" : "&a✔ Up to date"
                )
                .hideAllFlags()
                .build();
        setItem(4, infoItem);

        // Row 1 (slots 10..16): Core Properties
        setActionItem(10, ItemBuilder.of(Material.PAPER)
                .name(lang.getMessage("gui-item-edit-command-name"))
                .lore(lang.getMessage("gui-item-edit-command-lore", session.getCommand()), "", "&e▸ Click to edit")
                .build(), () -> promptField("COMMAND", lang.getMessage("chat-input-command")));

        setActionItem(11, ItemBuilder.of(MenuHelper.mat("OAK_SIGN", "SIGN"))
                .name(lang.getMessage("gui-item-edit-name-name"))
                .lore(lang.getMessage("gui-item-edit-name-lore", session.getName()), "", "&e▸ Click to edit")
                .build(), () -> promptField("NAME", lang.getMessage("chat-input-name")));

        String permDisplay = session.getPermission().isEmpty() ? "None (Public)" : session.getPermission();
        setActionItem(12, ItemBuilder.of(Material.NAME_TAG)
                .name(lang.getMessage("gui-item-edit-permission-name"))
                .lore(lang.getMessage("gui-item-edit-permission-lore", permDisplay), "", "&e▸ Click to edit")
                .build(), () -> promptField("PERMISSION", lang.getMessage("chat-input-permission")));

        setActionItem(13, ItemBuilder.of(Material.BOOK)
                .name(lang.getMessage("gui-item-edit-link-name"))
                .lore(lang.getMessage("gui-item-edit-link-lore", session.getLink()), "", "&e▸ Click to edit")
                .build(), () -> promptField("LINK", lang.getMessage("chat-input-link")));

        String hoverDisplay = session.getHover().isEmpty() ? "None" : session.getHover();
        setActionItem(14, ItemBuilder.of(Material.FEATHER)
                .name(lang.getMessage("gui-item-edit-hover-name"))
                .lore(lang.getMessage("gui-item-edit-hover-lore", hoverDisplay), "", "&e▸ Click to edit")
                .build(), () -> promptField("HOVER", lang.getMessage("chat-input-hover")));

        setActionItem(15, ItemBuilder.of(MenuHelper.mat(session.isEnabled() ? "LIME_DYE" : "GRAY_DYE", "INK_SACK"))
                .name("&eToggle Enabled")
                .lore(
                        "&7Current: " + (session.isEnabled() ? "&aENABLED" : "&cDISABLED"),
                        "&7Controls if players can use it.",
                        "",
                        "&e▸ Click to toggle"
                )
                .build(), () -> {
            session.setEnabled(!session.isEnabled());
            MenuHelper.playSuccess(viewer);
            reopenSelf();
        });

        setActionItem(16, ItemBuilder.of(MenuHelper.mat("REPEATER", "DIODE"))
                .name("&eToggle /" + session.getCommand() + " Command")
                .lore(
                        "&7Register Command: " + (session.isRegisterCommand() ? "&aYES" : "&cNO"),
                        "&7If NO, only usable via /xs or GUI.",
                        "",
                        "&e▸ Click to toggle"
                )
                .build(), () -> {
            session.setRegisterCommand(!session.isRegisterCommand());
            MenuHelper.playSuccess(viewer);
            reopenSelf();
        });

        // Row 2 (slots 19..25): Sub-Menus & Testing
        setActionItem(19, ItemBuilder.of(MenuHelper.mat("ITEM_FRAME", "PAINTING"))
                .name("&bEdit GUI Icon")
                .lore(
                        "&7Type: &f" + session.getItemType(),
                        "&7Value: &f" + session.getItemValue(),
                        "",
                        "&e▸ Click to customize icon"
                )
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            new IconEditorMenu(plugin, guiManager, viewer, session).open(viewer);
        });

        setActionItem(20, ItemBuilder.of(MenuHelper.mat("WRITABLE_BOOK", "BOOK_AND_QUILL", "BOOK"))
                .name("&aEdit Chat Messages")
                .lore(
                        "&7Lines: &f" + session.getMessages().size(),
                        "",
                        "&e▸ Click to edit lines"
                )
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            new MessagesEditorMenu(plugin, guiManager, viewer, session).open(viewer);
        });

        setActionItem(21, ItemBuilder.of(Material.GOLD_INGOT)
                .name(lang.getMessage("gui-item-edit-rewards-name"))
                .lore(
                        "&7Reward Commands: &f" + session.getRewardCommands().size(),
                        "",
                        "&e▸ Click to edit rewards"
                )
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            new RewardsEditorMenu(plugin, guiManager, viewer, session).open(viewer);
        });

        setActionItem(22, ItemBuilder.of(Material.NOTE_BLOCK)
                .name("&dEdit Sound & Title")
                .lore(
                        "&7Sound: &f" + (session.getSound().isEmpty() ? "None" : session.getSound()),
                        "&7Title: " + (session.isShowTitle() ? "&aEnabled" : "&cDisabled"),
                        "",
                        "&e▸ Click to configure"
                )
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            new EffectsEditorMenu(plugin, guiManager, viewer, session).open(viewer);
        });

        setActionItem(23, ItemBuilder.of(MenuHelper.mat("COMMAND_BLOCK", "PAPER"))
                .name("&eEdit Aliases")
                .lore(
                        "&7Aliases: &f" + (session.getAliases().isEmpty() ? "None" : String.join(", ", session.getAliases())),
                        "",
                        "&e▸ Click to manage aliases"
                )
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            new AliasesEditorMenu(plugin, guiManager, viewer, session).open(viewer);
        });

        setActionItem(24, ItemBuilder.of(MenuHelper.mat("CLOCK", "WATCH"))
                .name("&6Edit Cooldown")
                .lore(
                        "&7Current: &f" + (session.getCooldownSeconds() > 0 ? session.getCooldownSeconds() + "s" : "Uses Global"),
                        "",
                        "&e▸ Click to set seconds"
                )
                .build(), () -> promptField("COOLDOWN", lang.getMessage("chat-input-cooldown")));

        setActionItem(25, ItemBuilder.of(Material.ENDER_PEARL)
                .name("&b&lTest / Preview")
                .lore("&7Preview this social command in", "&7chat with your unsaved changes.", "", "&e▸ Click to test")
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            viewer.closeInventory();
            plugin.getSocialManager().executeSocialCommand(viewer, session.toPreviewSnapshot());
            SchedulerUtil.runEntityDelayed(plugin, viewer, () -> {
                if (viewer.isOnline()) {
                    guiManager.openEditor(viewer, session.getOriginalName());
                }
            }, 40L);
        });

        // Bottom Row: Back, Save, Delete
        setActionItem(37, ItemBuilder.of(Material.ARROW)
                .name(lang.getMessage("gui-item-back-name"))
                .build(), this::handleBackAction);

        setActionItem(40, ItemBuilder.of(Material.EMERALD)
                .name(lang.getMessage("gui-item-save-name"))
                .lore(lang.getMessage("gui-item-save-lore"))
                .glow(dirty)
                .build(), () -> {
            session.save();
            MenuHelper.playSuccess(viewer);
            ColorUtils.send(viewer, lang.getPrefix() + " " + lang.getMessage("chat-input-saved"));
            guiManager.cleanupPlayer(viewer.getUniqueId());
            setSuppressNextClose(true);
            guiManager.openMainGUI(viewer);
        });

        setActionItem(43, ItemBuilder.of(Material.BARRIER)
                .name(lang.getMessage("gui-item-delete-name"))
                .lore(lang.getMessage("gui-item-delete-lore"))
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            guiManager.openConfirmDelete(viewer, session.getOriginalName());
        });
    }

    private void setActionItem(int slot, ItemStack item, Runnable action) {
        setItem(slot, item);
        slotActions.put(slot, action);
    }

    private void reopenSelf() {
        setSuppressNextClose(true);
        open(viewer);
    }

    private void promptField(String field, String promptText) {
        LanguageManager lang = plugin.getLanguageManager();
        MenuHelper.playClick(viewer);
        setSuppressNextClose(true);
        viewer.closeInventory();

        guiManager.getChatInputManager().prompt(viewer, lang.getPrefix() + " " + promptText, "cancel", message -> {
            if (message != null) {
                switch (field) {
                    case "COMMAND":
                        String cmd = message.trim().split(" ")[0];
                        if (cmd.startsWith("/")) {
                            cmd = cmd.substring(1);
                        }
                        if (!cmd.isEmpty()) {
                            session.setCommand(cmd);
                        }
                        break;
                    case "NAME":
                        String safe = FileUtil.sanitizeFileName(message);
                        if (safe != null && safe.matches("^[a-zA-Z0-9_-]+$")) {
                            session.setName(safe);
                        } else {
                            ColorUtils.send(viewer, lang.getMessage("chat-input-invalid-name"));
                        }
                        break;
                    case "PERMISSION":
                        session.setPermission(message.equalsIgnoreCase("none") ? "" : message.trim());
                        break;
                    case "LINK":
                        session.setLink(message.trim());
                        break;
                    case "HOVER":
                        session.setHover(message);
                        break;
                    case "COOLDOWN":
                        try {
                            long sec = Long.parseLong(message.trim());
                            if (sec >= 0) {
                                session.setCooldownSeconds(sec);
                            } else {
                                ColorUtils.send(viewer, lang.getPrefix() + " " + lang.getMessage("chat-input-invalid-number"));
                            }
                        } catch (NumberFormatException e) {
                            ColorUtils.send(viewer, lang.getPrefix() + " " + lang.getMessage("chat-input-invalid-number"));
                        }
                        break;
                }
            }
            guiManager.openEditor(viewer, session.getOriginalName());
        }, () -> guiManager.openEditor(viewer, session.getOriginalName()));
    }

    private void handleBackAction() {
        LanguageManager lang = plugin.getLanguageManager();
        MenuHelper.playClick(viewer);
        if (session.hasChanges()) {
            long now = System.currentTimeMillis();
            Long lastClose = guiManager.getCloseConfirmTimestamp(viewer.getUniqueId());
            int delaySec = plugin.getConfig().getInt("editor.confirm-close-delay", 5);

            if (delaySec <= 0 || (lastClose != null && (now - lastClose) < delaySec * 1000L)) {
                guiManager.cleanupPlayer(viewer.getUniqueId());
                ColorUtils.send(viewer, lang.getPrefix() + " " + lang.getMessage("gui-changes-discarded"));
                setSuppressNextClose(true);
                guiManager.openMainGUI(viewer);
            } else {
                guiManager.setCloseConfirmTimestamp(viewer.getUniqueId(), now);
                ColorUtils.send(viewer, lang.getPrefix() + " " + lang.getMessage("gui-unsaved-warning"));
            }
        } else {
            guiManager.cleanupPlayer(viewer.getUniqueId());
            setSuppressNextClose(true);
            guiManager.openMainGUI(viewer);
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        Runnable action = slotActions.get(event.getRawSlot());
        if (action != null) {
            action.run();
        }
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) return;
        Player player = (Player) event.getPlayer();
        if (guiManager.getChatInputManager().isWaiting(player)) return;
        if (!guiManager.hasSession(player.getUniqueId())) return;

        LanguageManager lang = plugin.getLanguageManager();
        if (session.hasChanges()) {
            long now = System.currentTimeMillis();
            Long lastClose = guiManager.getCloseConfirmTimestamp(player.getUniqueId());
            int delaySec = plugin.getConfig().getInt("editor.confirm-close-delay", 5);

            if (delaySec <= 0 || (lastClose != null && (now - lastClose) < delaySec * 1000L)) {
                guiManager.cleanupPlayer(player.getUniqueId());
                ColorUtils.send(player, lang.getPrefix() + " " + lang.getMessage("gui-changes-discarded"));
            } else {
                guiManager.setCloseConfirmTimestamp(player.getUniqueId(), now);
                ColorUtils.send(player, lang.getPrefix() + " " + lang.getMessage("gui-unsaved-warning"));
                SchedulerUtil.runEntity(plugin, player, () -> {
                    if (player.isOnline()) {
                        guiManager.openEditor(player, session.getOriginalName());
                    }
                });
            }
        } else {
            guiManager.cleanupPlayer(player.getUniqueId());
        }
    }
}

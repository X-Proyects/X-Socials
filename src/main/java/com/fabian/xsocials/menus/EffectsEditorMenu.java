package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.Menu;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xapi.utils.SoundUtil;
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
 * Sound & Title effects editor with presets, volume/pitch controls, and live test buttons.
 */
public final class EffectsEditorMenu extends Menu {

    private static final String[] SOUND_PRESETS = {
            "ENTITY_PLAYER_LEVELUP",
            "UI_BUTTON_CLICK",
            "ENTITY_EXPERIENCE_ORB_PICKUP",
            "BLOCK_NOTE_BLOCK_PLING"
    };

    private final XSocials plugin;
    private final GUIManager guiManager;
    private final SocialNetworkEditorSession session;
    private final Map<Integer, Runnable> slotActions = new HashMap<>();

    public EffectsEditorMenu(XSocials plugin, GUIManager guiManager, Player viewer, SocialNetworkEditorSession session) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
        this.session = session;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-effects-title", session.getOriginalName());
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

        String soundDisplay = session.getSound().isEmpty() ? "None" : session.getSound();

        // Sound controls
        setAction(10, ItemBuilder.of(Material.NOTE_BLOCK)
                .name("&d&lSound Name")
                .lore("&7Current: &f" + soundDisplay, "", "&e▸ Click to set via chat", "&7(Type 'none' to disable)")
                .build(), () -> promptText("SOUND", lang.getMessage("chat-input-sound")));

        setAction(11, ItemBuilder.of(Material.BLAZE_POWDER)
                .name("&e&lSound Volume")
                .lore("&7Current: &f" + String.format("%.1f", session.getSoundVolume()), "", "&aLeft-Click &7+0.2", "&cRight-Click &7-0.2")
                .build(), null);

        setAction(12, ItemBuilder.of(Material.FEATHER)
                .name("&e&lSound Pitch")
                .lore("&7Current: &f" + String.format("%.1f", session.getSoundPitch()), "", "&aLeft-Click &7+0.1", "&cRight-Click &7-0.1")
                .build(), null);

        setAction(13, ItemBuilder.of(Material.JUKEBOX)
                .name("&a&lTest Sound")
                .lore("&7Play the configured sound now.", "", "&e▸ Click to test")
                .build(), () -> {
            if (!session.getSound().isEmpty() && !session.getSound().equalsIgnoreCase("none")) {
                SoundUtil.play(viewer, session.getSound(), session.getSoundVolume(), session.getSoundPitch());
            } else {
                MenuHelper.playClick(viewer);
            }
        });

        // Sound presets (slots 19..22)
        for (int i = 0; i < SOUND_PRESETS.length; i++) {
            final String preset = SOUND_PRESETS[i];
            boolean selected = preset.equalsIgnoreCase(session.getSound());
            setAction(19 + i, ItemBuilder.of(MenuHelper.mat("MUSIC_DISC_CAT", "RECORD_CAT", "PAPER"))
                    .name((selected ? "&a&l✔ " : "&b") + preset)
                    .lore("&7Click to apply sound preset")
                    .hideAllFlags()
                    .glow(selected)
                    .build(), () -> {
                session.setSound(preset);
                SoundUtil.play(viewer, preset, session.getSoundVolume(), session.getSoundPitch());
                reopenSelf();
            });
        }

        // Title controls
        setAction(15, ItemBuilder.of(MenuHelper.mat(session.isShowTitle() ? "LIME_DYE" : "GRAY_DYE", "INK_SACK"))
                .name("&b&lToggle Title Display")
                .lore("&7Status: " + (session.isShowTitle() ? "&aENABLED" : "&cDISABLED"), "", "&e▸ Click to toggle")
                .build(), () -> {
            session.setShowTitle(!session.isShowTitle());
            MenuHelper.playSuccess(viewer);
            reopenSelf();
        });

        setAction(16, ItemBuilder.of(MenuHelper.mat("OAK_SIGN", "SIGN"))
                .name("&b&lTitle Text")
                .lore("&7Current: &f" + session.getTitleText(), "", "&e▸ Click to edit")
                .build(), () -> promptText("TITLE", lang.getMessage("chat-input-title-text")));

        setAction(25, ItemBuilder.of(Material.PAPER)
                .name("&b&lSubtitle Text")
                .lore("&7Current: &f" + session.getSubtitleText(), "", "&e▸ Click to edit")
                .build(), () -> promptText("SUBTITLE", lang.getMessage("chat-input-subtitle-text")));

        setAction(24, ItemBuilder.of(Material.ENDER_PEARL)
                .name("&a&lTest Title")
                .lore("&7Preview the title and subtitle", "&7on your screen.", "", "&e▸ Click to test")
                .build(), () -> {
            MenuHelper.playClick(viewer);
            String title = ColorUtils.translate(viewer,
                    session.getTitleText().replace("{social}", session.getName()).replace("{link}", session.getLink()).replace("{player}", viewer.getName()));
            String subtitle = ColorUtils.translate(viewer,
                    session.getSubtitleText().replace("{social}", session.getName()).replace("{link}", session.getLink()).replace("{player}", viewer.getName()));
            ColorUtils.sendTitle(viewer, title, subtitle, 10, 60, 20);
        });

        // Slot 40: Back
        setAction(40, ItemBuilder.of(Material.ARROW)
                .name(lang.getMessage("gui-item-back-name"))
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            guiManager.openEditor(viewer, session.getOriginalName());
        });
    }

    private void setAction(int slot, ItemStack item, Runnable action) {
        setItem(slot, item);
        if (action != null) {
            slotActions.put(slot, action);
        }
    }

    private void reopenSelf() {
        setSuppressNextClose(true);
        open(viewer);
    }

    private void promptText(String field, String promptMsg) {
        LanguageManager lang = plugin.getLanguageManager();
        MenuHelper.playClick(viewer);
        setSuppressNextClose(true);
        viewer.closeInventory();
        guiManager.getChatInputManager().prompt(
                viewer,
                lang.getPrefix() + " " + promptMsg,
                "cancel",
                input -> {
                    switch (field) {
                        case "SOUND":
                            session.setSound(input.equalsIgnoreCase("none") ? "" : input.trim());
                            break;
                        case "TITLE":
                            session.setTitleText(input);
                            break;
                        case "SUBTITLE":
                            session.setSubtitleText(input);
                            break;
                    }
                    MenuHelper.playSuccess(viewer);
                    reopenSelf();
                },
                this::reopenSelf
        );
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        int slot = event.getRawSlot();
        if (slot == 11) {
            float delta = event.isRightClick() ? -0.2f : 0.2f;
            session.setSoundVolume(session.getSoundVolume() + delta);
            MenuHelper.playClick(viewer);
            reopenSelf();
            return;
        }
        if (slot == 12) {
            float delta = event.isRightClick() ? -0.1f : 0.1f;
            session.setSoundPitch(session.getSoundPitch() + delta);
            MenuHelper.playClick(viewer);
            reopenSelf();
            return;
        }
        Runnable action = slotActions.get(slot);
        if (action != null) {
            action.run();
        }
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) return;
        Player player = (Player) event.getPlayer();
        if (guiManager.getChatInputManager().isWaiting(player)) return;
        if (session.hasChanges()) {
            SchedulerUtil.runEntity(plugin, player, () -> {
                if (player.isOnline()) {
                    guiManager.openEditor(player, session.getOriginalName());
                }
            });
        } else {
            guiManager.cleanupPlayer(player.getUniqueId());
        }
    }
}

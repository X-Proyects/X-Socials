package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.Menu;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.InventoryUtil;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.GUIManager;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.managers.SocialNetworkEditorSession;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Appearance / Icon editor allowing switching between BLOCK and HEAD,
 * entering custom material/texture/player skin, or picking quick block/Base64 head presets.
 */
public final class IconEditorMenu extends Menu {

    private static final String[] PRESET_MATERIALS = {
            "PURPLE_DYE", "CYAN_DYE", "RED_DYE", "LIME_DYE", "YELLOW_DYE", "PINK_DYE", "LIGHT_BLUE_DYE"
    };

    private static final String[][] HEAD_PRESETS = {
            {"Discord", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjU4NzU2ZmIzOGRjZTFiNWUzZmZkZWVlYmY4MTdhMDM3MmMxM2ZmZjdhZDdjMmU5OGFjZWQxYzU5MzIwZTlhNSJ9fX0="},
            {"YouTube", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTI0ZTgyNWIyNWZmNzkzOGI1OGFmNTJmNThlNGQ1NGVjNTE0M2JkNWExYjQ4NGYxZmY5ZGQ2YmEwYWNhOWRjYiJ9fX0="},
            {"Twitter / X", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNmFkNDZhNDIyYWU1OTYwM2ZkODg5YzI1MzQ0ZmY2N2JjODQzYWY4ZWU1MTg5MzJjMmUyYWQwN2NkYmY5MzliMyJ9fX0="},
            {"TikTok", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMjc4NmRjOWQ2NWMzYjc5ODNlOGJiNmFmNTg4ZmFjOTJmMzM3MjBjNzIzZTBkMjlmOGI3NDE1MTM0NGE2NDhhMSJ9fX0="},
            {"Twitch", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODAyOGEwOTIyMWY1MDE0NTE2NWM0YTM0MzVlNWZjMDQ2OWZkZTBlYzkzZTNkZDEwYTkyZjFiYTBjODExZmVhZSJ9fX0="},
            {"Kick", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZDQyYTQ4MDJiNmIyZGViNDljZmJiNGI3ZTI2N2UyZjlhZDQ1ZGEyNGM3MzI4NmY5N2JlZjkxZDIxNjE2NDk2In19fQ=="},
            {"Instagram", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMjViM2YyY2ZhMDczOWM0ZTgyODMxNmYzOWY5MGIwNWJjMWY0ZWQyN2IxZTM1ODg4NTExZjU1OGQ0Njc1In19fQ=="}
    };

    private static final String[][] EXTRA_HEAD_PRESETS = {
            {"Store / Shop", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZGM3ZDY1YTM5NjZhODJkYzk2OTk1NGFjNjg2MGI1NWRhNzdiZGE1MDMyZThjYzFmMzhlY2UwNGFhOTQwYWFlZCJ9fX0="},
            {"Vote Emerald", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDlmNjEzZDIwYjQ2ZjBjYjg5ZWMzNzRmYWY0ZjQ3MzBmYTVkYzEwOTBhMGY1MmRmZmJjM2MwY2Q1OTQ2Mjg5NCJ9fX0="}
    };

    private final XSocials plugin;
    private final GUIManager guiManager;
    private final SocialNetworkEditorSession session;
    private final Map<Integer, Runnable> slotActions = new HashMap<>();

    public IconEditorMenu(XSocials plugin, GUIManager guiManager, Player viewer, SocialNetworkEditorSession session) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
        this.session = session;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-icon-title", session.getOriginalName());
    }

    @Override
    public int getSize() {
        return 54;
    }

    @Override
    public void setMenuItems() {
        slotActions.clear();
        MenuHelper.fillAlternatingBorders(this, getSize());
        LanguageManager lang = plugin.getLanguageManager();

        boolean isHead = "HEAD".equalsIgnoreCase(session.getItemType());

        // Slot 4: Live icon preview
        setItem(4, ItemBuilder.of(MenuHelper.resolveSocialItem(session.getItemType(), session.getItemValue()))
                .name("&b&lIcon Preview")
                .lore("&7Type: &f" + session.getItemType(), "&7Value: &f" + shorten(session.getItemValue()))
                .hideAllFlags()
                .build());

        // Slot 10: Toggle BLOCK vs HEAD
        setAction(10, ItemBuilder.of(isHead ? InventoryUtil.createHead() : new ItemStack(MenuHelper.mat("GRASS_BLOCK", "GRASS")))
                .name("&e&lSwitch Type")
                .lore(
                        "&7Current: &b" + (isHead ? "HEAD (Player Skin / Base64)" : "BLOCK (Material)"),
                        "",
                        "&e▸ Click to toggle BLOCK / HEAD"
                )
                .build(), () -> {
            session.setItemType(isHead ? "BLOCK" : "HEAD");
            MenuHelper.playSuccess(viewer);
            reopenSelf();
        });

        // Slot 16: Custom Material or Head input
        setAction(16, ItemBuilder.of(Material.NAME_TAG)
                .name("&a&lCustom Material / Head")
                .lore(
                        "&7Current: &f" + shorten(session.getItemValue()),
                        "",
                        "&e▸ Click to enter via chat"
                )
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            viewer.closeInventory();
            guiManager.getChatInputManager().prompt(
                    viewer,
                    lang.getPrefix() + " " + lang.getMessage("chat-input-material"),
                    "cancel",
                    input -> {
                        if (input != null && !input.trim().isEmpty()) {
                            session.setItemValue(input.trim());
                            MenuHelper.playSuccess(viewer);
                        }
                        reopenSelf();
                    },
                    this::reopenSelf
            );
        });

        // Slots 12, 14: Extra Base64 Head Presets (Store & Vote)
        int[] extraSlots = {12, 14};
        for (int i = 0; i < EXTRA_HEAD_PRESETS.length; i++) {
            final String label = EXTRA_HEAD_PRESETS[i][0];
            final String b64 = EXTRA_HEAD_PRESETS[i][1];
            boolean selected = isHead && b64.equals(session.getItemValue());
            setAction(extraSlots[i], ItemBuilder.skull(b64)
                    .name((selected ? "&a&l✔ " : "&b") + label + " &7(Head)")
                    .lore("&7Click to apply Base64 head")
                    .glow(selected)
                    .build(), () -> {
                session.setItemType("HEAD");
                session.setItemValue(b64);
                MenuHelper.playSuccess(viewer);
                reopenSelf();
            });
        }

        // Slots 19..25: 7 Social Base64 Head Presets
        for (int i = 0; i < HEAD_PRESETS.length; i++) {
            final String label = HEAD_PRESETS[i][0];
            final String b64 = HEAD_PRESETS[i][1];
            boolean selected = isHead && b64.equals(session.getItemValue());
            setAction(19 + i, ItemBuilder.skull(b64)
                    .name((selected ? "&a&l✔ " : "&b") + label + " &7(Head)")
                    .lore("&7Click to apply Base64 head")
                    .glow(selected)
                    .build(), () -> {
                session.setItemType("HEAD");
                session.setItemValue(b64);
                MenuHelper.playSuccess(viewer);
                reopenSelf();
            });
        }

        // Slots 28..34: 7 Block Material Presets
        for (int i = 0; i < PRESET_MATERIALS.length; i++) {
            final String matName = PRESET_MATERIALS[i];
            boolean selected = !isHead && matName.equalsIgnoreCase(session.getItemValue());
            ItemBuilder builder = ItemBuilder.of(matName)
                    .name((selected ? "&a&l✔ " : "&e") + matName + " &7(Block)")
                    .lore("&7Click to set BLOCK icon to", "&f" + matName)
                    .hideAllFlags();
            if (selected) builder.glow();

            setAction(28 + i, builder.build(), () -> {
                session.setItemType("BLOCK");
                session.setItemValue(matName);
                MenuHelper.playSuccess(viewer);
                reopenSelf();
            });
        }

        // Slot 49: Back to SocialEditorMenu
        setAction(49, ItemBuilder.of(Material.ARROW)
                .name(lang.getMessage("gui-item-back-name"))
                .build(), () -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            guiManager.openEditor(viewer, session.getOriginalName());
        });
    }

    private String shorten(String val) {
        if (val == null) return "";
        return val.length() > 36 ? val.substring(0, 33) + "..." : val;
    }

    private void setAction(int slot, ItemStack item, Runnable action) {
        setItem(slot, item);
        slotActions.put(slot, action);
    }

    private void reopenSelf() {
        setSuppressNextClose(true);
        open(viewer);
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

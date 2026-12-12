package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.PaginatedMenu;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.GUIManager;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.managers.SocialNetworkEditorSession;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive line-by-line chat message editor for a social network.
 */
public final class MessagesEditorMenu extends PaginatedMenu {

    private final XSocials plugin;
    private final GUIManager guiManager;
    private final SocialNetworkEditorSession session;

    public MessagesEditorMenu(XSocials plugin, GUIManager guiManager, Player viewer, SocialNetworkEditorSession session) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
        this.session = session;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-messages-title", session.getOriginalName());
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
        List<String> lines = session.getMessages();
        List<MenuItem> items = new ArrayList<>();
        LanguageManager lang = plugin.getLanguageManager();

        for (int i = 0; i < lines.size(); i++) {
            final int index = i;
            String line = lines.get(i);
            String display = line.isEmpty() ? "&8<empty line>" : line;

            ItemStack icon = ItemBuilder.of(Material.PAPER)
                    .name("&eLine #" + (i + 1))
                    .lore(
                            "&7Raw: &f" + display,
                            "",
                            "&aLeft-Click &7to edit line",
                            "&cRight-Click &7to delete line"
                    )
                    .build();

            items.add(MenuItem.of(icon, event -> {
                if (!(event.getWhoClicked() instanceof Player)) return;
                Player clicker = (Player) event.getWhoClicked();

                if (event.isRightClick()) {
                    List<String> updated = new ArrayList<>(session.getMessages());
                    if (index >= 0 && index < updated.size()) {
                        updated.remove(index);
                        session.setMessages(updated);
                        MenuHelper.playSuccess(clicker);
                    }
                    reopenSelf();
                    return;
                }

                MenuHelper.playClick(clicker);
                setSuppressNextClose(true);
                clicker.closeInventory();
                guiManager.getChatInputManager().prompt(
                        clicker,
                        lang.getPrefix() + " " + lang.getMessage("chat-input-message-line"),
                        "cancel",
                        input -> {
                            List<String> updated = new ArrayList<>(session.getMessages());
                            if (index >= 0 && index < updated.size()) {
                                updated.set(index, input.equals("\"\"") ? "" : input);
                                session.setMessages(updated);
                                MenuHelper.playSuccess(clicker);
                            }
                            reopenSelf();
                        },
                        this::reopenSelf
                );
            }));
        }
        return items;
    }

    @Override
    protected void onAfterRender() {
        LanguageManager lang = plugin.getLanguageManager();

        // Slot 46: Back
        setItem(46, ItemBuilder.of(Material.ARROW)
                .name(lang.getMessage("gui-item-back-name"))
                .build(), event -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            guiManager.openEditor(viewer, session.getOriginalName());
        });

        // Slot 49: Add New Line
        setItem(49, ItemBuilder.of(Material.EMERALD_BLOCK)
                .name("&a&lAdd Message Line")
                .lore("&7Append a new line to chat message.", "&7Tip: type &f\"\" &7for a blank line.", "", "&e▸ Click to add")
                .build(), event -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            viewer.closeInventory();
            guiManager.getChatInputManager().prompt(
                    viewer,
                    lang.getPrefix() + " " + lang.getMessage("chat-input-message-line"),
                    "cancel",
                    input -> {
                        List<String> updated = new ArrayList<>(session.getMessages());
                        updated.add(input.equals("\"\"") ? "" : input);
                        session.setMessages(updated);
                        MenuHelper.playSuccess(viewer);
                        reopenSelf();
                    },
                    this::reopenSelf
            );
        });

        // Slot 52: Live Preview
        setItem(52, ItemBuilder.of(Material.ENDER_PEARL)
                .name("&b&lPreview Messages")
                .lore("&7Print current lines in chat.", "", "&e▸ Click to preview")
                .build(), event -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            viewer.closeInventory();
            plugin.getSocialManager().executeSocialCommand(viewer, session.toPreviewSnapshot());
            SchedulerUtil.runEntityDelayed(plugin, viewer, () -> {
                if (viewer.isOnline()) {
                    reopenSelf();
                }
            }, 40L);
        });
    }

    private void reopenSelf() {
        setSuppressNextClose(true);
        new MessagesEditorMenu(plugin, guiManager, viewer, session).open(viewer);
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

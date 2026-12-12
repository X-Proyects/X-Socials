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
 * Interactive reward commands editor for first-visit console rewards.
 */
public final class RewardsEditorMenu extends PaginatedMenu {

    private final XSocials plugin;
    private final GUIManager guiManager;
    private final SocialNetworkEditorSession session;

    public RewardsEditorMenu(XSocials plugin, GUIManager guiManager, Player viewer, SocialNetworkEditorSession session) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
        this.session = session;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-rewards-title", session.getOriginalName());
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
        List<String> rewards = session.getRewardCommands();
        List<MenuItem> items = new ArrayList<>();
        LanguageManager lang = plugin.getLanguageManager();

        for (int i = 0; i < rewards.size(); i++) {
            final int index = i;
            String cmd = rewards.get(i);

            ItemStack icon = ItemBuilder.of(Material.GOLD_INGOT)
                    .name("&6Reward #" + (i + 1))
                    .lore(
                            "&7Command: &f/" + cmd,
                            "",
                            "&aLeft-Click &7to edit command",
                            "&cRight-Click &7to remove reward"
                    )
                    .build();

            items.add(MenuItem.of(icon, event -> {
                if (!(event.getWhoClicked() instanceof Player)) return;
                Player clicker = (Player) event.getWhoClicked();

                if (event.isRightClick()) {
                    List<String> updated = new ArrayList<>(session.getRewardCommands());
                    if (index >= 0 && index < updated.size()) {
                        updated.remove(index);
                        session.setRewardCommands(updated);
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
                        lang.getPrefix() + " " + lang.getMessage("chat-input-reward-cmd"),
                        "cancel",
                        input -> {
                            String clean = input.trim();
                            if (clean.startsWith("/")) {
                                clean = clean.substring(1);
                            }
                            if (!clean.isEmpty()) {
                                List<String> updated = new ArrayList<>(session.getRewardCommands());
                                if (index >= 0 && index < updated.size()) {
                                    updated.set(index, clean);
                                    session.setRewardCommands(updated);
                                    MenuHelper.playSuccess(clicker);
                                }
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

        // Slot 49: Add Reward Command
        setItem(49, ItemBuilder.of(Material.EMERALD_BLOCK)
                .name("&a&lAdd Reward Command")
                .lore("&7Executed once per player by console.", "&7Placeholder: &e{player}", "", "&e▸ Click to add")
                .build(), event -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            viewer.closeInventory();
            guiManager.getChatInputManager().prompt(
                    viewer,
                    lang.getPrefix() + " " + lang.getMessage("chat-input-reward-cmd"),
                    "cancel",
                    input -> {
                        String clean = input.trim();
                        if (clean.startsWith("/")) {
                            clean = clean.substring(1);
                        }
                        if (!clean.isEmpty()) {
                            List<String> updated = new ArrayList<>(session.getRewardCommands());
                            updated.add(clean);
                            session.setRewardCommands(updated);
                            MenuHelper.playSuccess(viewer);
                        }
                        reopenSelf();
                    },
                    this::reopenSelf
            );
        });
    }

    private void reopenSelf() {
        setSuppressNextClose(true);
        new RewardsEditorMenu(plugin, guiManager, viewer, session).open(viewer);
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

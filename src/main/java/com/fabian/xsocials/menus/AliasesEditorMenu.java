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
import java.util.Locale;

/**
 * Interactive aliases manager for a social network's dynamic command.
 */
public final class AliasesEditorMenu extends PaginatedMenu {

    private final XSocials plugin;
    private final GUIManager guiManager;
    private final SocialNetworkEditorSession session;

    public AliasesEditorMenu(XSocials plugin, GUIManager guiManager, Player viewer, SocialNetworkEditorSession session) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
        this.session = session;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-aliases-title", session.getOriginalName());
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
        List<String> aliases = session.getAliases();
        List<MenuItem> items = new ArrayList<>();

        for (int i = 0; i < aliases.size(); i++) {
            final int index = i;
            String alias = aliases.get(i);
            ItemStack icon = ItemBuilder.of(Material.NAME_TAG)
                    .name("&e/" + alias)
                    .lore("&7Alias #" + (i + 1), "", "&cRight-Click &7to remove alias")
                    .build();

            items.add(MenuItem.of(icon, event -> {
                if (!(event.getWhoClicked() instanceof Player)) return;
                Player clicker = (Player) event.getWhoClicked();
                if (event.isRightClick()) {
                    List<String> updated = new ArrayList<>(session.getAliases());
                    if (index >= 0 && index < updated.size()) {
                        updated.remove(index);
                        session.setAliases(updated);
                        MenuHelper.playSuccess(clicker);
                    }
                    reopenSelf();
                }
            }));
        }
        return items;
    }

    @Override
    protected void onAfterRender() {
        LanguageManager lang = plugin.getLanguageManager();

        setItem(46, ItemBuilder.of(Material.ARROW)
                .name(lang.getMessage("gui-item-back-name"))
                .build(), event -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            guiManager.openEditor(viewer, session.getOriginalName());
        });

        setItem(49, ItemBuilder.of(Material.EMERALD_BLOCK)
                .name("&a&lAdd Command Alias")
                .lore("&7Add an alternative command", "&7(e.g. 'dsc' for /discord).", "", "&e▸ Click to add")
                .build(), event -> {
            MenuHelper.playClick(viewer);
            setSuppressNextClose(true);
            viewer.closeInventory();
            guiManager.getChatInputManager().prompt(
                    viewer,
                    lang.getPrefix() + " " + lang.getMessage("chat-input-alias"),
                    "cancel",
                    input -> {
                        String alias = input.trim().split(" ")[0].toLowerCase(Locale.ROOT);
                        if (alias.startsWith("/")) {
                            alias = alias.substring(1);
                        }
                        if (!alias.isEmpty()) {
                            List<String> updated = new ArrayList<>(session.getAliases());
                            if (!updated.contains(alias)) {
                                updated.add(alias);
                                session.setAliases(updated);
                                MenuHelper.playSuccess(viewer);
                            }
                        }
                        reopenSelf();
                    },
                    this::reopenSelf
            );
        });
    }

    private void reopenSelf() {
        setSuppressNextClose(true);
        new AliasesEditorMenu(plugin, guiManager, viewer, session).open(viewer);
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

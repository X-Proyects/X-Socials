package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.PaginatedMenu;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.GUIManager;
import com.fabian.xsocials.models.SocialNetwork;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Ranked social network analytics and global health overview (/xs stats or Admin Dashboard).
 */
public final class StatsMenu extends PaginatedMenu {

    private final XSocials plugin;
    private final GUIManager guiManager;

    public StatsMenu(XSocials plugin, GUIManager guiManager, Player viewer) {
        super(plugin, viewer);
        this.plugin = plugin;
        this.guiManager = guiManager;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-stats-title");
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
        int totalUses = Math.max(0, plugin.getStatsManager().getTotalUses());
        List<SocialNetwork> sorted = new ArrayList<>(plugin.getSocialManager().getAllSocialNetworks());
        sorted.sort(Comparator.comparingInt((SocialNetwork s) -> plugin.getStatsManager().getSocialUses(s.getName())).reversed());

        List<MenuItem> items = new ArrayList<>();
        int rank = 1;
        for (SocialNetwork social : sorted) {
            int uses = plugin.getStatsManager().getSocialUses(social.getName());
            double pct = totalUses > 0 ? (uses * 100.0) / totalUses : 0.0;
            String pctFormatted = String.format(Locale.ROOT, "%.1f%%", pct);
            String rankColor = rank == 1 ? "&6&l" : (rank == 2 ? "&f&l" : (rank == 3 ? "&c&l" : "&7"));

            List<String> lore = new ArrayList<>();
            lore.add("&7Rank: " + rankColor + "#" + rank);
            lore.add("&7Total Uses: &b" + uses + " &8(" + pctFormatted + ")");
            lore.add("&7Status: " + (social.isEnabled() ? "&aEnabled" : "&cDisabled"));
            lore.add("&7Command: &e/" + social.getCommand());
            lore.add("");
            lore.add("&e▸ Click to edit this network");

            ItemBuilder builder = ItemBuilder.of(MenuHelper.resolveSocialItem(social))
                    .name(rankColor + "#" + rank + " &b" + MenuHelper.capitalize(social.getName()))
                    .lore(lore)
                    .hideAllFlags();
            if (rank == 1 && uses > 0) {
                builder.glow();
            }

            final String targetName = social.getName();
            items.add(MenuItem.of(builder.build(), event -> {
                if (event.getWhoClicked() instanceof Player) {
                    Player clicker = (Player) event.getWhoClicked();
                    MenuHelper.playClick(clicker);
                    setSuppressNextClose(true);
                    guiManager.openEditor(clicker, targetName);
                }
            }));
            rank++;
        }
        return items;
    }

    @Override
    protected void onAfterRender() {
        int totalUses = plugin.getStatsManager().getTotalUses();
        int totalNetworks = plugin.getSocialManager().getAllSocialNetworks().size();
        int enabledNetworks = 0;
        for (SocialNetwork s : plugin.getSocialManager().getAllSocialNetworks()) {
            if (s.isEnabled()) enabledNetworks++;
        }

        // Slot 4: Overview summary
        ItemStack overview = ItemBuilder.of(Material.NETHER_STAR)
                .name("&6&lGlobal Statistics")
                .lore(
                        "&7All-Time Social Clicks: &b" + totalUses,
                        "&7Networks: &a" + enabledNetworks + " enabled &7/ &f" + totalNetworks + " total",
                        "&7Broadcasts: " + (plugin.getConfig().getBoolean("broadcasts.enable", true) ? "&aActive" : "&cDisabled"),
                        "&7Global Rewards: " + (plugin.getConfig().getBoolean("rewards.enable", true) ? "&aEnabled" : "&cDisabled")
                )
                .glow()
                .build();
        setItem(4, overview);

        // Slot 49: Back to Admin Main Menu
        ItemStack backBtn = ItemBuilder.of(Material.ARROW)
                .name(plugin.getLanguageManager().getMessage("gui-item-back-name"))
                .build();
        setItem(49, backBtn, event -> {
            if (event.getWhoClicked() instanceof Player) {
                Player clicker = (Player) event.getWhoClicked();
                MenuHelper.playClick(clicker);
                setSuppressNextClose(true);
                guiManager.openMainGUI(clicker);
            }
        });
    }
}

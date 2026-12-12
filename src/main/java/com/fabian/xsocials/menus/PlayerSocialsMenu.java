package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.PaginatedMenu;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.LanguageManager;
import com.fabian.xsocials.models.SocialNetwork;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Player-facing Socials Hub (/socials, /xsocials menu) displaying all accessible social networks,
 * live first-visit reward indicators, cooldown status, and one-click link execution.
 */
public final class PlayerSocialsMenu extends PaginatedMenu {

    private final XSocials plugin;
    private int totalVisible = 0;
    private int rewardsClaimed = 0;
    private int rewardsAvailable = 0;

    public PlayerSocialsMenu(XSocials plugin, Player viewer) {
        super(plugin, viewer);
        this.plugin = plugin;
    }

    @Override
    public String getTitle() {
        return plugin.getLanguageManager().getMessage("gui-player-title");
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
        totalVisible = 0;
        rewardsClaimed = 0;
        rewardsAvailable = 0;

        boolean globalRewardsEnabled = plugin.getConfig().getBoolean("rewards.enable", true);
        List<MenuItem> items = new ArrayList<>();

        for (SocialNetwork social : plugin.getSocialManager().getAllSocialNetworks()) {
            if (!social.isEnabled()) continue;
            if (social.hasPermission() && !viewer.hasPermission(social.getPermission())) continue;

            totalVisible++;
            boolean hasRewards = globalRewardsEnabled
                    && social.getRewardCommands() != null
                    && !social.getRewardCommands().isEmpty();
            boolean claimed = hasRewards
                    && plugin.getSocialManager().hasClaimedReward(viewer.getUniqueId(), social.getName());
            if (hasRewards) {
                if (claimed) {
                    rewardsClaimed++;
                } else {
                    rewardsAvailable++;
                }
            }

            boolean onCooldown = plugin.getStatsManager().isOnCooldown(viewer.getUniqueId(), social.getName());
            long remaining = onCooldown ? plugin.getStatsManager().getCooldownRemaining(viewer.getUniqueId(), social.getName()) : 0L;

            List<String> lore = new ArrayList<>();
            lore.add("&8▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
            lore.add("&7Command: &e/" + social.getCommand());
            if (social.getLink() != null && !social.getLink().isEmpty()) {
                lore.add("&7Link: &b" + social.getLink());
            }
            if (hasRewards) {
                if (claimed) {
                    lore.add("&a✔ First-Visit Reward: &7Claimed");
                } else {
                    lore.add("&6✦ First-Visit Reward: &eAvailable!");
                }
            }
            if (onCooldown) {
                lore.add("&c⏳ Cooldown: &f" + remaining + "s remaining");
            }
            lore.add("");
            lore.add("&e▸ Click to receive link in chat!");

            ItemBuilder builder = ItemBuilder.of(MenuHelper.resolveSocialItem(social))
                    .name("&b&l" + MenuHelper.capitalize(social.getName()))
                    .lore(lore)
                    .hideAllFlags();
            if (hasRewards && !claimed) {
                builder.glow();
            }

            final SocialNetwork targetSocial = social;
            items.add(MenuItem.of(builder.build(), event -> {
                if (!(event.getWhoClicked() instanceof Player)) return;
                Player clicker = (Player) event.getWhoClicked();
                MenuHelper.playClick(clicker);
                clicker.closeInventory();
                plugin.getSocialManager().executeSocialCommand(clicker, targetSocial);
            }));
        }
        return items;
    }

    @Override
    protected void onAfterRender() {
        LanguageManager lang = plugin.getLanguageManager();

        // Slot 49: Player profile & reward progress summary
        List<String> profileLore = new ArrayList<>();
        profileLore.add("&7Available Networks: &b" + totalVisible);
        if (plugin.getConfig().getBoolean("rewards.enable", true)) {
            int totalWithRewards = rewardsClaimed + rewardsAvailable;
            profileLore.add("&7Rewards Claimed: &a" + rewardsClaimed + "&7/&e" + totalWithRewards);
            if (rewardsAvailable > 0) {
                profileLore.add("&6✦ You have &e" + rewardsAvailable + " &6unclaimed reward(s)!");
            }
        }
        ItemStack summary = ItemBuilder.playerSkull(viewer)
                .name("&b&l" + viewer.getName())
                .lore(profileLore)
                .build();
        setItem(49, summary);

        // Slot 46: Admin panel shortcut (only visible to admins/editors)
        if (viewer.hasPermission("xsocials.gui") || viewer.hasPermission("xsocials.admin")) {
            ItemStack adminBtn = ItemBuilder.of(MenuHelper.mat("COMPARATOR", "REDSTONE_COMPARATOR"))
                    .name("&6&lManage Socials &7(Admin)")
                    .lore(
                            "&7Open the admin editor, stats,",
                            "&7and plugin configuration panel.",
                            "",
                            "&e▸ Click to open Admin Panel"
                    )
                    .build();
            setItem(46, adminBtn, event -> {
                if (!(event.getWhoClicked() instanceof Player)) return;
                Player clicker = (Player) event.getWhoClicked();
                MenuHelper.playClick(clicker);
                setSuppressNextClose(true);
                plugin.getGUIManager().openMainGUI(clicker);
            });
        }

        // Slot 52: Close button
        ItemStack closeBtn = ItemBuilder.of(Material.BARRIER)
                .name("&cClose Menu")
                .lore("&7Click to close")
                .build();
        setItem(52, closeBtn, event -> {
            if (event.getWhoClicked() instanceof Player) {
                Player clicker = (Player) event.getWhoClicked();
                MenuHelper.playClick(clicker);
                clicker.closeInventory();
            }
        });
    }
}

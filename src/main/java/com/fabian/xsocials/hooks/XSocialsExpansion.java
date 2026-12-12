package com.fabian.xsocials.hooks;

import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.models.SocialNetwork;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class XSocialsExpansion extends PlaceholderExpansion {

    private final XSocials plugin;
    private final DebugLogger.Context debug;

    public XSocialsExpansion(XSocials plugin) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public @NotNull String getIdentifier() {
        return "xsocials";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        debug.debug("PAPI", "onRequest: player=" + (player != null ? player.getName() : "null") + ", params='" + params + "'");
        if (params.isEmpty()) return null;

        // Global stats placeholders: %xsocials_total_uses%
        if (params.equalsIgnoreCase("total_uses")) {
            return String.valueOf(plugin.getStatsManager().getTotalUses());
        }

        // Player stats placeholders: %xsocials_player_has_<social>%
        if (params.toLowerCase().startsWith("player_has_") && params.length() > 11) {
            if (player == null) return "false";
            String socialName = params.substring(11);
            return String.valueOf(plugin.getSocialManager().hasClaimedReward(player.getUniqueId(), socialName));
        }

        // Social network placeholders: %xsocials_<name>_<link|command|uses|enabled>%
        int lastUnderscore = params.lastIndexOf('_');
        if (lastUnderscore <= 0 || lastUnderscore >= params.length() - 1) {
            return null;
        }

        String socialName = params.substring(0, lastUnderscore);
        String type = params.substring(lastUnderscore + 1);

        SocialNetwork social = plugin.getSocialManager().getSocialNetworkByName(socialName);
        if (social == null) return null;

        if (type.equalsIgnoreCase("link")) {
            return social.getLink();
        } else if (type.equalsIgnoreCase("command")) {
            return social.getCommand();
        } else if (type.equalsIgnoreCase("uses")) {
            return String.valueOf(plugin.getStatsManager().getSocialUses(social.getName()));
        } else if (type.equalsIgnoreCase("enabled")) {
            return social.isEnabled() ? "true" : "false";
        }

        return null;
    }
}
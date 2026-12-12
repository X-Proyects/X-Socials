package com.fabian.xsocials.commands;

import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.models.SocialNetwork;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Collections;
import java.util.List;

/**
 * Executor and TabCompleter for dynamically registered social network commands via X-API CommandUtil.
 */
public class DynamicSocialCommand implements CommandExecutor, TabCompleter {

    private final String socialName;
    private final XSocials plugin;
    private final DebugLogger.Context debug;

    public DynamicSocialCommand(SocialNetwork social, XSocials plugin) {
        this.socialName = social.getName();
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        debug.debug("DynamicCommand", "/" + label + " executed by " + sender.getName());
        if (args.length > 0) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + ChatColor.RED + "This command does not accept arguments.");
            return true;
        }

        SocialNetwork currentSocial = plugin.getSocialManager().getSocialNetworkByName(socialName);
        if (currentSocial == null || !currentSocial.isEnabled()) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " "
                    + plugin.getLanguageManager().getMessage("social-not-found").replace("{social}", socialName));
            return true;
        }

        plugin.getSocialManager().executeSocialCommand(sender, currentSocial);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return Collections.emptyList();
    }
}

package com.fabian.xsocials.commands;

import com.fabian.xapi.XAPI;
import com.fabian.xapi.utils.CommandUtil;
import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.managers.SocialNetworkEditorSession;
import com.fabian.xsocials.models.SocialNetwork;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class SocialsCommand implements CommandExecutor, TabCompleter {

    private final XSocials plugin;
    private final DebugLogger.Context debug;

    public SocialsCommand(XSocials plugin) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        debug.debug("SocialsCommand", "Command executed by " + sender.getName() + ": /" + label + " " + String.join(" ", args));

        if (command.getName().equalsIgnoreCase("socials") && args.length == 0) {
            if (!(sender instanceof Player)) {
                listSocials(sender);
                return true;
            }
            plugin.getGUIManager().openPlayerMenu((Player) sender);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("-gui")) {
            if (!(sender instanceof Player)) {
                ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("player-only"));
                return true;
            }
            if (!sender.hasPermission("xsocials.gui") && !sender.hasPermission("xsocials.admin")) {
                ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("no-permission"));
                return true;
            }
            plugin.getGUIManager().openMainGUI((Player) sender);
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase(Locale.ROOT);

        switch (subCommand) {
            case "menu":
            case "hub":
                if (!(sender instanceof Player)) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("player-only"));
                    return true;
                }
                plugin.getGUIManager().openPlayerMenu((Player) sender);
                break;

            case "stats":
                if (!(sender instanceof Player)) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("player-only"));
                    return true;
                }
                if (!sender.hasPermission("xsocials.admin")) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("no-permission"));
                    return true;
                }
                plugin.getGUIManager().openStatsMenu((Player) sender);
                break;

            case "settings":
                if (!(sender instanceof Player)) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("player-only"));
                    return true;
                }
                if (!sender.hasPermission("xsocials.admin")) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("no-permission"));
                    return true;
                }
                plugin.getGUIManager().openSettingsMenu((Player) sender);
                break;
            case "reload":
                debug.debug("SocialsCommand", "Reload subcommand by " + sender.getName());
                if (!sender.hasPermission("xsocials.reload")) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("no-permission"));
                    return true;
                }
                plugin.reload();
                ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("config-reloaded"));
                break;

            case "update":
                if (!sender.hasPermission("xsocials.update")) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("no-permission"));
                    return true;
                }
                ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " "
                        + plugin.getLanguageManager().getMessage("checking-updates"));
                XAPI.createUpdateChecker(plugin, 132425, key -> plugin.getLanguageManager().getRawForUpdater(key))
                        .checkForUpdates(sender);
                break;

            case "list":
                listSocials(sender);
                break;

            case "version":
                showVersion(sender);
                break;

            case "edit":
                debug.debug("SocialsCommand", "Edit subcommand by " + sender.getName() + ": " + String.join(" ", args));
                handleEdit(sender, args);
                break;

            case "forcemessages":
                handleForceMessages(sender, args);
                break;

            case "debug":
                if (!sender.hasPermission("xsocials.admin")) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("no-permission"));
                    return true;
                }
                if (sender instanceof Player) {
                    Player player = (Player) sender;
                    if (player.getUniqueId().equals(debug.getDebugPlayer())) {
                        debug.setDebugPlayer(null);
                        ColorUtils.send(player, ColorUtils.translate(player,
                                plugin.getLanguageManager().getPrefix() + " &7Debug mode: &cdisabled"));
                    } else {
                        debug.setDebugPlayer(player.getUniqueId());
                        ColorUtils.send(player, ColorUtils.translate(player,
                                plugin.getLanguageManager().getPrefix() + " &7Debug mode: &aenabled &7(messages sent to you)"));
                    }
                } else {
                    boolean nextDbg = !plugin.getConfig().getBoolean("debug", false);
                    plugin.getConfigManager().setValuePreservingComments("debug", nextDbg);
                    debug.setDebug(nextDbg);
                    ColorUtils.send(sender, ColorUtils.translate(
                            plugin.getLanguageManager().getPrefix() + " &7Debug mode: " + (nextDbg ? "&aenabled &7(console)" : "&cdisabled")));
                }
                break;

            default:
                SocialNetwork social = plugin.getSocialManager().getSocialNetwork(subCommand);
                if (social != null) {
                    plugin.getSocialManager().executeSocialCommand(sender, social);
                } else {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("command-usage"));
                }
                break;
        }

        return true;
    }

    private void handleEdit(CommandSender sender, String[] args) {
        if (!sender.hasPermission("xsocials.admin")) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("no-permission"));
            return;
        }

        if (args.length < 4) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + ChatColor.RED + "Usage: /xs edit <social> <link|hover|permission|command> <value>");
            return;
        }

        String socialName = args[1];
        String property = args[2].toLowerCase(Locale.ROOT);

        StringBuilder valueBuilder = new StringBuilder();
        for (int i = 3; i < args.length; i++) {
            valueBuilder.append(args[i]).append(i == args.length - 1 ? "" : " ");
        }
        String value = valueBuilder.toString();

        SocialNetwork social = plugin.getSocialManager().getSocialNetworkByName(socialName);
        if (social == null) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " "
                    + plugin.getLanguageManager().getMessage("social-not-found").replace("{social}", socialName));
            return;
        }

        File file = plugin.getSocialManager().getSocialFile(social.getName());
        if (file == null) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " "
                    + plugin.getLanguageManager().getMessage("gui-error-file-not-found"));
            return;
        }

        SocialNetworkEditorSession session = new SocialNetworkEditorSession(plugin, social, file);

        switch (property) {
            case "link":
                session.setLink(value.trim());
                break;
            case "hover":
                session.setHover(value);
                break;
            case "permission":
                session.setPermission(value.equalsIgnoreCase("none") ? "" : value.trim());
                break;
            case "command":
                String cmd = value.trim().split(" ")[0];
                if (cmd.startsWith("/")) {
                    cmd = cmd.substring(1);
                }
                if (cmd.isEmpty()) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + ChatColor.RED + "Command cannot be empty.");
                    return;
                }
                session.setCommand(cmd);
                break;
            default:
                ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + ChatColor.RED + "Invalid property. Use: link, hover, permission, command");
                return;
        }

        session.save();
        ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + ChatColor.GREEN + "Property '" + property + "' updated for " + social.getName());
    }

    private void handleForceMessages(CommandSender sender, String[] args) {
        if (!sender.hasPermission("xsocials.admin.forcemessages")) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("no-permission"));
            return;
        }

        if (args.length < 3) {
            String currentLang = plugin.getLanguageManager().getCurrentLanguage();
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-current", currentLang));
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-usage"));
            return;
        }

        String mode = args[1].toLowerCase(Locale.ROOT);
        String target = args[2].toLowerCase(Locale.ROOT);

        if (!mode.equals("new") && !mode.equals("keep")) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-invalid-mode"));
            return;
        }

        if (mode.equals("keep")) {
            if (target.equals("all")) {
                int count = plugin.getLanguageManager().forceReloadAllMessages();
                ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-all", String.valueOf(count)));
            } else {
                boolean success = plugin.getLanguageManager().forceReloadMessages(target);
                if (!success) {
                    String available = String.join(", ", plugin.getLanguageManager().getAvailableLanguages());
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("language-not-found", available));
                    return;
                }
                if (plugin.getLanguageManager().isCurrentLanguage(target)) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-success", target));
                } else {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-no-changes", target));
                }
            }
        } else {
            if (target.equals("all")) {
                int count = plugin.getLanguageManager().forceResetAllMessages();
                ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-reset-all", String.valueOf(count)));
            } else {
                boolean success = plugin.getLanguageManager().forceResetMessages(target);
                if (!success) {
                    String available = String.join(", ", plugin.getLanguageManager().getAvailableLanguages());
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("language-not-found", available));
                    return;
                }
                if (plugin.getLanguageManager().isCurrentLanguage(target)) {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-reset-success", target));
                } else {
                    ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + plugin.getLanguageManager().getMessage("force-messages-reset-no-active", target));
                }
            }
        }
    }

    private void sendHelp(CommandSender sender) {
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-header"));
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-title"));
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-menu"));
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-list"));
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-version"));
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-gui"));
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-reload"));
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-update"));
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("help-footer"));
    }

    private void listSocials(CommandSender sender) {
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("list-header"));
        for (SocialNetwork social : plugin.getSocialManager().getAllSocialNetworks()) {
            if (!social.isEnabled()) continue;
            ColorUtils.send(sender, plugin.getLanguageManager().getMessage("list-format", social.getCommand(), social.getName()));
        }
        ColorUtils.send(sender, plugin.getLanguageManager().getMessage("list-footer"));
    }

    private void showVersion(CommandSender sender) {
        String serverVersion = Bukkit.getVersion();
        if (serverVersion == null || serverVersion.isEmpty()) {
            serverVersion = Bukkit.getBukkitVersion();
        }
        String pluginVersion = plugin.getDescription().getVersion();
        String serverName = getServerImplementation();

        ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + ChatColor.GRAY + "=== " + ChatColor.AQUA + "X-Socials " + pluginVersion + ChatColor.GRAY + " ===");
        ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + ChatColor.GRAY + "Server: " + ChatColor.WHITE + serverName + " " + serverVersion);
        ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " " + ChatColor.GRAY + "Protocol: " + ChatColor.WHITE + getProtocolVersion());
    }

    private String getServerImplementation() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return "Folia";
        } catch (ClassNotFoundException ignored) {}
        String name = Bukkit.getName();
        if (name != null && !name.isEmpty()) return name;
        return Bukkit.getServer().getClass().getSimpleName();
    }

    @SuppressWarnings("deprecation")
    private String getProtocolVersion() {
        try {
            Object unsafe = Bukkit.class.getMethod("getUnsafe").invoke(null);
            Object protocol = unsafe.getClass().getMethod("getProtocolVersion").invoke(unsafe);
            if (protocol instanceof Integer && (Integer) protocol > 0) {
                return String.valueOf(protocol);
            }
        } catch (Exception ignored) {}
        String version = Bukkit.getBukkitVersion();
        return version != null ? version : "Unknown";
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("socials")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            List<String> subcommands = new ArrayList<>();
            subcommands.add("menu");
            subcommands.add("list");
            subcommands.add("version");
            if (sender.hasPermission("xsocials.reload")) subcommands.add("reload");
            if (sender.hasPermission("xsocials.update")) subcommands.add("update");
            if (sender.hasPermission("xsocials.gui") || sender.hasPermission("xsocials.admin")) {
                subcommands.add("-gui");
            }
            if (sender.hasPermission("xsocials.admin")) {
                subcommands.add("edit");
                subcommands.add("stats");
                subcommands.add("settings");
                subcommands.add("debug");
            }
            if (sender.hasPermission("xsocials.admin.forcemessages")) {
                subcommands.add("forcemessages");
            }
            for (SocialNetwork social : plugin.getSocialManager().getAllSocialNetworks()) {
                if (!social.isEnabled()) continue;
                if (social.hasPermission() && !sender.hasPermission(social.getPermission())) continue;
                subcommands.add(social.getName());
            }
            return CommandUtil.tabComplete(args[0], subcommands);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("forcemessages") && sender.hasPermission("xsocials.admin.forcemessages")) {
            return CommandUtil.tabComplete(args[1], Arrays.asList("new", "keep"));
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("forcemessages") && sender.hasPermission("xsocials.admin.forcemessages")) {
            List<String> languages = new ArrayList<>();
            languages.add("all");
            languages.addAll(plugin.getLanguageManager().getAvailableLanguages());
            return CommandUtil.tabComplete(args[2], languages);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("edit") && sender.hasPermission("xsocials.admin")) {
            List<String> names = new ArrayList<>();
            for (SocialNetwork s : plugin.getSocialManager().getAllSocialNetworks()) {
                names.add(s.getName());
            }
            return CommandUtil.tabComplete(args[1], names);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("edit") && sender.hasPermission("xsocials.admin")) {
            return CommandUtil.tabComplete(args[2], Arrays.asList("link", "hover", "permission", "command"));
        }

        return Collections.emptyList();
    }
}

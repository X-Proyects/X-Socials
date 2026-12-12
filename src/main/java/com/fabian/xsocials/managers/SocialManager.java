package com.fabian.xsocials.managers;

import com.fabian.xapi.colors.TextUtil;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.CommandUtil;
import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xapi.utils.FileUtil;
import com.fabian.xapi.utils.SoundUtil;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.commands.DynamicSocialCommand;
import com.fabian.xsocials.models.SocialNetwork;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;

public class SocialManager {

    private final XSocials plugin;
    private final DebugLogger.Context debug;
    private final Map<String, SocialNetwork> socialByName;
    private final Map<String, SocialNetwork> socialByCommand;
    private final File socialsFolder;
    private final Map<String, File> socialFiles; // lowerCase(socialName) -> File
    private final List<String> registeredCommands;

    private File dataFile;
    private YamlConfiguration dataConfig;

    public SocialManager(XSocials plugin) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
        this.socialByName = new LinkedHashMap<>();
        this.socialByCommand = new HashMap<>();
        this.socialFiles = new HashMap<>();
        this.registeredCommands = new ArrayList<>();
        this.socialsFolder = new File(plugin.getDataFolder(), "socials");
        debug.debug("SocialManager", "Initializing (folder: " + socialsFolder.getPath() + ")");

        saveDefaultConfig();
        loadSocialNetworks();
    }

    public void saveDefaultConfig() {
        if (!socialsFolder.exists()) {
            socialsFolder.mkdirs();

            String[] defaultSocials = {
                    "discord.yml", "twitter.yml", "youtube.yml",
                    "tiktok.yml", "twitch.yml", "kick.yml",
                    "instagram.yml", "store.yml", "vote.yml"
            };
            for (String social : defaultSocials) {
                plugin.saveResource("socials/" + social, false);
            }
        }
    }

    public void loadSocialNetworks() {
        socialByName.clear();
        socialByCommand.clear();
        socialFiles.clear();
        debug.debug("SocialManager", "Loading social networks from folder...");

        File[] files = socialsFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null || files.length == 0) {
            plugin.logWarning("No social network files found in the 'socials' folder.");
            loadRewardsData();
            return;
        }

        Arrays.sort(files, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));

        int loadedCount = 0;
        for (File file : files) {
            if (file.getName().equalsIgnoreCase("template.yml")) {
                continue;
            }
            try {
                YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

                Set<String> keys = config.getKeys(false);
                if (keys.isEmpty()) {
                    plugin.getLogger().warning("Empty social file: " + file.getName());
                    continue;
                }

                String socialName = keys.iterator().next();
                ConfigurationSection section = config.getConfigurationSection(socialName);

                if (section == null) {
                    plugin.getLogger().warning("Invalid section in: " + file.getName());
                    continue;
                }

                String command = section.getString("command");
                List<String> aliases = section.getStringList("aliases");
                String permission = section.getString("permission", "");
                String link = section.getString("link", "");
                String hover = section.getString("hover", "");
                List<String> messages = section.getStringList("message");
                List<String> rewardCommands = section.getStringList("rewards.commands");
                boolean enabled = section.getBoolean("enabled", true);
                boolean registerCommand = section.getBoolean("register-command", true);
                String itemType = section.getString("gui-item.type", "BLOCK");
                String itemValue = section.getString("gui-item.material", "PAPER");

                long cooldownSeconds = section.getLong("cooldown.seconds", 0);
                String sound = section.getString("sound.name", "");
                float soundVolume = (float) section.getDouble("sound.volume", 1.0);
                float soundPitch = (float) section.getDouble("sound.pitch", 1.0);
                boolean showTitle = section.getBoolean("title.enable", false);
                String titleText = section.getString("title.title", "&b{social}").replace("{social}", socialName);
                String subtitleText = section.getString("title.subtitle", "&7Click to visit!");

                if (command == null || command.trim().isEmpty()) {
                    plugin.getLogger().warning("Undefined command in: " + file.getName());
                    continue;
                }

                command = command.trim();
                SocialNetwork social = new SocialNetwork(socialName, command, aliases, permission, link, hover, messages,
                        rewardCommands, enabled, registerCommand, itemType, itemValue, cooldownSeconds,
                        sound, soundVolume, soundPitch, showTitle, titleText, subtitleText);

                String nameKey = socialName.toLowerCase(Locale.ROOT);
                socialByName.put(nameKey, social);
                socialByCommand.put(command.toLowerCase(Locale.ROOT), social);
                if (aliases != null) {
                    for (String alias : aliases) {
                        if (alias != null && !alias.trim().isEmpty()) {
                            socialByCommand.putIfAbsent(alias.trim().toLowerCase(Locale.ROOT), social);
                        }
                    }
                }
                socialFiles.put(nameKey, file);
                loadedCount++;
                debug.debug("SocialManager", "Loaded: " + socialName + " (cmd=" + command + ", enabled=" + enabled + ")");

            } catch (Exception e) {
                plugin.getLogger().severe("Error loading " + file.getName() + ": " + e.getMessage());
                debug.debug("SocialManager", "Failed to load " + file.getName(), e);
            }
        }

        loadRewardsData();

        if (loadedCount > 0) {
            plugin.logInfo("Social networks loaded: " + loadedCount);
        }
        debug.debug("SocialManager", "Finished loading " + loadedCount + " social networks");
    }

    public boolean createNewSocial(String rawName) {
        String safeName = FileUtil.sanitizeFileName(rawName);
        if (safeName == null || !safeName.matches("^[a-zA-Z0-9_-]+$")) {
            return false;
        }
        String lower = safeName.toLowerCase(Locale.ROOT);
        File file = FileUtil.resolveCaseInsensitiveFile(socialsFolder, lower + ".yml");
        if (file.exists()) {
            return false;
        }

        YamlConfiguration config = new YamlConfiguration();
        ConfigurationSection section = config.createSection(lower);
        section.set("enabled", true);
        section.set("register-command", true);
        section.set("command", lower);
        if (lower.length() > 2) {
            section.set("aliases", Collections.singletonList(lower.substring(0, 2)));
        } else {
            section.set("aliases", new ArrayList<String>());
        }
        section.set("permission", "xsocials." + lower);
        section.set("link", "https://example.com/" + lower);
        section.set("gui-item.type", "BLOCK");
        section.set("gui-item.material", "PAPER");
        section.set("hover", "&7Click to visit our " + lower + "!");
        section.set("message", Arrays.asList(
                "<center><gradient:#E7C500:#FCA606><bold>" + lower.toUpperCase(Locale.ROOT) + "</bold></gradient> &8» &7Click the link:",
                "<center>&b{link}"
        ));
        section.set("rewards.commands", new ArrayList<String>());
        section.set("cooldown.seconds", 0);
        section.set("sound.name", "");
        section.set("sound.volume", 1.0);
        section.set("sound.pitch", 1.0);
        section.set("title.enable", false);
        section.set("title.title", "&b{social}");
        section.set("title.subtitle", "&7Click to visit!");

        try {
            config.save(file);
            return true;
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create new social: " + e.getMessage());
            return false;
        }
    }

    private void loadRewardsData() {
        dataFile = new File(plugin.getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            try {
                if (dataFile.getParentFile() != null && !dataFile.getParentFile().exists()) {
                    dataFile.getParentFile().mkdirs();
                }
                dataFile.createNewFile();
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to create data file: " + e.getMessage());
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
    }

    public boolean hasClaimedReward(UUID uuid, String socialName) {
        if (uuid == null || socialName == null || dataConfig == null) return false;
        return dataConfig.getBoolean("rewards." + uuid + "." + socialName.toLowerCase(Locale.ROOT), false);
    }

    public synchronized void setClaimedReward(UUID uuid, String socialName) {
        if (uuid == null || socialName == null || dataConfig == null) return;
        dataConfig.set("rewards." + uuid + "." + socialName.toLowerCase(Locale.ROOT), true);
        try {
            dataConfig.save(dataFile);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to save reward data: " + e.getMessage());
        }
    }

    public void unregisterSocialCommands() {
        for (String cmdName : registeredCommands) {
            try {
                CommandUtil.unregisterCommand(plugin, cmdName);
            } catch (Throwable ignored) {
            }
        }
        registeredCommands.clear();
    }

    public void registerSocialCommands() {
        debug.debug("SocialManager", "Registering dynamic social commands via X-API CommandUtil...");
        unregisterSocialCommands();

        String noPermMsg = plugin.getLanguageManager().getPrefix() + " "
                + plugin.getLanguageManager().getMessage("no-permission");

        for (SocialNetwork social : socialByName.values()) {
            if (!social.isEnabled() || !social.shouldRegisterCommand()) {
                continue;
            }

            DynamicSocialCommand executor = new DynamicSocialCommand(social, plugin);
            String[] aliases = social.getAliases() != null
                    ? social.getAliases().toArray(new String[0])
                    : new String[0];

            Command registered = CommandUtil.registerCommand(
                    plugin,
                    social.getCommand(),
                    executor,
                    executor,
                    "Social command: " + social.getName(),
                    "/" + social.getCommand(),
                    social.hasPermission() ? social.getPermission() : null,
                    aliases
            );

            if (registered != null) {
                registered.setPermissionMessage(noPermMsg);
                registeredCommands.add(registered.getName());
                debug.debug("SocialManager", "Registered command: /" + social.getCommand());
            } else {
                plugin.getLogger().warning("Could not register dynamic command: /" + social.getCommand());
            }
        }
        debug.debug("SocialManager", "Registered " + registeredCommands.size() + " dynamic commands");
    }

    public void reload() {
        debug.debug("SocialManager", "Reloading...");
        loadSocialNetworks();
        registerSocialCommands();
    }

    /**
     * Resolves a social network by command, alias, or social name (case-insensitive).
     */
    public SocialNetwork getSocialNetwork(String identifier) {
        if (identifier == null || identifier.isEmpty()) return null;
        String key = identifier.toLowerCase(Locale.ROOT);
        SocialNetwork byName = socialByName.get(key);
        if (byName != null) return byName;
        return socialByCommand.get(key);
    }

    public SocialNetwork getSocialNetworkByName(String socialName) {
        if (socialName == null || socialName.isEmpty()) return null;
        return socialByName.get(socialName.toLowerCase(Locale.ROOT));
    }

    public Collection<SocialNetwork> getAllSocialNetworks() {
        return Collections.unmodifiableCollection(socialByName.values());
    }

    /**
     * Returns social networks keyed by lowercase social name.
     */
    public Map<String, SocialNetwork> getSocialNetworks() {
        return Collections.unmodifiableMap(socialByName);
    }

    public File getSocialFile(String socialName) {
        if (socialName == null) return null;
        return socialFiles.get(socialName.toLowerCase(Locale.ROOT));
    }

    public void executeSocialCommand(CommandSender sender, SocialNetwork social) {
        debug.debug("SocialManager", "Executing '" + social.getName() + "' for " + sender.getName());
        if (!social.isEnabled()) {
            debug.debug("SocialManager", "Social '" + social.getName() + "' is disabled");
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " "
                    + plugin.getLanguageManager().getMessage("social-not-found").replace("{social}", social.getName()));
            return;
        }

        if (social.hasPermission() && !sender.hasPermission(social.getPermission())) {
            ColorUtils.send(sender, plugin.getLanguageManager().getPrefix() + " "
                    + plugin.getLanguageManager().getMessage("no-permission"));
            return;
        }

        if (!(sender instanceof Player)) {
            for (String message : social.getMessages()) {
                String line = message.replace("{link}", social.getLink()).replace("{player}", "Console");
                ColorUtils.send(sender, ColorUtils.translate(line));
            }
            return;
        }

        Player player = (Player) sender;
        long effectiveCooldown = plugin.getStatsManager().getCooldownDuration(social.getName());

        // Cooldown check (supports both per-social and global cooldown.seconds)
        if (effectiveCooldown > 0 && plugin.getStatsManager().isOnCooldown(player.getUniqueId(), social.getName())) {
            long remaining = plugin.getStatsManager().getCooldownRemaining(player.getUniqueId(), social.getName());
            String cooldownMsg = plugin.getLanguageManager().getMessage("cooldown-wait", String.valueOf(remaining));
            if (cooldownMsg.contains("Message not found:") || cooldownMsg.contains("Mensaje no encontrado:")) {
                cooldownMsg = ChatColor.RED + "You must wait " + remaining + " seconds before using this social again!";
            }
            ColorUtils.send(player, plugin.getLanguageManager().getPrefix() + " " + cooldownMsg);
            return;
        }

        // First-visit reward logic
        if (plugin.getConfig().getBoolean("rewards.enable", true)) {
            if (!hasClaimedReward(player.getUniqueId(), social.getName())) {
                List<String> rewards = social.getRewardCommands();
                if (rewards != null && !rewards.isEmpty()) {
                    String safePlayerName = sanitizePlayerName(player.getName());
                    SchedulerUtil.runSync(plugin, () -> {
                        for (String cmd : rewards) {
                            if (cmd == null || cmd.trim().isEmpty()) continue;
                            String cleanCmd = cmd.trim();
                            if (cleanCmd.startsWith("/")) {
                                cleanCmd = cleanCmd.substring(1);
                            }
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cleanCmd.replace("{player}", safePlayerName));
                        }
                    });
                    setClaimedReward(player.getUniqueId(), social.getName());
                    String rewardMsg = plugin.getLanguageManager().getMessage(player, "reward-received")
                            .replace("{social}", social.getName());
                    ColorUtils.send(player, plugin.getLanguageManager().getPrefix() + " " + rewardMsg);
                }
            }
        }

        // Interactive messages
        String link = social.getLink() != null ? social.getLink() : "";
        String rawHover = social.getHover() != null ? social.getHover().replace("{link}", link).replace("{player}", player.getName()) : "";

        for (String message : social.getMessages()) {
            String processed = message.replace("{link}", link).replace("{player}", player.getName());
            if (!link.isEmpty() && processed.contains(link)) {
                ColorUtils.sendInteractiveLink(player, processed, link, rawHover);
            } else {
                ColorUtils.send(player, ColorUtils.translate(player, processed));
            }
        }

        // Play sound (X-API SoundUtil supports 1.8.8 through 1.21.3+ registries)
        if (social.getSound() != null && !social.getSound().isEmpty() && !social.getSound().equalsIgnoreCase("none")) {
            SoundUtil.play(player, social.getSound(), social.getSoundVolume(), social.getSoundPitch());
        }

        // Show title (cross-version safe + PAPI + colors)
        if (social.showTitle()) {
            String titleText = ColorUtils.translate(player,
                    social.getTitleText().replace("{social}", social.getName()).replace("{link}", link).replace("{player}", player.getName()));
            String subtitleText = ColorUtils.translate(player,
                    social.getSubtitleText().replace("{social}", social.getName()).replace("{link}", link).replace("{player}", player.getName()));
            ColorUtils.sendTitle(player, titleText, subtitleText, 10, 60, 20);
        }

        // Set cooldown and increment stats
        if (effectiveCooldown > 0) {
            plugin.getStatsManager().setCooldown(player.getUniqueId(), social.getName());
        }
        plugin.getStatsManager().incrementUse(social.getName());
    }

    private String sanitizePlayerName(String name) {
        if (name == null) return "unknown";
        return name.replaceAll("[^a-zA-Z0-9_]", "");
    }
}

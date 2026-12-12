package com.fabian.xsocials.managers;

import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.models.SocialNetwork;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class StatsManager {

    private final XSocials plugin;
    private final DebugLogger.Context debug;
    private final File statsFile;
    private YamlConfiguration statsConfig;
    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();

    public StatsManager(XSocials plugin) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
        this.statsFile = new File(plugin.getDataFolder(), "stats.yml");
        debug.debug("StatsManager", "Initializing...");
        loadStats();
    }

    private synchronized void loadStats() {
        if (!statsFile.exists()) {
            try {
                if (statsFile.getParentFile() != null && !statsFile.getParentFile().exists()) {
                    statsFile.getParentFile().mkdirs();
                }
                statsFile.createNewFile();
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to create stats file: " + e.getMessage());
            }
        }
        statsConfig = YamlConfiguration.loadConfiguration(statsFile);
        if (!statsConfig.isSet("total-uses")) {
            statsConfig.set("total-uses", 0);
        }
        if (!statsConfig.isSet("socials")) {
            statsConfig.createSection("socials");
        }
        debug.debug("StatsManager", "Stats loaded (total-uses=" + statsConfig.getInt("total-uses", 0) + ")");
    }

    public synchronized void incrementUse(String socialName) {
        if (socialName == null || socialName.isEmpty()) return;
        String key = socialName.toLowerCase(Locale.ROOT);
        statsConfig.set("total-uses", statsConfig.getInt("total-uses", 0) + 1);
        statsConfig.set("socials." + key + ".uses", statsConfig.getInt("socials." + key + ".uses", 0) + 1);
        debug.debug("StatsManager", "Incremented use for '" + socialName + "'");
        saveStats();
    }

    public synchronized int getTotalUses() {
        return statsConfig.getInt("total-uses", 0);
    }

    public synchronized int getSocialUses(String socialName) {
        if (socialName == null) return 0;
        return statsConfig.getInt("socials." + socialName.toLowerCase(Locale.ROOT) + ".uses", 0);
    }

    public synchronized Map<String, Integer> getAllSocialUses() {
        Map<String, Integer> result = new HashMap<>();
        ConfigurationSection section = statsConfig.getConfigurationSection("socials");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                result.put(key, statsConfig.getInt("socials." + key + ".uses", 0));
            }
        }
        return result;
    }

    public long getCooldownDuration(String socialName) {
        SocialNetwork social = plugin.getSocialManager().getSocialNetwork(socialName);
        if (social != null && social.getCooldownSeconds() > 0) {
            return social.getCooldownSeconds();
        }
        return Math.max(0L, plugin.getConfig().getLong("cooldown.seconds", 0));
    }

    public boolean isOnCooldown(UUID playerUuid, String socialName) {
        if (playerUuid == null || socialName == null) return false;
        long cooldownSeconds = getCooldownDuration(socialName);
        if (cooldownSeconds <= 0) return false;
        Map<String, Long> playerCooldowns = cooldowns.get(playerUuid);
        if (playerCooldowns == null) return false;
        Long lastUse = playerCooldowns.get(socialName.toLowerCase(Locale.ROOT));
        if (lastUse == null) return false;
        return (System.currentTimeMillis() - lastUse) < (cooldownSeconds * 1000L);
    }

    public long getCooldownRemaining(UUID playerUuid, String socialName) {
        if (playerUuid == null || socialName == null) return 0L;
        Map<String, Long> playerCooldowns = cooldowns.get(playerUuid);
        if (playerCooldowns == null) return 0L;
        Long lastUse = playerCooldowns.get(socialName.toLowerCase(Locale.ROOT));
        if (lastUse == null) return 0L;
        long cooldownSeconds = getCooldownDuration(socialName);
        if (cooldownSeconds <= 0) return 0L;
        long remainingMs = (cooldownSeconds * 1000L) - (System.currentTimeMillis() - lastUse);
        if (remainingMs <= 0) return 0L;
        return (remainingMs + 999L) / 1000L;
    }

    public void setCooldown(UUID playerUuid, String socialName) {
        if (playerUuid == null || socialName == null) return;
        cooldowns.computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>())
                .put(socialName.toLowerCase(Locale.ROOT), System.currentTimeMillis());
    }

    public void clearCooldowns(UUID playerUuid) {
        if (playerUuid != null) {
            cooldowns.remove(playerUuid);
        }
    }

    private synchronized void saveStats() {
        try {
            statsConfig.save(statsFile);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to save stats: " + e.getMessage());
            debug.debug("StatsManager", "Failed to save stats", e);
        }
    }

    public void reload() {
        debug.debug("StatsManager", "Reloading...");
        loadStats();
    }
}
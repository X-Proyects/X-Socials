package com.fabian.xsocials.managers;

import com.fabian.xapi.colors.TextUtil;
import com.fabian.xapi.config.ConfigUpdater;
import com.fabian.xapi.scheduler.SchedulerUtil;
import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Automated announcement manager supporting Chat (interactive hover/cmd/url tags),
 * ActionBar (cross-version 1.8.8–1.21+), and animated countdown BossBars (1.9–1.21+).
 */
public class BroadcastManager {

    public enum Channel {
        CHAT,
        ACTIONBAR,
        BOSSBAR
    }

    private static final class BroadcastEntry {
        final String key;
        final String rawTypeOverride;
        final List<String> messages;
        final String actionBarText;
        final String bossBarText;
        final String bossBarColor;
        final String bossBarStyle;
        final Integer bossBarDurationSec;
        final Boolean bossBarProgress;

        BroadcastEntry(String key, String rawTypeOverride, List<String> messages,
                       String actionBarText, String bossBarText,
                       String bossBarColor, String bossBarStyle,
                       Integer bossBarDurationSec, Boolean bossBarProgress) {
            this.key = key;
            this.rawTypeOverride = rawTypeOverride;
            this.messages = messages;
            this.actionBarText = actionBarText;
            this.bossBarText = bossBarText;
            this.bossBarColor = bossBarColor;
            this.bossBarStyle = bossBarStyle;
            this.bossBarDurationSec = bossBarDurationSec;
            this.bossBarProgress = bossBarProgress;
        }
    }

    private final XSocials plugin;
    private final DebugLogger.Context debug;
    private File broadcastsFile;
    private YamlConfiguration broadcastsConfig;
    private List<BroadcastEntry> broadcastEntries;
    private Object broadcastTask;
    private Object activeBossBarTask;
    private volatile Object activeBossBar;
    private int currentIndex = 0;
    private final Random random = new Random();

    public BroadcastManager(XSocials plugin) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
        debug.debug("BroadcastManager", "Initializing...");
        setupFile();
        startTask();
    }

    private void setupFile() {
        broadcastsFile = new File(plugin.getDataFolder(), "broadcasts.yml");
        if (!broadcastsFile.exists()) {
            plugin.saveResource("broadcasts.yml", false);
        } else {
            ConfigUpdater.update(plugin, "broadcasts.yml", broadcastsFile);
        }
        broadcastsConfig = YamlConfiguration.loadConfiguration(broadcastsFile);

        broadcastEntries = new ArrayList<>();
        for (String key : broadcastsConfig.getKeys(false)) {
            ConfigurationSection section = broadcastsConfig.getConfigurationSection(key);
            if (section == null) continue;

            String typeOverride = section.getString("type", null);
            List<String> lines = section.getStringList("message");
            String actionbar = section.getString("actionbar", "");
            String bossbarText = section.getString("bossbar.text", "");
            String bossbarColor = section.getString("bossbar.color", null);
            String bossbarStyle = section.getString("bossbar.style", null);
            Integer bossbarDuration = section.isSet("bossbar.duration")
                    ? section.getInt("bossbar.duration") : null;
            Boolean bossbarProgress = section.isSet("bossbar.progress")
                    ? section.getBoolean("bossbar.progress") : null;

            boolean hasContent = !lines.isEmpty() || !actionbar.isEmpty() || !bossbarText.isEmpty();
            if (hasContent) {
                broadcastEntries.add(new BroadcastEntry(
                        key, typeOverride, lines, actionbar, bossbarText,
                        bossbarColor, bossbarStyle, bossbarDuration, bossbarProgress
                ));
            }
        }
        currentIndex = 0;
        debug.debug("BroadcastManager", "Loaded " + broadcastEntries.size() + " broadcast entries");
    }

    public void startTask() {
        shutdown();

        if (!plugin.getConfig().getBoolean("broadcasts.enable", true) || broadcastEntries.isEmpty()) {
            debug.debug("BroadcastManager", "Broadcasts disabled or empty, not starting timer");
            return;
        }

        long intervalSeconds = plugin.getConfig().getLong("broadcasts.interval", 300);
        if (intervalSeconds <= 0) {
            debug.debug("BroadcastManager", "Broadcast interval <= 0, not starting timer");
            return;
        }

        long intervalTicks = intervalSeconds * 20L;
        debug.debug("BroadcastManager", "Starting broadcast timer (interval=" + intervalSeconds + "s / " + intervalTicks + " ticks)");
        broadcastTask = SchedulerUtil.runTimer(plugin, this::sendBroadcast, intervalTicks, intervalTicks);
    }

    private void sendBroadcast() {
        if (broadcastEntries.isEmpty()) return;
        if (Bukkit.getOnlinePlayers().isEmpty()) return;

        BroadcastEntry entry;
        if (plugin.getConfig().getBoolean("broadcasts.random", false)) {
            entry = broadcastEntries.get(random.nextInt(broadcastEntries.size()));
        } else {
            if (currentIndex >= broadcastEntries.size()) {
                currentIndex = 0;
            }
            entry = broadcastEntries.get(currentIndex);
            currentIndex = (currentIndex + 1) % broadcastEntries.size();
        }

        Set<Channel> channels = resolveChannels(entry);
        debug.debug("BroadcastManager", "Sending broadcast #" + entry.key + " channels=" + channels);

        if (channels.contains(Channel.CHAT) && !entry.messages.isEmpty()) {
            for (String msg : entry.messages) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    ColorUtils.sendInteractiveHoverMessage(player, msg);
                }
            }
        }

        if (channels.contains(Channel.ACTIONBAR)) {
            String abText = resolveSingleLine(entry.actionBarText, entry.bossBarText, entry.messages);
            if (!abText.isEmpty()) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    TextUtil.sendActionBar(player, abText);
                }
            }
        }

        if (channels.contains(Channel.BOSSBAR)) {
            String bbText = resolveSingleLine(entry.bossBarText, entry.actionBarText, entry.messages);
            if (!bbText.isEmpty()) {
                showBossBarBroadcast(entry, bbText);
            }
        }
    }

    private Set<Channel> resolveChannels(BroadcastEntry entry) {
        String spec = entry.rawTypeOverride;
        if (spec == null || spec.trim().isEmpty()) {
            spec = plugin.getConfig().getString("broadcasts.default-type", "CHAT");
        }
        Set<Channel> channels = EnumSet.noneOf(Channel.class);
        if (spec != null) {
            String upper = spec.toUpperCase(Locale.ROOT);
            if (upper.contains("ALL")) {
                return EnumSet.allOf(Channel.class);
            }
            if (upper.contains("CHAT")) channels.add(Channel.CHAT);
            if (upper.contains("ACTIONBAR") || upper.contains("ACTION_BAR")) channels.add(Channel.ACTIONBAR);
            if (upper.contains("BOSSBAR") || upper.contains("BOSS_BAR")) channels.add(Channel.BOSSBAR);
        }
        if (channels.isEmpty()) {
            channels.add(Channel.CHAT);
        }
        return channels;
    }

    private String resolveSingleLine(String primary, String secondary, List<String> fallbackLines) {
        if (primary != null && !primary.trim().isEmpty()) {
            return ColorUtils.stripInteractiveTags(primary);
        }
        if (secondary != null && !secondary.trim().isEmpty()) {
            return ColorUtils.stripInteractiveTags(secondary);
        }
        if (fallbackLines != null) {
            for (String line : fallbackLines) {
                if (line == null) continue;
                String stripped = ColorUtils.stripInteractiveTags(line).trim();
                String noFormat = stripped.replaceAll("(?i)&[0-9a-fk-or]", "").replaceAll("[\\s\\-_=━]+", "");
                if (!stripped.isEmpty() && !noFormat.isEmpty()) {
                    return stripped;
                }
            }
        }
        return "";
    }

    private void showBossBarBroadcast(BroadcastEntry entry, String rawText) {
        clearActiveBossBar();

        if (!isBossBarSupported()) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                TextUtil.sendActionBar(player, rawText);
            }
            return;
        }

        String colorName = entry.bossBarColor != null
                ? entry.bossBarColor
                : plugin.getConfig().getString("broadcasts.bossbar.color", "BLUE");
        String styleName = entry.bossBarStyle != null
                ? entry.bossBarStyle
                : plugin.getConfig().getString("broadcasts.bossbar.style", "SEGMENTED_10");
        int durationSec = entry.bossBarDurationSec != null
                ? entry.bossBarDurationSec
                : plugin.getConfig().getInt("broadcasts.bossbar.duration-seconds", 10);
        boolean animateProgress = entry.bossBarProgress != null
                ? entry.bossBarProgress
                : plugin.getConfig().getBoolean("broadcasts.bossbar.progress-animation", true);

        durationSec = Math.max(1, Math.min(120, durationSec));
        String title = TextUtil.translateColors(rawText);

        Object barObj = BossBarBridge.createAndShow(title, colorName, styleName);
        if (barObj == null) return;
        this.activeBossBar = barObj;

        final long totalTicks = durationSec * 20L;
        if (animateProgress) {
            final long[] elapsed = {0L};
            this.activeBossBarTask = SchedulerUtil.runTimer(plugin, () -> {
                elapsed[0] += 2L;
                if (elapsed[0] >= totalTicks || activeBossBar != barObj) {
                    if (activeBossBar == barObj) {
                        clearActiveBossBar();
                    } else {
                        BossBarBridge.remove(barObj);
                    }
                    return;
                }
                double progress = Math.max(0.0, Math.min(1.0, 1.0 - ((double) elapsed[0] / totalTicks)));
                BossBarBridge.setProgress(barObj, progress);
            }, 2L, 2L);
        } else {
            this.activeBossBarTask = SchedulerUtil.runLater(plugin, () -> {
                if (activeBossBar == barObj) {
                    clearActiveBossBar();
                } else {
                    BossBarBridge.remove(barObj);
                }
            }, totalTicks);
        }
    }

    private void clearActiveBossBar() {
        if (activeBossBarTask != null) {
            SchedulerUtil.cancelTask(activeBossBarTask);
            activeBossBarTask = null;
        }
        if (activeBossBar != null) {
            if (isBossBarSupported()) {
                BossBarBridge.remove(activeBossBar);
            }
            activeBossBar = null;
        }
    }

    public void shutdown() {
        clearActiveBossBar();
        if (broadcastTask != null) {
            SchedulerUtil.cancelTask(broadcastTask);
            broadcastTask = null;
        }
    }

    public void reload() {
        debug.debug("BroadcastManager", "Reloading...");
        setupFile();
        startTask();
    }

    private static boolean isBossBarSupported() {
        try {
            Class.forName("org.bukkit.boss.BossBar");
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final class BossBarBridge {
        private static Object createAndShow(String title, String colorName, String styleName) {
            BarColor color = parseColor(colorName);
            BarStyle style = parseStyle(styleName);
            BossBar bar = Bukkit.createBossBar(title, color, style);
            bar.setProgress(1.0);
            for (Player player : Bukkit.getOnlinePlayers()) {
                bar.addPlayer(player);
            }
            return bar;
        }

        private static void setProgress(Object barObj, double progress) {
            if (barObj instanceof BossBar) {
                ((BossBar) barObj).setProgress(progress);
            }
        }

        private static void remove(Object barObj) {
            if (barObj instanceof BossBar) {
                ((BossBar) barObj).removeAll();
            }
        }

        private static BarColor parseColor(String name) {
            if (name != null) {
                try {
                    return BarColor.valueOf(name.trim().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ignored) {
                }
            }
            return BarColor.BLUE;
        }

        private static BarStyle parseStyle(String name) {
            if (name != null) {
                try {
                    return BarStyle.valueOf(name.trim().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ignored) {
                }
            }
            return BarStyle.SOLID;
        }
    }
}

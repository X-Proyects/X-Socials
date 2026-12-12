package com.fabian.xsocials.managers;

import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xapi.utils.FileUtil;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.models.SocialNetwork;
import com.fabian.xsocials.utils.ConfigUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SocialNetworkEditorSession {

    private final XSocials plugin;
    private final DebugLogger.Context debug;
    private final String originalName;
    private File file;

    private String name;
    private boolean enabled;
    private boolean registerCommand;
    private String command;
    private List<String> aliases;
    private String permission;
    private String link;
    private String hover;
    private List<String> messages;
    private List<String> rewardCommands;
    private String itemType;
    private String itemValue;
    private long cooldownSeconds;
    private String sound;
    private float soundVolume;
    private float soundPitch;
    private boolean showTitle;
    private String titleText;
    private String subtitleText;

    public SocialNetworkEditorSession(XSocials plugin, SocialNetwork social, File file) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
        this.originalName = social.getName();
        this.name = social.getName();
        this.file = file;
        debug.debug("EditorSession", "Session started for '" + originalName + "'");

        this.enabled = social.isEnabled();
        this.registerCommand = social.shouldRegisterCommand();
        this.command = social.getCommand();
        this.aliases = new ArrayList<>(social.getAliases() != null ? social.getAliases() : new ArrayList<>());
        this.permission = social.getPermission() != null ? social.getPermission() : "";
        this.link = social.getLink() != null ? social.getLink() : "";
        this.hover = social.getHover() != null ? social.getHover() : "";
        this.messages = new ArrayList<>(social.getMessages() != null ? social.getMessages() : new ArrayList<>());
        this.rewardCommands = new ArrayList<>(
                social.getRewardCommands() != null ? social.getRewardCommands() : new ArrayList<>());
        this.itemType = social.getItemType() != null ? social.getItemType() : "BLOCK";
        this.itemValue = social.getItemValue() != null ? social.getItemValue() : "PAPER";
        this.cooldownSeconds = social.getCooldownSeconds();
        this.sound = social.getSound() != null ? social.getSound() : "";
        this.soundVolume = social.getSoundVolume();
        this.soundPitch = social.getSoundPitch();
        this.showTitle = social.showTitle();
        this.titleText = social.getTitleText() != null ? social.getTitleText() : "&b{social}";
        this.subtitleText = social.getSubtitleText() != null ? social.getSubtitleText() : "&7Click to visit!";
    }

    public void setCommand(String command) {
        debug.debug("EditorSession", "setCommand: " + this.command + " -> " + command);
        this.command = command;
    }

    public void setAliases(List<String> aliases) {
        this.aliases = aliases != null ? aliases : new ArrayList<>();
    }

    public void setPermission(String permission) {
        this.permission = permission != null ? permission : "";
    }

    public void setLink(String link) {
        this.link = link != null ? link : "";
    }

    public void setHover(String hover) {
        this.hover = hover != null ? hover : "";
    }

    public void setMessages(List<String> messages) {
        this.messages = messages != null ? messages : new ArrayList<>();
    }

    public void setRewardCommands(List<String> rewardCommands) {
        this.rewardCommands = rewardCommands != null ? rewardCommands : new ArrayList<>();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isRegisterCommand() {
        return registerCommand;
    }

    public void setRegisterCommand(boolean registerCommand) {
        this.registerCommand = registerCommand;
    }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType != null ? itemType : "BLOCK";
    }

    public String getItemValue() {
        return itemValue;
    }

    public void setItemValue(String itemValue) {
        this.itemValue = itemValue != null ? itemValue : "PAPER";
    }

    public long getCooldownSeconds() {
        return cooldownSeconds;
    }

    public void setCooldownSeconds(long cooldownSeconds) {
        this.cooldownSeconds = Math.max(0L, cooldownSeconds);
    }

    public String getSound() {
        return sound;
    }

    public void setSound(String sound) {
        this.sound = sound != null ? sound : "";
    }

    public float getSoundVolume() {
        return soundVolume;
    }

    public void setSoundVolume(float soundVolume) {
        this.soundVolume = Math.max(0.1f, Math.min(2.0f, soundVolume));
    }

    public float getSoundPitch() {
        return soundPitch;
    }

    public void setSoundPitch(float soundPitch) {
        this.soundPitch = Math.max(0.5f, Math.min(2.0f, soundPitch));
    }

    public boolean isShowTitle() {
        return showTitle;
    }

    public void setShowTitle(boolean showTitle) {
        this.showTitle = showTitle;
    }

    public String getTitleText() {
        return titleText;
    }

    public void setTitleText(String titleText) {
        this.titleText = titleText != null ? titleText : "";
    }

    public String getSubtitleText() {
        return subtitleText;
    }

    public void setSubtitleText(String subtitleText) {
        this.subtitleText = subtitleText != null ? subtitleText : "";
    }

    public String getCommand() {
        return command;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public String getPermission() {
        return permission;
    }

    public String getLink() {
        return link;
    }

    public String getHover() {
        return hover;
    }

    public List<String> getMessages() {
        return messages;
    }

    public List<String> getRewardCommands() {
        return rewardCommands;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        debug.debug("EditorSession", "setName: " + this.name + " -> " + name);
        this.name = name;
    }

    /**
     * Builds a temporary SocialNetwork snapshot with current unsaved edits for live preview/testing.
     */
    public SocialNetwork toPreviewSnapshot() {
        return new SocialNetwork(
                name, command, aliases, permission, link, hover, messages, rewardCommands,
                true, registerCommand, itemType, itemValue, cooldownSeconds,
                sound, soundVolume, soundPitch, showTitle, titleText, subtitleText
        );
    }

    public boolean hasChanges() {
        if (!originalName.equals(name)) return true;
        SocialNetwork original = plugin.getSocialManager().getSocialNetworkByName(originalName);
        if (original == null) return true;
        String origPerm = original.getPermission() != null ? original.getPermission() : "";
        String origLink = original.getLink() != null ? original.getLink() : "";
        String origHover = original.getHover() != null ? original.getHover() : "";
        String origType = original.getItemType() != null ? original.getItemType() : "BLOCK";
        String origVal = original.getItemValue() != null ? original.getItemValue() : "PAPER";
        String origSound = original.getSound() != null ? original.getSound() : "";
        String origTitle = original.getTitleText() != null ? original.getTitleText() : "";
        String origSubtitle = original.getSubtitleText() != null ? original.getSubtitleText() : "";

        return enabled != original.isEnabled()
                || registerCommand != original.shouldRegisterCommand()
                || !command.equals(original.getCommand())
                || !permission.equals(origPerm)
                || !link.equals(origLink)
                || !hover.equals(origHover)
                || !itemType.equals(origType)
                || !itemValue.equals(origVal)
                || cooldownSeconds != original.getCooldownSeconds()
                || !sound.equals(origSound)
                || Float.compare(soundVolume, original.getSoundVolume()) != 0
                || Float.compare(soundPitch, original.getSoundPitch()) != 0
                || showTitle != original.showTitle()
                || !titleText.equals(origTitle)
                || !subtitleText.equals(origSubtitle)
                || !aliases.equals(original.getAliases() != null ? original.getAliases() : new ArrayList<String>())
                || !messages.equals(original.getMessages() != null ? original.getMessages() : new ArrayList<String>())
                || !rewardCommands.equals(original.getRewardCommands() != null ? original.getRewardCommands() : new ArrayList<String>());
    }

    public void save() {
        debug.debug("EditorSession", "Saving session for '" + originalName + "'...");
        if (file == null || !file.exists()) {
            plugin.getLogger().severe("Cannot save session: File not found " + (file != null ? file.getName() : "null"));
            return;
        }

        if (!originalName.equals(name)) {
            String safeName = FileUtil.sanitizeFileName(name);
            if (safeName != null && safeName.matches("^[a-zA-Z0-9_-]+$")) {
                File newFile = new File(file.getParentFile(), safeName.toLowerCase(Locale.ROOT) + ".yml");
                if (newFile.exists()) {
                    plugin.getLogger().warning("Cannot rename social '" + originalName + "' to '" + safeName + "': target file already exists.");
                } else if (file.renameTo(newFile)) {
                    this.file = newFile;
                    ConfigUtils.renameRootKey(this.file, originalName, safeName);
                    plugin.getLogger().info("Renamed social file from " + originalName + " to " + safeName);
                } else {
                    plugin.getLogger().warning("Failed to rename social file from " + originalName + " to " + safeName);
                }
            } else {
                plugin.getLogger().warning("Invalid social name '" + name + "'; keeping original name '" + originalName + "'.");
            }
        }

        ConfigUtils.updateBoolean(file, "enabled", enabled);
        ConfigUtils.updateBoolean(file, "register-command", registerCommand);
        ConfigUtils.updateKey(file, "command", command);
        ConfigUtils.updateKey(file, "permission", permission);
        ConfigUtils.updateKey(file, "link", link);
        ConfigUtils.updateKey(file, "hover", hover);
        ConfigUtils.updateKey(file, "gui-item.type", itemType);
        ConfigUtils.updateKey(file, "gui-item.material", itemValue);
        ConfigUtils.updateNumber(file, "cooldown.seconds", cooldownSeconds);
        ConfigUtils.updateKey(file, "sound.name", sound);
        ConfigUtils.updateNumber(file, "sound.volume", Math.round(soundVolume * 10.0f) / 10.0f);
        ConfigUtils.updateNumber(file, "sound.pitch", Math.round(soundPitch * 10.0f) / 10.0f);
        ConfigUtils.updateBoolean(file, "title.enable", showTitle);
        ConfigUtils.updateKey(file, "title.title", titleText);
        ConfigUtils.updateKey(file, "title.subtitle", subtitleText);

        ConfigUtils.updateList(file, "aliases", aliases);
        ConfigUtils.updateList(file, "message", messages);
        ConfigUtils.updateList(file, "rewards.commands", rewardCommands);

        plugin.getSocialManager().reload();
        debug.debug("EditorSession", "Session saved for '" + originalName + "'");
    }
}

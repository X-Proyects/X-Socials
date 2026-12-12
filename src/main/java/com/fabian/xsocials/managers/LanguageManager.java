package com.fabian.xsocials.managers;

import com.fabian.xapi.XAPI;
import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;
import com.fabian.xsocials.utils.ColorUtils;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Locale;

/**
 * Facade around X-API {@link com.fabian.xapi.language.LanguageManager},
 * using flat {@code messages/<lang>.yml} files and preserving {@code <center>} centering support.
 */
public class LanguageManager {

    private static final String[] DEFAULT_LANGS = {"en", "es", "pt", "ja", "ru", "custom"};
    private static final String DEFAULT_PREFIX = "&8[&bX-Socials&8]&r";

    private final XSocials plugin;
    private final DebugLogger.Context debug;
    private final com.fabian.xapi.language.LanguageManager delegate;

    public LanguageManager(XSocials plugin) {
        this.plugin = plugin;
        this.debug = DebugLogger.forPlugin(plugin, "X-Socials");
        String lang = plugin.getConfig().getString("language", "en").toLowerCase(Locale.ROOT);
        String prefix = plugin.getConfig().getString("prefix", DEFAULT_PREFIX);
        this.delegate = XAPI.createLanguageManager(plugin, lang, prefix, true, DEFAULT_LANGS);
        syncConfigLanguageIfFallback();
        debug.debug("LanguageManager", "Initialized via X-API (active=" + getCurrentLanguage() + ")");
    }

    private void syncConfigLanguageIfFallback() {
        String configured = plugin.getConfig().getString("language", "en").toLowerCase(Locale.ROOT);
        String actual = delegate.getCurrentLanguage();
        if (actual != null && !actual.equalsIgnoreCase(configured) && !configured.equalsIgnoreCase("en")) {
            plugin.logWarning("Language file '" + configured + ".yml' not found or invalid! Falling back to EN.");
        }
    }

    public String getMessage(String key) {
        return ColorUtils.translate(delegate.getMessage(key));
    }

    public String getMessage(String key, String... replacements) {
        String raw = delegate.getMessage(key, (Object[]) replacements);
        return ColorUtils.translate(raw);
    }

    public String getMessage(CommandSender sender, String key, String... replacements) {
        String raw = (replacements == null || replacements.length == 0)
                ? delegate.getMessage(sender, key)
                : delegate.getMessage(sender, key, (Object[]) replacements);
        return ColorUtils.translate(raw);
    }

    public String getMessageNamed(String key, Object... keyValues) {
        return ColorUtils.translate(delegate.getMessageNamed(key, keyValues));
    }

    public String getMessageNamed(CommandSender sender, String key, Object... keyValues) {
        return ColorUtils.translate(delegate.getMessageNamed(sender, key, keyValues));
    }

    /**
     * Returns raw template prefixed with plugin prefix for X-API UpdateChecker.
     */
    public String getRawForUpdater(String key) {
        String raw = delegate.getRawMessage(key);
        if (raw == null) return null;
        String p = delegate.getPrefix();
        String base = (p != null && !p.isEmpty())
                ? (Character.isWhitespace(p.charAt(p.length() - 1)) ? p + raw : p + " " + raw)
                : raw;
        if ("update-available".equals(key)) {
            base = base.replace("{0}", "%current%").replace("{1}", "%latest%");
        } else if ("update-download".equals(key)) {
            base = base.replace("{0}", "%url%");
        }
        return base;
    }

    public String getPrefix() {
        String prefix = plugin.getConfig().getString("prefix", DEFAULT_PREFIX);
        return ColorUtils.translate(prefix);
    }

    public String getCurrentLanguage() {
        return delegate.getCurrentLanguage();
    }

    public boolean isCurrentLanguage(String langCode) {
        return delegate.getCurrentLanguage().equalsIgnoreCase(normalizeLangCode(langCode));
    }

    public List<String> getAvailableLanguages() {
        return delegate.getAvailableLanguages();
    }

    public boolean forceReloadMessages(String langCode) {
        return delegate.forceKeep(normalizeLangCode(langCode));
    }

    public int forceReloadAllMessages() {
        return delegate.forceKeep();
    }

    public boolean forceResetMessages(String langCode) {
        return delegate.forceNew(normalizeLangCode(langCode));
    }

    public int forceResetAllMessages() {
        return delegate.forceNew();
    }

    public void reload() {
        String lang = plugin.getConfig().getString("language", "en").toLowerCase(Locale.ROOT);
        String prefix = plugin.getConfig().getString("prefix", DEFAULT_PREFIX);
        delegate.reload(lang, prefix);
        syncConfigLanguageIfFallback();
        debug.debug("LanguageManager", "Reloaded language: " + getCurrentLanguage());
    }

    private String normalizeLangCode(String langCode) {
        if (langCode == null) return "en";
        String code = langCode.trim().toLowerCase(Locale.ROOT);
        if (code.endsWith(".yml")) {
            code = code.substring(0, code.length() - 4);
        }
        return code;
    }
}

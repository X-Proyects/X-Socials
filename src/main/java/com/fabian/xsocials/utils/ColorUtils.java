package com.fabian.xsocials.utils;

import com.fabian.xapi.colors.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Color, centering, title, and interactive link/command formatting bridge over X-API's {@link TextUtil}.
 */
public final class ColorUtils {

    private static volatile Method sendTitle5Arg;
    private static volatile boolean sendTitleChecked = false;

    private ColorUtils() {
    }

    /**
     * Translates colors (&amp;, &#RRGGBB, &amp;x hex, MiniMessage) via X-API {@link TextUtil}
     * and applies optional {@code <center>...</center>} chat centering.
     */
    public static String translate(String text) {
        if (text == null || text.isEmpty()) return text;

        boolean center = false;
        if (text.contains("<center>") || text.contains("</center>")) {
            center = true;
            text = text.replace("<center>", "").replace("</center>", "");
        }

        String result = TextUtil.translateColors(text);
        if (center) {
            result = centerText(result);
        }
        return result;
    }

    public static String translate(Player player, String text) {
        if (text == null || text.isEmpty()) return text;
        if (player != null) {
            text = TextUtil.applyPapi(player, text);
        }
        return translate(text);
    }

    public static String translateColors(String text) {
        return TextUtil.translateColors(text);
    }

    public static String applyPapi(Player player, String text) {
        return TextUtil.applyPapi(player, text);
    }

    /**
     * Strips interactive chat tags ([hover="..."], [cmd="..."], [url="..."], <center>) for ActionBar/BossBar output.
     */
    public static String stripInteractiveTags(String text) {
        if (text == null || text.isEmpty()) return "";
        String cleaned = text.replace("<center>", "").replace("</center>", "");
        cleaned = cleaned.replaceAll("\\[(?:hover|cmd|url)=\"[^\"]*\"\\]", "");
        cleaned = cleaned.replaceAll("\\[/(?:hover|cmd|url)\\]", "");
        return cleaned;
    }

    /**
     * Sends a pre-formatted string to a CommandSender, stripping § codes for console.
     */
    public static void send(CommandSender sender, String message) {
        if (sender == null || message == null || message.isEmpty()) return;
        if (sender instanceof Player) {
            sender.sendMessage(message);
        } else {
            sender.sendMessage(ChatColor.stripColor(message));
        }
    }

    /**
     * Sends an interactive clickable URL message with hover text to a player.
     */
    public static void sendInteractiveLink(Player player, String rawMessageWithPlaceholders, String link, String rawHover) {
        if (player == null || rawMessageWithPlaceholders == null) return;

        String processed = TextUtil.applyPapi(player, rawMessageWithPlaceholders);
        boolean center = processed.contains("<center>") || processed.contains("</center>");
        String cleanRaw = processed.replace("<center>", "").replace("</center>", "");
        String hoverResolved = TextUtil.applyPapi(player, rawHover != null && !rawHover.isEmpty() ? rawHover : "Click to visit!");

        if (link != null && !link.isEmpty()) {
            if (TextUtil.isAdventureAvailable()) {
                try {
                    String prefixSpaces = "";
                    if (center) {
                        String legacyTranslated = TextUtil.translateColors(cleanRaw);
                        prefixSpaces = computeCenterPadding(legacyTranslated);
                    }
                    AdventureLinkBridge.sendLink(player, prefixSpaces, cleanRaw, link, hoverResolved);
                    return;
                } catch (Throwable ignored) {
                }
            }

            if (isBungeeChatAvailable()) {
                String legacyMsg = translate(processed);
                String legacyHover = TextUtil.translateColors(hoverResolved);
                sendBungeeLink(player, legacyMsg, link, legacyHover);
                return;
            }
        }

        player.sendMessage(translate(processed));
    }

    /**
     * Sends a message supporting nested {@code [hover="..."]}, {@code [cmd="..."]}, and {@code [url="..."]} tags.
     */
    public static void sendInteractiveHoverMessage(Player player, String rawMsg) {
        if (player == null || rawMsg == null) return;

        String withPapi = TextUtil.applyPapi(player, rawMsg);
        boolean hasTags = withPapi.contains("[hover=\"") || withPapi.contains("[cmd=\"") || withPapi.contains("[url=\"");
        if (!hasTags) {
            player.sendMessage(translate(withPapi));
            return;
        }

        if (TextUtil.isAdventureAvailable()) {
            try {
                AdventureLinkBridge.sendTaggedMessage(player, withPapi);
                return;
            } catch (Throwable ignored) {
            }
        }

        if (isBungeeChatAvailable()) {
            sendBungeeTaggedMessage(player, withPapi);
            return;
        }

        player.sendMessage(translate(stripInteractiveTags(withPapi)));
    }

    /**
     * Cross-version safe title sender (1.8.8–1.21+).
     */
    @SuppressWarnings("deprecation")
    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        if (player == null) return;
        String t = title != null ? title : "";
        String s = subtitle != null ? subtitle : "";

        if (!sendTitleChecked) {
            synchronized (ColorUtils.class) {
                if (!sendTitleChecked) {
                    try {
                        sendTitle5Arg = Player.class.getMethod("sendTitle", String.class, String.class, int.class, int.class, int.class);
                    } catch (Throwable ignored) {
                        sendTitle5Arg = null;
                    } finally {
                        sendTitleChecked = true;
                    }
                }
            }
        }

        if (sendTitle5Arg != null) {
            try {
                sendTitle5Arg.invoke(player, t, s, fadeIn, stay, fadeOut);
                return;
            } catch (Throwable ignored) {
            }
        }
        try {
            player.sendTitle(t, s);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Centers text in Minecraft chat.
     */
    public static String centerText(String message) {
        if (message == null || message.isEmpty()) return "";
        return computeCenterPadding(message) + message;
    }

    private static String computeCenterPadding(String translatedMessage) {
        if (translatedMessage == null || translatedMessage.isEmpty()) return "";
        int messagePxSize = 0;
        boolean previousCode = false;
        boolean isBold = false;
        for (int i = 0; i < translatedMessage.length(); i++) {
            char c = translatedMessage.charAt(i);
            if (c == '\u00a7') {
                previousCode = true;
            } else if (previousCode) {
                previousCode = false;
                if (c == 'l' || c == 'L') {
                    isBold = true;
                } else if ("0123456789abcdefxrABCDEFXR".indexOf(c) != -1) {
                    isBold = false;
                }
            } else {
                int charInfo = getCharWidth(c);
                messagePxSize += charInfo;
                if (isBold) messagePxSize += 1;
                messagePxSize += 1;
            }
        }
        int halvedMessageSize = messagePxSize / 2;
        int toCompensate = 154 - halvedMessageSize;
        int spaceLength = 4;
        int compensated = 0;
        StringBuilder sb = new StringBuilder();
        while (compensated < toCompensate) {
            sb.append(' ');
            compensated += spaceLength;
        }
        return sb.toString();
    }

    private static int getCharWidth(char c) {
        if (c == 'i' || c == '!' || c == '.' || c == ',' || c == ':' || c == ';' || c == '|' || c == '\'') return 1;
        if (c == 'l' || c == '`') return 2;
        if (c == 'I' || c == '[' || c == ']' || c == '"' || c == ' ') return 3;
        if (c == 'f' || c == 'k' || c == 't' || c == '(' || c == ')' || c == '{' || c == '}' || c == '<' || c == '>') return 4;
        if (c == '@') return 6;
        return 5;
    }

    // ──────────────────────────────────────────────────────
    //  TAG PARSER (hover, cmd, url)
    // ──────────────────────────────────────────────────────

    private static final class TextSegment {
        final String text;
        final String hover;
        final String cmd;
        final String url;

        TextSegment(String text, String hover, String cmd, String url) {
            this.text = text;
            this.hover = hover;
            this.cmd = cmd;
            this.url = url;
        }
    }

    private static List<TextSegment> parseSegments(String input) {
        List<TextSegment> segments = new ArrayList<>();
        parseInto(input, null, null, null, segments);
        return segments;
    }

    private static void parseInto(String text, String hover, String cmd, String url, List<TextSegment> out) {
        int pos = 0;
        while (pos < text.length()) {
            int nextHover = text.indexOf("[hover=\"", pos);
            int nextCmd = text.indexOf("[cmd=\"", pos);
            int nextUrl = text.indexOf("[url=\"", pos);

            int earliest = minPositive(nextHover, nextCmd, nextUrl);
            if (earliest == -1) {
                if (pos < text.length()) {
                    out.add(new TextSegment(text.substring(pos), hover, cmd, url));
                }
                return;
            }

            if (earliest > pos) {
                out.add(new TextSegment(text.substring(pos, earliest), hover, cmd, url));
            }

            String tagName;
            int prefixLen;
            if (earliest == nextHover) {
                tagName = "hover";
                prefixLen = 8;
            } else if (earliest == nextCmd) {
                tagName = "cmd";
                prefixLen = 6;
            } else {
                tagName = "url";
                prefixLen = 6;
            }

            int attrEnd = text.indexOf("\"]", earliest + prefixLen);
            if (attrEnd == -1) {
                out.add(new TextSegment(text.substring(earliest), hover, cmd, url));
                return;
            }
            String closeTag = "[/" + tagName + "]";
            int tagClose = text.indexOf(closeTag, attrEnd + 2);
            if (tagClose == -1) {
                out.add(new TextSegment(text.substring(earliest), hover, cmd, url));
                return;
            }

            String attrVal = text.substring(earliest + prefixLen, attrEnd);
            String inner = text.substring(attrEnd + 2, tagClose);

            String childHover = "hover".equals(tagName) ? attrVal : hover;
            String childCmd = "cmd".equals(tagName) ? attrVal : cmd;
            String childUrl = "url".equals(tagName) ? attrVal : url;
            parseInto(inner, childHover, childCmd, childUrl, out);

            pos = tagClose + closeTag.length();
        }
    }

    private static int minPositive(int a, int b, int c) {
        int min = -1;
        if (a >= 0) min = a;
        if (b >= 0 && (min == -1 || b < min)) min = b;
        if (c >= 0 && (min == -1 || c < min)) min = c;
        return min;
    }

    private static boolean isBungeeChatAvailable() {
        try {
            Class.forName("org.bukkit.entity.Player$Spigot");
            Class.forName("net.md_5.bungee.api.chat.TextComponent");
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private static void sendBungeeLink(Player player, String legacyMsg, String link, String legacyHover) {
        net.md_5.bungee.api.chat.TextComponent component = new net.md_5.bungee.api.chat.TextComponent(
                net.md_5.bungee.api.chat.TextComponent.fromLegacyText(legacyMsg));
        component.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(
                net.md_5.bungee.api.chat.ClickEvent.Action.OPEN_URL, link));
        applyBungeeHover(component, legacyHover);
        player.spigot().sendMessage(component);
    }

    @SuppressWarnings("deprecation")
    private static void sendBungeeTaggedMessage(Player player, String rawMsg) {
        boolean center = rawMsg.contains("<center>") || rawMsg.contains("</center>");
        String clean = rawMsg.replace("<center>", "").replace("</center>", "");
        net.md_5.bungee.api.chat.TextComponent finalComponent = new net.md_5.bungee.api.chat.TextComponent("");

        if (center) {
            String strippedForWidth = TextUtil.translateColors(stripInteractiveTags(clean));
            String pad = computeCenterPadding(strippedForWidth);
            if (!pad.isEmpty()) {
                finalComponent.addExtra(pad);
            }
        }

        for (TextSegment seg : parseSegments(clean)) {
            if (seg.text.isEmpty()) continue;
            net.md_5.bungee.api.chat.TextComponent part = new net.md_5.bungee.api.chat.TextComponent(
                    net.md_5.bungee.api.chat.TextComponent.fromLegacyText(TextUtil.translateColors(seg.text)));
            if (seg.hover != null && !seg.hover.isEmpty()) {
                applyBungeeHover(part, TextUtil.translateColors(seg.hover));
            }
            if (seg.cmd != null && !seg.cmd.isEmpty()) {
                part.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(
                        net.md_5.bungee.api.chat.ClickEvent.Action.RUN_COMMAND, seg.cmd));
            } else if (seg.url != null && !seg.url.isEmpty()) {
                part.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(
                        net.md_5.bungee.api.chat.ClickEvent.Action.OPEN_URL, seg.url));
            }
            finalComponent.addExtra(part);
        }

        player.spigot().sendMessage(finalComponent);
    }

    @SuppressWarnings("deprecation")
    private static void applyBungeeHover(net.md_5.bungee.api.chat.TextComponent component, String text) {
        try {
            Class<?> textClass = Class.forName("net.md_5.bungee.api.chat.hover.content.Text");
            Object textContent = textClass.getConstructor(String.class).newInstance(text);
            Object hoverEvent = net.md_5.bungee.api.chat.HoverEvent.class.getConstructor(
                    net.md_5.bungee.api.chat.HoverEvent.Action.class,
                    java.util.List.class
            ).newInstance(
                    net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT,
                    java.util.Collections.singletonList(textContent)
            );
            component.setHoverEvent((net.md_5.bungee.api.chat.HoverEvent) hoverEvent);
        } catch (Exception e) {
            component.setHoverEvent(new net.md_5.bungee.api.chat.HoverEvent(
                    net.md_5.bungee.api.chat.HoverEvent.Action.SHOW_TEXT,
                    net.md_5.bungee.api.chat.TextComponent.fromLegacyText(text)
            ));
        }
    }

    private static final class AdventureLinkBridge {
        private static void sendLink(Player player, String prefixSpaces, String cleanRaw, String link, String hoverRaw) {
            Component msgComp = TextUtil.component(cleanRaw);
            if (prefixSpaces != null && !prefixSpaces.isEmpty()) {
                msgComp = Component.text(prefixSpaces).append(msgComp);
            }
            Component hoverComp = TextUtil.component(hoverRaw);
            Component interactive = msgComp
                    .clickEvent(ClickEvent.openUrl(link))
                    .hoverEvent(HoverEvent.showText(hoverComp));
            TextUtil.sendComponent(player, interactive);
        }

        private static void sendTaggedMessage(Player player, String rawMsg) {
            boolean center = rawMsg.contains("<center>") || rawMsg.contains("</center>");
            String clean = rawMsg.replace("<center>", "").replace("</center>", "");

            Component root = Component.empty();
            if (center) {
                String strippedForWidth = TextUtil.translateColors(stripInteractiveTags(clean));
                String pad = computeCenterPadding(strippedForWidth);
                if (!pad.isEmpty()) {
                    root = root.append(Component.text(pad));
                }
            }

            for (TextSegment seg : parseSegments(clean)) {
                if (seg.text.isEmpty()) continue;
                Component part = TextUtil.component(seg.text);
                if (seg.hover != null && !seg.hover.isEmpty()) {
                    part = part.hoverEvent(HoverEvent.showText(TextUtil.component(seg.hover)));
                }
                if (seg.cmd != null && !seg.cmd.isEmpty()) {
                    part = part.clickEvent(ClickEvent.runCommand(seg.cmd));
                } else if (seg.url != null && !seg.url.isEmpty()) {
                    part = part.clickEvent(ClickEvent.openUrl(seg.url));
                }
                root = root.append(part);
            }

            TextUtil.sendComponent(player, root);
        }
    }
}

package com.fabian.xsocials.utils;

import com.fabian.xapi.utils.DebugLogger;
import com.fabian.xsocials.XSocials;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class ConfigUtils {

    private static DebugLogger.Context debug() {
        return DebugLogger.forPlugin(XSocials.getInstance(), "X-Socials");
    }

    /**
     * Updates a specific key in a YAML file while preserving comments.
     * Supports flat keys (e.g. {@code "command"}) and 2-level nested keys (e.g. {@code "sound.name"}).
     */
    public static void updateKey(File file, String key, String newValue) {
        updateKeyRaw(file, key, formatYamlScalar(newValue));
    }

    public static void updateBoolean(File file, String key, boolean value) {
        updateKeyRaw(file, key, String.valueOf(value));
    }

    public static void updateNumber(File file, String key, Number value) {
        updateKeyRaw(file, key, value != null ? String.valueOf(value) : "0");
    }

    private static void updateKeyRaw(File file, String key, String formattedValue) {
        if (file == null || !file.exists() || key == null || key.isEmpty()) return;

        if (key.contains(".")) {
            int dot = key.indexOf('.');
            String parentSection = key.substring(0, dot);
            String childKey = key.substring(dot + 1);
            updateNestedKeyRaw(file, parentSection, childKey, formattedValue);
            return;
        }

        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            List<String> newLines = new ArrayList<>();
            boolean updated = false;

            String searchKey = key + ":";
            int baseIndent = -1;

            for (String line : lines) {
                String trimmed = line.trim();

                if (!trimmed.startsWith("#") && baseIndent == -1 && trimmed.startsWith(searchKey)) {
                    baseIndent = countLeadingSpaces(line);
                }

                if (baseIndent != -1 && !trimmed.startsWith("#") && trimmed.startsWith(searchKey)) {
                    int indent = countLeadingSpaces(line);
                    if (indent == baseIndent) {
                        newLines.add(line.substring(0, indent) + key + ": " + formattedValue);
                        updated = true;
                        continue;
                    }
                }

                if (trimmed.startsWith("#")) {
                    newLines.add(line);
                    continue;
                }

                if (baseIndent != -1 && !trimmed.isEmpty()) {
                    int currentIndent = countLeadingSpaces(line);
                    if (currentIndent < baseIndent) {
                        baseIndent = -1;
                    }
                }

                newLines.add(line);
            }

            if (!updated) {
                // Insert under root section (2-space indent) if missing
                newLines.add("  " + key + ": " + formattedValue);
                updated = true;
            }

            if (updated) {
                Files.write(file.toPath(), newLines, StandardCharsets.UTF_8);
                debug().debug("ConfigUtils", "updateKey: '" + key + "' in " + file.getName());
            }

        } catch (IOException e) {
            debug().debug("ConfigUtils", "updateKey failed for '" + key + "'", e);
        }
    }

    private static void updateNestedKeyRaw(File file, String parentSection, String childKey, String formattedValue) {
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            List<String> newLines = new ArrayList<>();

            String parentToken = parentSection + ":";
            String childToken = childKey + ":";
            int parentIndent = -1;
            int parentLineIndex = -1;
            int childIndent = -1;
            boolean updated = false;

            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                String trimmed = line.trim();

                if (trimmed.startsWith("#") || trimmed.isEmpty()) {
                    newLines.add(line);
                    continue;
                }

                int currentIndent = countLeadingSpaces(line);

                if (parentIndent == -1) {
                    if (trimmed.equals(parentToken) || trimmed.startsWith(parentToken + " ")) {
                        parentIndent = currentIndent;
                        parentLineIndex = newLines.size();
                        childIndent = parentIndent + 2;
                    }
                    newLines.add(line);
                    continue;
                }

                if (currentIndent <= parentIndent) {
                    // Left the parent section without finding childKey -> insert before leaving
                    if (!updated) {
                        newLines.add(spaces(childIndent) + childKey + ": " + formattedValue);
                        updated = true;
                    }
                    parentIndent = -1;
                    newLines.add(line);
                    continue;
                }

                if (!updated && trimmed.startsWith(childToken)) {
                    newLines.add(spaces(currentIndent) + childKey + ": " + formattedValue);
                    updated = true;
                } else {
                    newLines.add(line);
                }
            }

            if (!updated) {
                if (parentLineIndex != -1) {
                    newLines.add(spaces(childIndent > 0 ? childIndent : 4) + childKey + ": " + formattedValue);
                } else {
                    newLines.add("");
                    newLines.add("  " + parentSection + ":");
                    newLines.add("    " + childKey + ": " + formattedValue);
                }
            }

            Files.write(file.toPath(), newLines, StandardCharsets.UTF_8);
            debug().debug("ConfigUtils", "updateNestedKey: '" + parentSection + "." + childKey + "' in " + file.getName());
        } catch (IOException e) {
            debug().debug("ConfigUtils", "updateNestedKey failed for '" + parentSection + "." + childKey + "'", e);
        }
    }

    /**
     * Updates a list in a YAML file while preserving comments.
     */
    public static void updateList(File file, String key, List<String> newList) {
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            List<String> newLines = new ArrayList<>();
            boolean inList = false;
            boolean updated = false;

            String leafKey = key.contains(".") ? key.substring(key.lastIndexOf('.') + 1) : key;
            String searchKey = leafKey + ":";
            String indentStr = "";

            for (String line : lines) {
                String trimmed = line.trim();

                if (inList) {
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        if (trimmed.startsWith("#")) {
                            newLines.add(line);
                        }
                        continue;
                    }

                    if (line.length() <= indentStr.length() || !line.startsWith(indentStr + " ")) {
                        inList = false;
                        newLines.add(line);
                    }
                } else {
                    if (trimmed.startsWith(searchKey) && !trimmed.startsWith("#")) {
                        int indentation = line.indexOf(searchKey);
                        indentStr = line.substring(0, indentation);

                        if (newList == null || newList.isEmpty()) {
                            newLines.add(indentStr + leafKey + ": []");
                        } else {
                            newLines.add(indentStr + leafKey + ":");
                            for (String item : newList) {
                                String val = item != null ? item : "";
                                if (val.isEmpty() || val.contains("&") || val.contains(":") || val.contains("#")
                                        || val.startsWith("-") || val.startsWith("[") || val.startsWith("{")) {
                                    val = "\"" + val.replace("\"", "\\\"") + "\"";
                                }
                                newLines.add(indentStr + "  - " + val);
                            }
                        }

                        updated = true;
                        inList = true;
                    } else {
                        newLines.add(line);
                    }
                }
            }

            if (updated) {
                Files.write(file.toPath(), newLines, StandardCharsets.UTF_8);
                debug().debug("ConfigUtils", "updateList: '" + key + "' in " + file.getName());
            }

        } catch (IOException e) {
            debug().debug("ConfigUtils", "updateList failed for '" + key + "'", e);
        }
    }

    public static void renameRootKey(File file, String oldName, String newName) {
        if (oldName == null || newName == null || oldName.equals(newName)) return;
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            List<String> newLines = new ArrayList<>();
            boolean renamed = false;

            for (String line : lines) {
                String trimmed = line.trim();
                if (!renamed && trimmed.equals(oldName + ":")) {
                    int indent = countLeadingSpaces(line);
                    newLines.add(line.substring(0, indent) + newName + ":");
                    renamed = true;
                } else if (!renamed && trimmed.startsWith(oldName + ".")) {
                    newLines.add(line.replace(oldName + ".", newName + "."));
                    renamed = true;
                } else {
                    newLines.add(line);
                }
            }

            if (renamed) {
                Files.write(file.toPath(), newLines, StandardCharsets.UTF_8);
                debug().debug("ConfigUtils", "renameRootKey: '" + oldName + "' -> '" + newName + "' in " + file.getName());
            }
        } catch (IOException e) {
            debug().debug("ConfigUtils", "renameRootKey failed", e);
        }
    }

    private static String formatYamlScalar(String newValue) {
        String valueToSave = newValue != null ? newValue : "";
        if (valueToSave.isEmpty()) {
            return "\"\"";
        }
        if (!(valueToSave.startsWith("\"") && valueToSave.endsWith("\""))
                && (valueToSave.contains("&") || valueToSave.contains(" ") || valueToSave.contains(":") || valueToSave.contains("#"))) {
            return "\"" + valueToSave.replace("\"", "\\\"") + "\"";
        }
        return valueToSave;
    }

    private static int countLeadingSpaces(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static String spaces(int count) {
        StringBuilder sb = new StringBuilder(Math.max(0, count));
        for (int i = 0; i < count; i++) {
            sb.append(' ');
        }
        return sb.toString();
    }
}

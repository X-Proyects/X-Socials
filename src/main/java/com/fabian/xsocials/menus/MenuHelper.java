package com.fabian.xsocials.menus;

import com.fabian.xapi.menu.Menu;
import com.fabian.xapi.utils.InventoryUtil;
import com.fabian.xapi.utils.ItemBuilder;
import com.fabian.xapi.utils.SoundUtil;
import com.fabian.xsocials.models.SocialNetwork;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Shared cross-version UI helpers for X-Socials menus.
 */
public final class MenuHelper {

    private MenuHelper() {
    }

    public static void fillAlternatingBorders(Menu menu, int size) {
        ItemStack cyan = ItemBuilder.of("CYAN_STAINED_GLASS_PANE").name(" ").build();
        ItemStack gray = ItemBuilder.of("GRAY_STAINED_GLASS_PANE").name(" ").build();
        int rows = size / 9;
        for (int slot = 0; slot < size; slot++) {
            int row = slot / 9;
            int col = slot % 9;
            if (row == 0 || row == rows - 1 || col == 0 || col == 8) {
                menu.getInventory().setItem(slot, (slot % 2 == 0) ? cyan.clone() : gray.clone());
            }
        }
    }

    public static ItemStack resolveSocialItem(SocialNetwork social) {
        return resolveSocialItem(social.getItemType(), social.getItemValue());
    }

    public static ItemStack resolveSocialItem(String itemType, String itemValue) {
        if ("HEAD".equalsIgnoreCase(itemType)) {
            if (itemValue == null || itemValue.isEmpty()) {
                return ItemBuilder.skull().build();
            }
            if (itemValue.length() > 30) {
                return ItemBuilder.skull(itemValue).build();
            }
            return ItemBuilder.playerSkull(itemValue).build();
        }
        Material mat = InventoryUtil.matchMaterial(itemValue);
        if (mat == null) {
            return new ItemStack(Material.PAPER);
        }
        return new ItemStack(mat);
    }

    public static Material mat(String... candidates) {
        if (candidates != null) {
            for (String candidate : candidates) {
                if (candidate == null || candidate.isEmpty()) continue;
                Material resolved = InventoryUtil.matchMaterial(candidate);
                if (resolved != null) {
                    return resolved;
                }
            }
        }
        return Material.PAPER;
    }

    public static void playClick(Player player) {
        if (player != null) {
            SoundUtil.play(player, "UI_BUTTON_CLICK", 0.6f, 1.2f);
        }
    }

    public static void playSuccess(Player player) {
        if (player != null) {
            SoundUtil.play(player, "ENTITY_EXPERIENCE_ORB_PICKUP", 0.7f, 1.2f);
        }
    }

    public static String capitalize(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }
}

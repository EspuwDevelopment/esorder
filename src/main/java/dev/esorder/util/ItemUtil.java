package dev.esorder.util;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class ItemUtil {

    private ItemUtil() {}

    public static String getDisplayName(ItemStack item) {
        if (item == null) return "null";
        if (item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.hasDisplayName()) {
                return meta.getDisplayName();
            }
        }
        String raw = item.getType().name().replace('_', ' ');
        StringBuilder sb = new StringBuilder(raw.length());
        boolean nextUpper = true;
        for (char c : raw.toCharArray()) {
            if (c == ' ') {
                sb.append(' ');
                nextUpper = true;
            } else if (nextUpper) {
                sb.append(Character.toUpperCase(c));
                nextUpper = false;
            } else {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    public static void setDisplayName(ItemStack item, String name) {
        if (item == null) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        meta.setDisplayName(ColorUtil.colorize(name));
        item.setItemMeta(meta);
    }

    public static void addLoreLine(ItemStack item, String line) {
        if (item == null) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        List<String> lore = meta.getLore();
        if (lore == null) lore = new ArrayList<>();
        lore.add(ColorUtil.colorize(line));
        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    public static void setLore(ItemStack item, List<String> lines) {
        if (item == null || lines == null) return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        List<String> colorized = new ArrayList<>(lines.size());
        for (String line : lines) {
            colorized.add(ColorUtil.colorize(line));
        }
        meta.setLore(colorized);
        item.setItemMeta(meta);
    }

    public static ItemStack hideAttributes(ItemStack item) {
        if (item == null) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.addItemFlags(
                ItemFlag.HIDE_ATTRIBUTES,
                ItemFlag.HIDE_ENCHANTS,
                ItemFlag.HIDE_UNBREAKABLE,
                ItemFlag.HIDE_ADDITIONAL_TOOLTIP,
                ItemFlag.HIDE_DESTROYS,
                ItemFlag.HIDE_PLACED_ON,
                ItemFlag.HIDE_DYE
        );
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createFillerGlass() {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        setDisplayName(pane, " ");
        hideAttributes(pane);
        return pane;
    }

    public static boolean isSimilarIgnoreAmount(ItemStack a, ItemStack b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.isSimilar(b);
    }

    public static int countInInventory(Inventory inv, ItemStack type) {
        if (inv == null || type == null) return 0;
        int count = 0;
        for (ItemStack stack : inv.getContents()) {
            if (stack != null && isSimilarIgnoreAmount(stack, type)) {
                count += stack.getAmount();
            }
        }
        return count;
    }

    public static void removeFromInventory(Inventory inv, ItemStack type, int amount) {
        if (inv == null || type == null || amount <= 0) return;
        int remaining = amount;
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack stack = contents[i];
            if (stack != null && isSimilarIgnoreAmount(stack, type)) {
                int stackSize = stack.getAmount();
                if (stackSize <= remaining) {
                    remaining -= stackSize;
                    inv.setItem(i, null);
                } else {
                    stack.setAmount(stackSize - remaining);
                    remaining = 0;
                }
            }
        }
    }

    public static String serialize(ItemStack item) {
        if (item == null) return null;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (BukkitObjectOutputStream boos = new BukkitObjectOutputStream(baos)) {
                boos.writeObject(item);
            }
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            return null;
        }
    }

    public static String serialize(ItemStack[] items) {
        if (items == null) return null;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (BukkitObjectOutputStream boos = new BukkitObjectOutputStream(baos)) {
                boos.writeInt(items.length);
                for (ItemStack item : items) {
                    boos.writeObject(item);
                }
            }
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            return null;
        }
    }

    public static ItemStack deserialize(String data) {
        if (data == null || data.isBlank()) return null;
        try {
            byte[] bytes = Base64.getDecoder().decode(data);
            ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
            try (BukkitObjectInputStream bois = new BukkitObjectInputStream(bais)) {
                return (ItemStack) bois.readObject();
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static ItemStack[] deserializeArray(String data) {
        if (data == null || data.isBlank()) return new ItemStack[0];
        try {
            byte[] bytes = Base64.getDecoder().decode(data);
            ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
            try (BukkitObjectInputStream bois = new BukkitObjectInputStream(bais)) {
                int length = bois.readInt();
                ItemStack[] items = new ItemStack[length];
                for (int i = 0; i < length; i++) {
                    items[i] = (ItemStack) bois.readObject();
                }
                return items;
            }
        } catch (Exception e) {
            return new ItemStack[0];
        }
    }
}

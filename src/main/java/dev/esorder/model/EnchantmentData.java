package dev.esorder.model;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class EnchantmentData {

    private String enchantmentKey;
    private int level;

    public EnchantmentData() {}

    public EnchantmentData(String enchantmentKey, int level) {
        this.enchantmentKey = enchantmentKey;
        this.level = level;
    }

    public String getEnchantmentKey() { return enchantmentKey; }
    public void setEnchantmentKey(String enchantmentKey) { this.enchantmentKey = enchantmentKey; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }

    public boolean matches(ItemStack item) {
        if (item == null || enchantmentKey == null) return false;
        Map<Enchantment, Integer> enchantments = item.getEnchantments();
        for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
            if (entry.getKey().getKey().toString().equalsIgnoreCase(enchantmentKey)) {
                return entry.getValue() >= level;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "EnchantmentData{key='" + enchantmentKey + "', level=" + level + "}";
    }
}

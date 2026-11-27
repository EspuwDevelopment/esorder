package dev.esorder.gui;

import dev.esorder.ESOrderPlugin;
import dev.esorder.config.ConfigManager;
import dev.esorder.config.MessageManager;
import dev.esorder.economy.EconomyManager;
import dev.esorder.storage.StorageProvider;
import dev.esorder.util.ItemUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;

public abstract class BaseGui implements InventoryHolder {

    protected Inventory inventory;

    public abstract void open(Player player);
    public abstract void handleClick(InventoryClickEvent event);

    public void handleClose(InventoryCloseEvent event) {}

    @Override
    public Inventory getInventory() { return inventory; }

    protected ItemStack makeButton(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemUtil.setDisplayName(item, name);
        if (loreLines.length > 0) ItemUtil.setLore(item, Arrays.asList(loreLines));
        return ItemUtil.hideAttributes(item);
    }

    protected ItemStack makeButton(Material material, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(material);
        ItemUtil.setDisplayName(item, name);
        if (loreLines != null && !loreLines.isEmpty()) ItemUtil.setLore(item, loreLines);
        return ItemUtil.hideAttributes(item);
    }

    protected void fillWith(Material material) {
        ItemStack filler = ItemUtil.createFillerGlass();
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) inventory.setItem(i, filler);
        }
    }

    protected ESOrderPlugin plugin() { return ESOrderPlugin.getInstance(); }
    protected ConfigManager cfg() { return plugin().getConfigManager(); }
    protected MessageManager msg() { return plugin().getMessageManager(); }
    protected StorageProvider storage() { return plugin().getStorageProvider(); }
    protected EconomyManager economy() { return plugin().getEconomyManager(); }
}

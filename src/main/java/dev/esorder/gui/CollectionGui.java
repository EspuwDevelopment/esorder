package dev.esorder.gui;

import dev.esorder.model.Order;
import dev.esorder.util.ColorUtil;
import dev.esorder.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class CollectionGui extends BaseGui {

    private final Order order;
    private final Player viewer;

    public CollectionGui(Player viewer, Order order) {
        this.viewer = viewer;
        this.order = order;
    }

    @Override
    public void open(Player player) {
        inventory = Bukkit.createInventory(this, 54, ColorUtil.colorize(cfg().getGuiTitle("collection")));
        ItemStack[] stash = order.getCollectionStash();
        if (stash != null) {
            for (int i = 0; i < Math.min(stash.length, 45); i++) {
                inventory.setItem(i, stash[i]);
            }
        }
        ItemStack glass = ItemUtil.createFillerGlass();
        inventory.setItem(45, makeButton(Material.ARROW, msg().get("gui.buttons.collection-back")));
        inventory.setItem(46, glass);
        inventory.setItem(47, makeButton(Material.HOPPER, msg().get("gui.buttons.drop-all")));
        for (int i = 48; i <= 53; i++) inventory.setItem(i, glass);
        plugin().getGuiManager().setOpenGui(player.getUniqueId(), this);
        player.openInventory(inventory);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        int slot = event.getRawSlot();
        if (slot >= 0 && slot <= 44) { event.setCancelled(false); return; }
        if (slot >= 54) { event.setCancelled(false); return; }
        event.setCancelled(true);
        if (slot == 45) {
            syncStashAndSave();
            new EditOrderGui(order).open(player);
        } else if (slot == 47) {
            dropAllItems(player);
        }
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        syncStashAndSave();
    }

    private void syncStashAndSave() {
        ItemStack[] stash = new ItemStack[45];
        for (int i = 0; i < 45; i++) stash[i] = inventory.getItem(i);
        order.setCollectionStash(stash);
        storage().saveOrder(order);
    }

    private void dropAllItems(Player player) {
        ItemStack[] stash = new ItemStack[45];
        for (int i = 0; i < 45; i++) {
            ItemStack is = inventory.getItem(i);
            if (is != null && !is.getType().isAir()) {
                player.getWorld().dropItemNaturally(player.getLocation(), is);
            }
            inventory.setItem(i, null);
            stash[i] = null;
        }
        order.setCollectionStash(stash);
        storage().saveOrder(order);
        msg().sendMessage(player, "success.items-dropped");
        player.closeInventory();
    }

    @Override
    public Inventory getInventory() { return inventory; }
}

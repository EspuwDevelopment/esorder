package dev.esorder.listener;

import dev.esorder.ESOrderPlugin;
import dev.esorder.gui.BaseGui;
import dev.esorder.gui.CollectionGui;
import dev.esorder.gui.DeliverItemsGui;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class InventoryListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!(event.getInventory().getHolder() instanceof BaseGui gui)) return;
        event.setCancelled(true);
        gui.handleClick(event);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof BaseGui gui)) return;
        gui.handleClose(event);
        ESOrderPlugin.getInstance().getGuiManager().removeOpenGui(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!(event.getInventory().getHolder() instanceof BaseGui gui)) return;
        if (gui instanceof CollectionGui || gui instanceof DeliverItemsGui) return;
        event.setCancelled(true);
    }
}

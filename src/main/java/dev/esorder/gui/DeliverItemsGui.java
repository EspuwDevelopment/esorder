package dev.esorder.gui;

import dev.esorder.model.EnchantmentData;
import dev.esorder.model.Order;
import dev.esorder.util.ItemUtil;
import dev.esorder.util.SchedulerUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class DeliverItemsGui extends BaseGui {

    private final Order order;

    public DeliverItemsGui(Order order) {
        this.order = order;
    }

    @Override
    public void open(Player player) {
        Order fresh = storage().getOrder(order.getId());
        if (fresh == null || fresh.isExpired() || fresh.isComplete()) {
            new MainMenuGui(player, 0, null, null).open(player);
            return;
        }
        inventory = Bukkit.createInventory(this, 36, cfg().getGuiTitle("deliver-items"));
        plugin().getGuiManager().setOpenGui(player.getUniqueId(), this);
        player.openInventory(inventory);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(false);
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        Order fresh = storage().getOrder(order.getId());
        if (fresh == null) {
            returnAllItems(player, inventory.getContents());
            return;
        }

        ItemStack[] contents = inventory.getContents();
        List<ItemStack> matching = new ArrayList<>();
        List<ItemStack> nonMatching = new ArrayList<>();

        for (ItemStack item : contents) {
            if (item == null || item.getType() == Material.AIR) continue;
            if (itemMatchesOrder(item, fresh)) {
                matching.add(item.clone());
            } else {
                nonMatching.add(item.clone());
            }
        }

        returnAllItems(player, nonMatching.toArray(new ItemStack[0]));

        if (matching.isEmpty()) {
            msg().sendMessage(player, "errors.no-matching-items");
            return;
        }

        int totalMatching = matching.stream().mapToInt(ItemStack::getAmount).sum();
        int canDeliver = Math.min(totalMatching, fresh.getRemainingAmount());

        if (canDeliver <= 0) {
            returnAllItems(player, matching.toArray(new ItemStack[0]));
            return;
        }

        ItemStack[] itemsToDeliver = trimItems(matching, canDeliver);

        int totalCount = matching.stream().mapToInt(ItemStack::getAmount).sum();
        if (totalCount > canDeliver) {
            returnAllItems(player, trimItems(matching, totalCount - canDeliver));
        }

        final Order snap = fresh;
        final int count = canDeliver;
        final List<ItemStack> deliverList = new ArrayList<>(Arrays.asList(itemsToDeliver));
        SchedulerUtil.runSyncDelayed(() ->
            new ConfirmDeliveryGui(player, snap, deliverList, count).open(player), 1L);
    }

    private boolean itemMatchesOrder(ItemStack item, Order o) {
        if (item.getType() != o.getRequestedItem().getType()) return false;
        List<EnchantmentData> required = o.getRequiredEnchantments();
        if (required != null && !required.isEmpty()) {
            for (EnchantmentData ed : required) {
                if (!ed.matches(item)) return false;
            }
        }
        return true;
    }

    private void returnAllItems(Player player, ItemStack[] items) {
        if (items == null) return;
        for (ItemStack item : items) {
            if (item == null || item.getType() == Material.AIR) continue;
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
            for (ItemStack drop : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }
    }

    private ItemStack[] trimItems(List<ItemStack> items, int amount) {
        List<ItemStack> result = new ArrayList<>();
        int remaining = amount;
        for (ItemStack item : items) {
            if (remaining <= 0) break;
            int take = Math.min(item.getAmount(), remaining);
            ItemStack copy = item.clone();
            copy.setAmount(take);
            result.add(copy);
            remaining -= take;
        }
        return result.toArray(new ItemStack[0]);
    }
}

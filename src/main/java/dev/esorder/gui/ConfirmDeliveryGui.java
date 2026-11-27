package dev.esorder.gui;

import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;
import dev.esorder.util.ColorUtil;
import dev.esorder.util.ItemUtil;
import dev.esorder.util.NumberFormatter;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ConfirmDeliveryGui extends BaseGui {

    private final Order order;
    private final Player deliverer;
    private final List<ItemStack> itemsToDeliver;
    private final int deliveryCount;

    public ConfirmDeliveryGui(Player deliverer, Order order, List<ItemStack> itemsToDeliver, int deliveryCount) {
        this.deliverer = deliverer;
        this.order = order;
        this.itemsToDeliver = new ArrayList<>(itemsToDeliver);
        this.deliveryCount = deliveryCount;
    }

    @Override
    public void open(Player player) {
        inventory = Bukkit.createInventory(this, 27, ColorUtil.colorize(cfg().getGuiTitle("confirm-delivery")));
        ItemStack glass = ItemUtil.createFillerGlass();
        for (int i = 0; i < 9; i++) inventory.setItem(i, glass);
        for (int i = 18; i < 27; i++) inventory.setItem(i, glass);
        inventory.setItem(9, glass); inventory.setItem(17, glass);
        inventory.setItem(10, glass); inventory.setItem(12, glass);
        inventory.setItem(14, glass); inventory.setItem(16, glass);
        inventory.setItem(11, makeButton(Material.RED_STAINED_GLASS_PANE,
                msg().get("gui.buttons.cancel"), msg().get("gui.lore.cancel-return-items")));
        ItemStack displayItem = order.getRequestedItem().clone();
        ItemUtil.setDisplayName(displayItem, " ");
        String itemName = ItemUtil.getDisplayName(order.getRequestedItem());
        double payout = deliveryCount * order.getPricePerItem();
        List<String> lore = new ArrayList<>();
        lore.add(msg().get("gui.lore.youre-delivering",
                Map.of("%amount%", NumberFormatter.format(deliveryCount), "%item%", itemName)));
        lore.add(ColorUtil.colorize("&7---"));
        lore.add(ColorUtil.colorize("&fPayout: &a" + economy().format(payout)));
        lore.add(msg().get("gui.lore.click-to-deliver-items"));
        ItemUtil.setLore(displayItem, lore);
        ItemUtil.hideAttributes(displayItem);
        inventory.setItem(13, displayItem);
        inventory.setItem(15, makeButton(Material.GREEN_STAINED_GLASS_PANE,
                msg().get("gui.buttons.confirm"), msg().get("gui.lore.click-to-deliver-items")));
        plugin().getGuiManager().setOpenGui(player.getUniqueId(), this);
        player.openInventory(inventory);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        int slot = event.getRawSlot();
        if (slot == 11) {
            returnItemsToPlayer(player, itemsToDeliver);
            msg().sendMessage(player, "success.delivery-cancelled");
            player.closeInventory();
        } else if (slot == 15) {
            processDelivery(player);
        }
    }

    private void processDelivery(Player player) {
        Order freshOrder = storage().getOrder(order.getId());
        if (freshOrder == null || freshOrder.getStatus() != OrderStatus.ACTIVE) {
            msg().sendMessage(player, "errors.order-not-found");
            returnItemsToPlayer(player, itemsToDeliver);
            player.closeInventory();
            return;
        }
        int actualDelivery = Math.min(deliveryCount, freshOrder.getRemainingAmount());
        if (actualDelivery <= 0) {
            returnItemsToPlayer(player, itemsToDeliver);
            player.closeInventory();
            return;
        }
        double payout = actualDelivery * freshOrder.getPricePerItem();
        economy().deposit(player, payout);
        ItemStack[] stash = freshOrder.getCollectionStash();
        if (stash == null) stash = new ItemStack[45];
        int overflow = 0;
        List<ItemStack> toAdd = new ArrayList<>();
        int remaining = actualDelivery;
        for (ItemStack is : itemsToDeliver) {
            if (remaining <= 0) break;
            if (is == null) continue;
            int take = Math.min(is.getAmount(), remaining);
            ItemStack copy = is.clone();
            copy.setAmount(take);
            toAdd.add(copy);
            remaining -= take;
        }
        for (ItemStack is : toAdd) {
            int leftover = is.getAmount();
            for (int i = 0; i < stash.length && leftover > 0; i++) {
                if (stash[i] == null) {
                    ItemStack place = is.clone();
                    place.setAmount(Math.min(leftover, is.getMaxStackSize()));
                    stash[i] = place;
                    leftover -= place.getAmount();
                } else if (ItemUtil.isSimilarIgnoreAmount(stash[i], is)
                        && stash[i].getAmount() < stash[i].getMaxStackSize()) {
                    int space = stash[i].getMaxStackSize() - stash[i].getAmount();
                    int add = Math.min(space, leftover);
                    stash[i].setAmount(stash[i].getAmount() + add);
                    leftover -= add;
                }
            }
            overflow += leftover;
        }
        freshOrder.setCollectionStash(stash);
        freshOrder.setFilledAmount(freshOrder.getFilledAmount() + actualDelivery);
        if (overflow > 0) {
            ItemStack overflowItem = order.getRequestedItem().clone();
            overflowItem.setAmount(overflow);
            returnItemsToPlayer(player, List.of(overflowItem));
            msg().sendMessage(player, "delivery.items-returned", Map.of("%amount%", String.valueOf(overflow)));
        }
        if (freshOrder.isComplete()) freshOrder.setStatus(OrderStatus.COMPLETE);
        storage().saveOrder(freshOrder);
        String itemName = ItemUtil.getDisplayName(order.getRequestedItem());
        msg().sendMessage(player, "success.order-fulfilled", Map.of(
                "%amount%", NumberFormatter.format(actualDelivery),
                "%item%", itemName,
                "%price%", economy().format(payout)));
        Player owner = Bukkit.getPlayer(freshOrder.getOwnerUUID());
        if (owner != null && owner.isOnline()) {
            msg().sendMessage(owner, "success.order-received", Map.of(
                    "%seller%", player.getName(),
                    "%amount%", NumberFormatter.format(actualDelivery),
                    "%item%", itemName));
            if (freshOrder.isComplete()) {
                msg().sendMessage(owner, "success.order-complete", Map.of("%item%", itemName));
            }
        }
        player.closeInventory();
    }

    private void returnItemsToPlayer(Player player, List<ItemStack> items) {
        for (ItemStack is : items) {
            if (is == null || is.getType().isAir()) continue;
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(is);
            for (ItemStack drop : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }
    }

    @Override
    public Inventory getInventory() { return inventory; }
}

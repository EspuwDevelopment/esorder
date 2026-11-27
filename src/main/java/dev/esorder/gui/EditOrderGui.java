package dev.esorder.gui;

import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;
import dev.esorder.util.ColorUtil;
import dev.esorder.util.ItemUtil;
import dev.esorder.util.NumberFormatter;
import dev.esorder.util.TurkishItemNames;
import dev.esorder.font.FontConverter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EditOrderGui extends BaseGui {

    private final Order order;

    public EditOrderGui(Order order) {
        this.order = order;
    }

    @Override
    public void open(Player player) {
        Order fresh = storage().getOrder(order.getId());
        if (fresh == null) {
            msg().sendMessage(player, "errors.order-not-found");
            new YourOrdersGui(0).open(player);
            return;
        }

        inventory = Bukkit.createInventory(this, 27, cfg().getGuiTitle("edit-order"));

        inventory.setItem(13, buildOrderInfoItem(fresh));

        if (fresh.getStatus() == OrderStatus.ACTIVE && !fresh.isComplete()) {
            inventory.setItem(10, buildCancelButton(fresh));
        }

        if (fresh.hasItemsInStash()) {
            inventory.setItem(16, buildCollectButton(fresh));
        }

        inventory.setItem(22, makeButton(Material.ARROW,
                ColorUtil.colorize("&a← " + font("Geri"))));

        plugin().getGuiManager().setOpenGui(player.getUniqueId(), this);
        player.openInventory(inventory);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        switch (event.getRawSlot()) {
            case 10 -> handleCancel(player);
            case 16 -> {
                Order fresh = storage().getOrder(order.getId());
                if (fresh != null && fresh.hasItemsInStash()) {
                    new CollectionGui(player, fresh).open(player);
                } else {
                    open(player);
                }
            }
            case 22 -> new YourOrdersGui(0).open(player);
        }
    }

    private void handleCancel(Player player) {
        Order fresh = storage().getOrder(order.getId());
        if (fresh == null) {
            msg().sendMessage(player, "errors.order-not-found");
            new YourOrdersGui(0).open(player);
            return;
        }
        if (fresh.getStatus() != OrderStatus.ACTIVE) {
            msg().sendMessage(player, "errors.order-not-active");
            open(player);
            return;
        }
        double refund = fresh.getRemainingAmount() * fresh.getPricePerItem();
        economy().deposit(player, refund);
        fresh.setStatus(OrderStatus.CANCELLED);
        storage().saveOrder(fresh);
        if (fresh.hasItemsInStash()) {
            ItemStack[] stash = fresh.getCollectionStash();
            if (stash != null) {
                for (ItemStack item : stash) {
                    if (item != null && item.getType() != Material.AIR) {
                        Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
                        for (ItemStack drop : overflow.values()) {
                            player.getWorld().dropItemNaturally(player.getLocation(), drop);
                        }
                    }
                }
                fresh.setCollectionStash(new ItemStack[45]);
                storage().saveOrder(fresh);
            }
        }
        player.closeInventory();
        msg().sendMessage(player, "success.order-cancelled", Map.of("%price%", economy().format(refund)));
        new YourOrdersGui(0).open(player);
    }

    private ItemStack buildOrderInfoItem(Order o) {
        ItemStack base = o.getRequestedItem().clone();
        String itemName = TurkishItemNames.get(o.getRequestedItem().getType());
        ItemUtil.setDisplayName(base, ColorUtil.colorize("&a" + font(itemName)));
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.colorize("&7" + font("Miktar") + ": &f" + o.getFilledAmount() + "/" + o.getTotalAmount()));
        lore.add(ColorUtil.colorize("&7" + font("Fiyat") + ": &a$" + NumberFormatter.format(o.getPricePerItem())));
        lore.add(ColorUtil.colorize("&7" + font("Durum") + ": &f" + turkishStatus(o.getStatus())));
        long remaining = o.getExpiresAt() - System.currentTimeMillis();
        if (remaining > 0 && o.getStatus() == OrderStatus.ACTIVE) {
            lore.add(ColorUtil.colorize("&7" + font("Bitis") + ": &f" + dev.esorder.util.TimeUtil.formatDuration(remaining)));
        }
        if (o.hasItemsInStash()) {
            lore.add(ColorUtil.colorize("&a" + font("Depoda item var") + ": &f" + countStashItems(o)));
        }
        if (o.isComplete()) lore.add(ColorUtil.colorize("&a&l" + font("Tamamlandi!")));
        if (o.getStatus() == OrderStatus.REMOVED_BY_ADMIN) lore.add(ColorUtil.colorize("&c" + font("Admin tarafindan kaldirildi")));
        ItemUtil.setLore(base, lore);
        return ItemUtil.hideAttributes(base);
    }

    private ItemStack buildCancelButton(Order o) {
        double refund = o.getRemainingAmount() * o.getPricePerItem();
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemUtil.setDisplayName(item, ColorUtil.colorize("&c" + font("Siparisi Iptal Et")));
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.colorize("&7" + font("Iade") + ": &a$" + NumberFormatter.format(refund)));
        lore.add(ColorUtil.colorize("&7" + font("Tikla: siparisi iptal et")));
        ItemUtil.setLore(item, lore);
        return ItemUtil.hideAttributes(item);
    }

    private ItemStack buildCollectButton(Order o) {
        int count = countStashItems(o);
        ItemStack item = new ItemStack(Material.CHEST);
        ItemUtil.setDisplayName(item, ColorUtil.colorize("&a" + font("Esyalari Al") + " &f(" + count + ")"));
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.colorize("&7" + font("Deponuzda esya bulunuyor")));
        lore.add(ColorUtil.colorize("&7" + font("Tikla: esyalari goster")));
        ItemUtil.setLore(item, lore);
        return ItemUtil.hideAttributes(item);
    }

    private int countStashItems(Order o) {
        ItemStack[] stash = o.getCollectionStash();
        if (stash == null) return 0;
        int count = 0;
        for (ItemStack item : stash) {
            if (item != null && item.getType() != Material.AIR) count += item.getAmount();
        }
        return count;
    }

    private String turkishStatus(OrderStatus status) {
        return switch (status) {
            case ACTIVE -> font("Aktif");
            case COMPLETE -> font("Tamamlandi");
            case CANCELLED -> font("Iptal Edildi");
            case ARCHIVED -> font("Arsivlendi");
            case REMOVED_BY_ADMIN -> font("Admin Kaldirildi");
        };
    }

    private static String font(String t) { return FontConverter.convert(t); }
}

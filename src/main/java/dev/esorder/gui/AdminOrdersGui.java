package dev.esorder.gui;

import dev.esorder.font.FontConverter;
import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;
import dev.esorder.util.ColorUtil;
import dev.esorder.util.ItemUtil;
import dev.esorder.util.NumberFormatter;
import dev.esorder.util.TurkishItemNames;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminOrdersGui extends BaseGui {

    private static final int PAGE_SIZE = 45;
    private final List<Order> displayedOrders = new ArrayList<>();
    private int page;

    public AdminOrdersGui(int page) {
        this.page = page;
    }

    @Override
    public void open(Player player) {
        List<Order> all = storage().getAllOrders().stream()
                .filter(o -> o.getStatus() == OrderStatus.ACTIVE && !o.isExpired())
                .sorted((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()))
                .collect(java.util.stream.Collectors.toList());

        inventory = Bukkit.createInventory(this, 54, ColorUtil.colorize("&4&l" + font("Espuw Admin - Siparisler")));
        displayedOrders.clear();

        int start = page * PAGE_SIZE;
        int end   = Math.min(start + PAGE_SIZE, all.size());
        for (int i = start; i < end; i++) {
            Order order = all.get(i);
            displayedOrders.add(order);
            inventory.setItem(i - start, buildOrderItem(order));
        }

        if (page > 0) {
            inventory.setItem(45, makeButton(Material.ARROW, ColorUtil.colorize("&a← " + font("Onceki"))));
        }
        if (end < all.size()) {
            inventory.setItem(53, makeButton(Material.ARROW, ColorUtil.colorize("&a" + font("Sonraki") + " →")));
        }
        inventory.setItem(49, makeButton(Material.BARRIER, ColorUtil.colorize("&c" + font("Kapat"))));

        plugin().getGuiManager().setOpenGui(player.getUniqueId(), this);
        player.openInventory(inventory);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        int slot = event.getRawSlot();

        if (slot >= 0 && slot < PAGE_SIZE) {
            if (slot >= displayedOrders.size()) return;
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType() == Material.AIR) return;
            Order order = displayedOrders.get(slot);
            deleteOrder(player, order);
            return;
        }

        switch (slot) {
            case 45 -> { if (page > 0) { page--; open(player); } }
            case 49 -> player.closeInventory();
            case 53 -> {
                List<Order> all = storage().getAllOrders().stream()
                        .filter(o -> o.getStatus() == OrderStatus.ACTIVE && !o.isExpired())
                        .collect(java.util.stream.Collectors.toList());
                if ((long)(page + 1) * PAGE_SIZE < all.size()) { page++; open(player); }
            }
        }
    }

    private void deleteOrder(Player admin, Order order) {
        Order fresh = storage().getOrder(order.getId());
        if (fresh == null || fresh.getStatus() != OrderStatus.ACTIVE) {
            open(admin);
            return;
        }

        double refund = fresh.getPricePerItem() * (fresh.getTotalAmount() - fresh.getFilledAmount());
        String adminName = admin.getName();

        fresh.setStatus(OrderStatus.REMOVED_BY_ADMIN);
        fresh.setRemovedByAdmin(true);
        fresh.setRemoveAdminName(adminName);
        storage().saveOrder(fresh);

        Player owner = Bukkit.getPlayer(fresh.getOwnerUUID());
        if (owner != null && owner.isOnline() && refund > 0) {
            economy().deposit(owner, refund);
            String itemName = TurkishItemNames.get(fresh.getRequestedItem().getType());
            owner.sendMessage(plugin().getMessageManager().get("admin.order-removed-player",
                    Map.of("%orderid%", fresh.getId().toString(), "%admin%", adminName)));
            if (fresh.hasItemsInStash()) {
                owner.sendMessage(plugin().getMessageManager().get("admin.order-removed-collect"));
            }
        }

        String itemName = TurkishItemNames.get(fresh.getRequestedItem().getType());
        admin.sendMessage(ColorUtil.colorize("&a" + font("Siparis silindi") + ": &f" + fresh.getOwnerName()
                + " &7- " + itemName + " &a(" + font("Iade") + ": $" + NumberFormatter.format(refund) + ")"));
        open(admin);
    }

    private ItemStack buildOrderItem(Order order) {
        ItemStack base = order.getRequestedItem().clone();
        String itemName = TurkishItemNames.get(order.getRequestedItem().getType());
        ItemUtil.setDisplayName(base, ColorUtil.colorize("&6" + order.getOwnerName() + " &7- &a" + font(itemName)));
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.colorize("&7" + font("Miktar") + ": &f" + order.getRemainingAmount() + "/" + order.getTotalAmount()));
        lore.add(ColorUtil.colorize("&7" + font("Fiyat") + ": &a$" + NumberFormatter.format(order.getPricePerItem())));
        lore.add(ColorUtil.colorize("&7" + font("Toplam odeme") + ": &f$" + NumberFormatter.format(order.getFilledAmount() * order.getPricePerItem())));
        lore.add(" ");
        lore.add(ColorUtil.colorize("&c" + font("Tikla: siparisi sil & iade yap")));
        ItemUtil.setLore(base, lore);
        return ItemUtil.hideAttributes(base);
    }

    private static String font(String t) { return FontConverter.convert(t); }
}

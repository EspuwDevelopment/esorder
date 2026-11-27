package dev.esorder.gui;

import dev.esorder.font.FontConverter;
import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;
import dev.esorder.util.ColorUtil;
import dev.esorder.util.ItemUtil;
import dev.esorder.util.NumberFormatter;
import dev.esorder.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Oyuncunun kendi siparişlerini yönettiği GUI — 45 slot.
 *
 * Ekran görüntüsü 1 stili:
 *   Slot 0..N-1  : Oyuncunun siparişleri (sıralı, cam yok)
 *   Slot N       : Yeni Sipariş butonu (PAPER) — hemen son siparişin sağına
 *   Slot N+1 ... : Boş
 *
 * Sayfalama yok — tüm siparişler tek sayfada.
 * Geri butonu yok — envanter kapat veya esc.
 */
public class YourOrdersGui extends BaseGui {

    private static final int INVENTORY_SIZE = 27;

    private final List<Order> displayedOrders = new ArrayList<>();

    public YourOrdersGui(int page) { /* sayfalama kaldırıldı, parametre korunuyor */ }

    // -----------------------------------------------------------------------
    // Aç
    // -----------------------------------------------------------------------

    @Override
    public void open(Player player) {
        UUID uuid = player.getUniqueId();
        List<Order> orders = new ArrayList<>(storage().getPlayerOrders(uuid));

        // Aktif önce, sonra oluşturulma tarihine göre azalan
        orders.sort((a, b) -> {
            if (a.getStatus() == OrderStatus.ACTIVE && b.getStatus() != OrderStatus.ACTIVE) return -1;
            if (b.getStatus() == OrderStatus.ACTIVE && a.getStatus() != OrderStatus.ACTIVE) return 1;
            return Long.compare(b.getCreatedAt(), a.getCreatedAt());
        });

        inventory = Bukkit.createInventory(this, INVENTORY_SIZE, cfg().getGuiTitle("your-orders"));
        displayedOrders.clear();

        // Siparişleri sol-baştan doldur
        int slot = 0;
        for (Order order : orders) {
            if (slot >= INVENTORY_SIZE - 1) break; // en az bir slot Yeni Sipariş için sakla
            displayedOrders.add(order);
            inventory.setItem(slot, buildOrderItem(order));
            slot++;
        }

        // Hemen arkasına Yeni Sipariş butonu
        if (slot < INVENTORY_SIZE) {
            inventory.setItem(slot, buildNewOrderButton());
        }

        // Geri kalan slotlar boş (cam yok)

        plugin().getGuiManager().setOpenGui(player.getUniqueId(), this);
        player.openInventory(inventory);
    }

    // -----------------------------------------------------------------------
    // Tıklama
    // -----------------------------------------------------------------------

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= INVENTORY_SIZE) return;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        // Yeni Sipariş butonu mu?
        if (isNewOrderButton(clicked)) {
            new NewOrderGui().open(player);
            return;
        }

        // Sipariş slotuna basıldı mı?
        if (slot < displayedOrders.size()) {
            new EditOrderGui(displayedOrders.get(slot)).open(player);
        }
    }

    // -----------------------------------------------------------------------
    // Item oluşturucular
    // -----------------------------------------------------------------------

    /** Yeni Sipariş butonu — PAPER, ekran görüntüsü 1 stili */
    private ItemStack buildNewOrderButton() {
        return makeButton(Material.PAPER,
                ColorUtil.colorize("&a&l" + font("Yeni Siparis")),
                ColorUtil.colorize("&f" + font("Yeni alim siparisi olustur")));
    }

    /** Sipariş gösterimi — ekran görüntüsü 4 stili */
    private ItemStack buildOrderItem(Order order) {
        ItemStack base     = order.getRequestedItem().clone();
        String    itemName = ItemUtil.getDisplayName(order.getRequestedItem());

        // Başlık: "<oyuncu> §7Siparişi"
        ItemUtil.setDisplayName(base,
                ColorUtil.colorize("&6" + order.getOwnerName()
                        + " &7" + font("Siparisi")));

        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.colorize("&f" + order.getTotalAmount() + " " + itemName));
        lore.add(ColorUtil.colorize("&f$" + NumberFormatter.format(order.getPricePerItem())
                + " &7" + font("her biri")));
        lore.add(" ");
        lore.add(ColorUtil.colorize("&e" + order.getFilledAmount()
                + "/" + order.getTotalAmount() + " &7" + font("Teslim Edildi")));

        double paid  = order.getFilledAmount()  * order.getPricePerItem();
        double total = order.getTotalAmount()    * order.getPricePerItem();
        lore.add(ColorUtil.colorize("&e$" + NumberFormatter.format(paid)
                + "/$" + NumberFormatter.format(total) + " &7" + font("Odendi")));

        if (order.hasItemsInStash()) {
            int stashCount = countStashItems(order);
            lore.add(" ");
            lore.add(ColorUtil.colorize("&a" + font("Depoda") + ": &f" + stashCount + " " + itemName));
            lore.add(ColorUtil.colorize("&f" + font("Teslim almak icin tikla")));
        }

        lore.add(" ");
        if (order.isComplete()) {
            lore.add(ColorUtil.colorize("&a&l" + font("Siparis Tamamlandi!")));
        } else if (order.getStatus() == OrderStatus.REMOVED_BY_ADMIN) {
            lore.add(ColorUtil.colorize("&c" + font("Admin tarafindan kaldirildi")));
        } else {
            long remaining = order.getExpiresAt() - System.currentTimeMillis();
            lore.add(remaining > 0
                    ? ColorUtil.colorize("&7" + TimeUtil.formatDuration(remaining) + " " + font("bitimine kalan"))
                    : ColorUtil.colorize("&c" + font("Suresi Doldu")));
        }

        lore.add(" ");
        lore.add(ColorUtil.colorize("&7" + font("Tikla: duzenleme / iptal")));

        ItemUtil.setLore(base, lore);
        return ItemUtil.hideAttributes(base);
    }

    // -----------------------------------------------------------------------
    // Yardımcılar
    // -----------------------------------------------------------------------

    private static String font(String text) { return FontConverter.convert(text); }

    private boolean isNewOrderButton(ItemStack item) {
        if (item == null || item.getType() != Material.PAPER) return false;
        if (!item.hasItemMeta()) return false;
        String name = item.getItemMeta().getDisplayName();
        return name != null && name.contains(font("Yeni Siparis"));
    }

    private int countStashItems(Order order) {
        ItemStack[] stash = order.getCollectionStash();
        if (stash == null) return 0;
        int count = 0;
        for (ItemStack item : stash) {
            if (item != null && item.getType() != Material.AIR) count += item.getAmount();
        }
        return count;
    }
}

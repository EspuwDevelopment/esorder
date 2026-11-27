package dev.esorder.gui;

import dev.esorder.font.FontConverter;
import dev.esorder.model.EnchantmentData;
import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;
import dev.esorder.util.ColorUtil;
import dev.esorder.util.ItemUtil;
import dev.esorder.util.NumberFormatter;
import dev.esorder.util.SignInputManager;
import dev.esorder.util.TurkishItemNames;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NewOrderGui extends BaseGui {

    private static final int SLOT_CANCEL  = 10;
    private static final int SLOT_ITEM    = 12;
    private static final int SLOT_AMOUNT  = 13;
    private static final int SLOT_PRICE   = 14;
    private static final int SLOT_CONFIRM = 16;

    private ItemStack            selectedItem;
    private int                  selectedAmount;
    private double               selectedPrice;
    private List<EnchantmentData> selectedEnchantments;

    public NewOrderGui() {
        this.selectedItem         = new ItemStack(Material.STONE);
        this.selectedAmount       = 1;
        this.selectedPrice        = 1.0;
        this.selectedEnchantments = new ArrayList<>();
    }

    public ItemStack              getSelectedItem()          { return selectedItem; }
    public void                   setSelectedItem(ItemStack i){ this.selectedItem = i; }
    public int                    getSelectedAmount()        { return selectedAmount; }
    public void                   setSelectedAmount(int a)   { this.selectedAmount = a; }
    public double                 getSelectedPrice()         { return selectedPrice; }
    public void                   setSelectedPrice(double p) { this.selectedPrice = p; }
    public List<EnchantmentData>  getSelectedEnchantments()  { return selectedEnchantments; }
    public void setSelectedEnchantments(List<EnchantmentData> l) {
        this.selectedEnchantments = l != null ? l : new ArrayList<>();
    }

    @Override
    public void open(Player player) {
        inventory = Bukkit.createInventory(this, 27, cfg().getGuiTitle("new-order"));

        inventory.setItem(SLOT_CANCEL, makeButton(Material.RED_STAINED_GLASS_PANE,
                ColorUtil.colorize("&c" + font("Iptal")),
                ColorUtil.colorize("&7" + font("Geri don"))));

        inventory.setItem(SLOT_ITEM,   buildItemButton());
        inventory.setItem(SLOT_AMOUNT, buildAmountButton());
        inventory.setItem(SLOT_PRICE,  buildPriceButton());
        inventory.setItem(SLOT_CONFIRM, buildConfirmButton());

        plugin().getGuiManager().setOpenGui(player.getUniqueId(), this);
        player.openInventory(inventory);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        switch (event.getRawSlot()) {
            case SLOT_CANCEL -> new YourOrdersGui(0).open(player);
            case SLOT_ITEM   -> new ItemSelectorGui(this, 0, null).open(player);
            case SLOT_AMOUNT -> {
                player.closeInventory();
                SignInputManager.getInstance().requestInput(player, "Miktar:", input -> {
                    try {
                        int amt = (int) NumberFormatter.parse(input);
                        if (amt > 0) this.selectedAmount = amt;
                    } catch (Exception ignored) {}
                    open(player);
                });
            }
            case SLOT_PRICE -> {
                player.closeInventory();
                SignInputManager.getInstance().requestInput(player, "Fiyat:", input -> {
                    try {
                        double price = NumberFormatter.parse(input.replace("$", ""));
                        if (price > 0) this.selectedPrice = price;
                    } catch (Exception ignored) {}
                    open(player);
                });
            }
            case SLOT_CONFIRM -> handleConfirm(player);
        }
    }

    private void handleConfirm(Player player) {
        if (selectedItem == null) {
            msg().sendMessage(player, "gui.new-order.item-not-selected"); return;
        }
        if (selectedAmount <= 0) {
            msg().sendMessage(player, "gui.new-order.amount-not-set"); return;
        }
        if (selectedPrice <= 0) {
            msg().sendMessage(player, "gui.new-order.price-not-set"); return;
        }
        double minPrice = cfg().getMinPricePerItem();
        if (selectedPrice < minPrice) {
            msg().sendMessage(player, "errors.min-price-not-met",
                    Map.of("%price%", economy().format(minPrice))); return;
        }
        List<Order> existing = storage().getPlayerOrders(player.getUniqueId());
        long active = existing.stream().filter(o -> o.getStatus() == OrderStatus.ACTIVE).count();
        if (active >= cfg().getMaxOrdersPerPlayer()) {
            msg().sendMessage(player, "errors.max-orders-reached",
                    Map.of("%limit%", String.valueOf(cfg().getMaxOrdersPerPlayer()))); return;
        }
        double taxRate   = cfg().getTaxRate();
        double totalCost = selectedAmount * selectedPrice * (1 + taxRate);
        if (!economy().has(player, totalCost)) {
            msg().sendMessage(player, "errors.not-enough-money",
                    Map.of("%total%", economy().format(totalCost))); return;
        }
        economy().withdraw(player, totalCost);
        long expiresAt = System.currentTimeMillis() + ((long) cfg().getExpiryDays() * 24 * 60 * 60 * 1000L);
        Order order = new Order(player.getUniqueId(), player.getName(),
                selectedItem.clone(), selectedAmount, selectedPrice, taxRate, expiresAt);
        order.setRequiredEnchantments(new ArrayList<>(selectedEnchantments));
        storage().saveOrder(order);
        player.closeInventory();
        String itemName = TurkishItemNames.get(selectedItem.getType());
        msg().sendMessage(player, "success.order-created",
                Map.of("%amount%", NumberFormatter.format(selectedAmount), "%item%", itemName));
    }

    private ItemStack buildAmountButton() {
        return makeButton(Material.BARREL,
                ColorUtil.colorize("&a" + font("Miktar") + ": &f" + selectedAmount),
                ColorUtil.colorize("&7" + font("Tabela ile degistir")));
    }

    private ItemStack buildItemButton() {
        ItemStack display = selectedItem != null ? selectedItem.clone() : new ItemStack(Material.STONE);
        String itemName = TurkishItemNames.get(display.getType());
        ItemUtil.setDisplayName(display, ColorUtil.colorize("&a" + font("Esya") + ": &f" + font(itemName)));
        List<String> lore = new ArrayList<>();
        if (!selectedEnchantments.isEmpty()) {
            lore.add(ColorUtil.colorize("&5" + font("Buyuler") + ":"));
            for (EnchantmentData ed : selectedEnchantments) {
                lore.add(ColorUtil.colorize("  &d" + prettifyKey(ed.getEnchantmentKey()) + " " + toRoman(ed.getLevel())));
            }
        }
        lore.add(ColorUtil.colorize("&7" + font("Tikla: degistir")));
        ItemUtil.setLore(display, lore);
        return ItemUtil.hideAttributes(display);
    }

    private ItemStack buildPriceButton() {
        return makeButton(Material.EMERALD,
                ColorUtil.colorize("&a" + font("Fiyat") + ": &f$" + NumberFormatter.format(selectedPrice)),
                ColorUtil.colorize("&7" + font("Esya basina fiyat")),
                ColorUtil.colorize("&7" + font("Tabela ile degistir")));
    }

    private ItemStack buildConfirmButton() {
        double taxRate = cfg().getTaxRate();
        double withTax = selectedAmount * selectedPrice * (1 + taxRate);
        return makeButton(Material.LIME_STAINED_GLASS_PANE,
                ColorUtil.colorize("&a&l" + font("Onayla")),
                ColorUtil.colorize("&7" + font("Toplam") + ": &a$" + NumberFormatter.format(withTax)),
                ColorUtil.colorize("&7" + font("Tikla: yayinla")));
    }

    private static String font(String t) { return FontConverter.convert(t); }

    private String prettifyKey(String key) {
        if (key == null) return "Unknown";
        String bare = key.contains(":") ? key.split(":")[1] : key;
        StringBuilder sb = new StringBuilder();
        for (String w : bare.split("_")) {
            if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase()).append(" ");
        }
        return sb.toString().trim();
    }

    private String toRoman(int l) {
        return switch (l) { case 1->"I"; case 2->"II"; case 3->"III"; case 4->"IV"; default->String.valueOf(l); };
    }
}

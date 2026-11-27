package dev.esorder.gui;

import dev.esorder.font.FontConverter;
import dev.esorder.util.ColorUtil;
import dev.esorder.util.ItemUtil;
import dev.esorder.util.SignInputManager;
import dev.esorder.util.TurkishItemNames;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class ItemSelectorGui extends BaseGui {

    private static final int PAGE_SIZE = 45;

    private final NewOrderGui parentGui;
    private int page;
    private String filterQuery;
    private final List<Material> allMaterials;

    public ItemSelectorGui(NewOrderGui parentGui, int page, String filterQuery) {
        this.parentGui   = parentGui;
        this.page        = page;
        this.filterQuery = filterQuery;
        this.allMaterials = Arrays.stream(Material.values())
                .filter(m -> m.isItem() && !m.isAir() && !m.isLegacy())
                .sorted((a, b) -> TurkishItemNames.get(a).compareToIgnoreCase(TurkishItemNames.get(b)))
                .collect(Collectors.toList());
    }

    public void setPage(int page)        { this.page = page; }
    public int  getPage()                { return page; }
    public void setFilterQuery(String q) { this.filterQuery = q; }
    public String getFilterQuery()       { return filterQuery; }

    @Override
    public void open(Player player) {
        inventory = Bukkit.createInventory(this, 54, cfg().getGuiTitle("item-selector"));

        List<Material> filtered = getFiltered();
        int start = page * PAGE_SIZE;
        int end   = Math.min(start + PAGE_SIZE, filtered.size());

        for (int i = 0; i < PAGE_SIZE; i++) {
            int idx = start + i;
            if (idx < end) {
                Material mat = filtered.get(idx);
                try {
                    ItemStack item = new ItemStack(mat);
                    String trName = TurkishItemNames.get(mat);
                    ItemUtil.setDisplayName(item, ColorUtil.colorize("&a" + font(trName)));
                    inventory.setItem(i, ItemUtil.hideAttributes(item));
                } catch (Exception ignored) {}
            }
        }

        inventory.setItem(45, makeButton(Material.ARROW,
                ColorUtil.colorize("&a← " + font("Geri"))));

        if (page > 0) {
            inventory.setItem(47, makeButton(Material.ARROW,
                    ColorUtil.colorize("&a← " + font("Onceki"))));
        }

        if (end < filtered.size()) {
            inventory.setItem(51, makeButton(Material.ARROW,
                    ColorUtil.colorize("&a" + font("Sonraki") + " →")));
        }

        String searchLore = (filterQuery != null && !filterQuery.isBlank())
                ? ColorUtil.colorize("&a" + font("Arama") + ": &f" + filterQuery)
                : ColorUtil.colorize("&7" + font("Ara: tabela ile yaz"));
        inventory.setItem(53, makeButton(Material.OAK_SIGN,
                ColorUtil.colorize("&a&l" + font("Ara")),
                searchLore,
                " ",
                ColorUtil.colorize("&7" + font("Ornek: elmas, tahta, kazma"))));

        plugin().getGuiManager().setOpenGui(player.getUniqueId(), this);
        player.openInventory(inventory);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();

        if (slot >= 0 && slot < PAGE_SIZE) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType() == Material.AIR) return;
            Material mat = clicked.getType();
            ItemStack sel = new ItemStack(mat);
            parentGui.setSelectedItem(sel);
            List<Enchantment> applicable = getApplicableEnchantments(sel);
            if (!applicable.isEmpty() && cfg().getMaxEnchantmentsPerOrder() > 0) {
                new EnchantmentPickerGui(parentGui, sel,
                        parentGui.getSelectedEnchantments()).open(player);
            } else {
                parentGui.setSelectedEnchantments(new java.util.ArrayList<>());
                parentGui.open(player);
            }
            return;
        }

        switch (slot) {
            case 45 -> parentGui.open(player);
            case 47 -> { if (page > 0) { page--; open(player); } }
            case 51 -> {
                List<Material> filtered = getFiltered();
                if ((long)(page + 1) * PAGE_SIZE < filtered.size()) { page++; open(player); }
            }
            case 53 -> {
                player.closeInventory();
                SignInputManager.getInstance().requestInput(player, "Ara:", input -> {
                    if (!input.isBlank()) {
                        this.filterQuery = input;
                        this.page = 0;
                    }
                    open(player);
                });
            }
        }
    }

    private static String font(String text) { return FontConverter.convert(text); }

    private List<Material> getFiltered() {
        if (filterQuery != null && !filterQuery.isBlank()) {
            String q = filterQuery.toLowerCase();
            return allMaterials.stream()
                    .filter(m -> TurkishItemNames.matchesTurkish(m, q))
                    .collect(Collectors.toList());
        }
        return allMaterials;
    }

    @SuppressWarnings("deprecation")
    static List<Enchantment> getApplicableEnchantments(ItemStack item) {
        return Arrays.stream(Enchantment.values())
                .filter(e -> e.canEnchantItem(item))
                .collect(Collectors.toList());
    }
}

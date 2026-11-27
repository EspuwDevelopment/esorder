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
import dev.esorder.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;


public class MainMenuGui extends BaseGui {

    public enum SortMode {
        EN_YENI, EN_COK_ODEME, EN_COK_TESLIM, EN_YUKSEK_FIYAT
    }

    public enum FilterCategory {
        HEPSI, BLOKLAR, ALETLER, YIYECEK, SAVAS, IKSIRLER, KITAPLAR, MALZEMELER, DIGER
    }

    private int page;
    private SortMode sortMode;
    private FilterCategory filterCategory;
    private String searchQuery;
    private final List<Order> displayedOrders = new ArrayList<>();

    private static final int PAGE_SIZE     = 36;
    private static final int INVENTORY_SIZE = 45;

    public MainMenuGui(Player viewer, int page, SortMode sortMode, FilterCategory filterCategory) {
        this.page           = page;
        this.sortMode       = sortMode       != null ? sortMode       : SortMode.EN_YENI;
        this.filterCategory = filterCategory != null ? filterCategory : FilterCategory.HEPSI;
        this.searchQuery    = null;
    }

    public void setSearchQuery(String query) { this.searchQuery = query; }
    public String getSearchQuery()           { return searchQuery; }
    public void setPage(int page)            { this.page = page; }
    public int getPage()                     { return page; }
    public SortMode getSortMode()            { return sortMode; }
    public FilterCategory getFilterCategory(){ return filterCategory; }

    @Override
    public void open(Player player) {
        List<Order> all = storage().getAllActiveOrders();
        List<Order> filtered = all.stream()
                .filter(o -> !o.isExpired())
                .filter(o -> o.getStatus() == OrderStatus.ACTIVE)
                .filter(this::matchesCategory)
                .filter(this::matchesSearch)
                .collect(Collectors.toList());
        filtered.sort(buildComparator());

        inventory = Bukkit.createInventory(this, INVENTORY_SIZE, cfg().getGuiTitle("main"));
        int start = page * PAGE_SIZE;
        int end   = Math.min(start + PAGE_SIZE, filtered.size());
        displayedOrders.clear();
        for (int i = start; i < end; i++) {
            Order order = filtered.get(i);
            displayedOrders.add(order);
            inventory.setItem(i - start, buildOrderItem(order));
        }

        inventory.setItem(38, buildSortButton());
        inventory.setItem(39, buildFilterButton());
        inventory.setItem(40, buildRefreshButton());
        inventory.setItem(41, buildSearchButton());
        inventory.setItem(42, buildYourOrdersButton());
        if (page > 0) {
            inventory.setItem(43, makeButton(Material.ARROW, ColorUtil.colorize("&7← " + font("Onceki"))));
        }
        if (end < filtered.size()) {
            inventory.setItem(44, makeButton(Material.ARROW, ColorUtil.colorize("&7" + font("Sonraki") + " →")));
        }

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
            if (isFillerItem(clicked)) return;
            Order order = displayedOrders.get(slot);
            if (order.getOwnerUUID().equals(player.getUniqueId())) {
                msg().sendMessage(player, "errors.cant-fulfill-own");
                return;
            }
            new DeliverItemsGui(order).open(player);
            return;
        }

        switch (slot) {
            case 38 -> {
                SortMode[] modes = SortMode.values();
                sortMode = modes[(sortMode.ordinal() + 1) % modes.length];
                open(player);
            }
            case 39 -> {
                FilterCategory[] cats = FilterCategory.values();
                filterCategory = cats[(filterCategory.ordinal() + 1) % cats.length];
                page = 0;
                open(player);
            }
            case 40 -> open(player);
            case 41 -> {
                player.closeInventory();
                dev.esorder.util.SignInputManager.getInstance().requestInput(player, "Ara:", input -> {
                    this.searchQuery = input.isBlank() ? null : input;
                    this.page = 0;
                    open(player);
                });
            }
            case 42 -> new YourOrdersGui(0).open(player);
            case 43 -> { if (page > 0) { page--; open(player); } }
            case 44 -> {
                List<Order> all = storage().getAllActiveOrders();
                long total = all.stream()
                        .filter(o -> !o.isExpired())
                        .filter(o -> o.getStatus() == OrderStatus.ACTIVE)
                        .filter(this::matchesCategory)
                        .filter(this::matchesSearch)
                        .count();
                if ((long)(page + 1) * PAGE_SIZE < total) { page++; open(player); }
            }
        }
    }

    private ItemStack buildSortButton() {
        List<String> lore = new ArrayList<>();
        for (SortMode mode : SortMode.values()) {
            String label = turkishSortName(mode);
            lore.add(mode == sortMode
                    ? ColorUtil.colorize("&a&l\u2022 " + label)
                    : ColorUtil.colorize("&f\u2022 " + label));
        }
        return makeButton(Material.CAULDRON, ColorUtil.colorize("&5&l" + font("Sirala")), lore);
    }

    private ItemStack buildFilterButton() {
        List<String> lore = new ArrayList<>();
        for (FilterCategory cat : FilterCategory.values()) {
            String label = turkishCatName(cat);
            lore.add(cat == filterCategory
                    ? ColorUtil.colorize("&a&l\u2022 " + label)
                    : ColorUtil.colorize("&f\u2022 " + label));
        }
        return makeButton(Material.HOPPER, ColorUtil.colorize("&5&l" + font("Filtrele")), lore);
    }

    private ItemStack buildRefreshButton() {
        return makeButton(Material.PAPER,
                ColorUtil.colorize("&a&l" + font("Siparisler")),
                ColorUtil.colorize("&f" + font("Yenilemek icin tikla")));
    }

    private ItemStack buildSearchButton() {
        String currentLine = searchQuery != null
                ? ColorUtil.colorize("&f" + font("Guncel") + ": &e" + searchQuery)
                : ColorUtil.colorize("&f" + font("Guncel") + ": &c" + font("Yok"));
        return makeButton(Material.OAK_SIGN,
                ColorUtil.colorize("&e&l" + font("Ara")),
                currentLine, " ",
                ColorUtil.colorize("&f" + font("Item adina gore ara")),
                ColorUtil.colorize("&7" + font("Sohbete yaz (ornek: 'elmas')")));
    }

    private ItemStack buildYourOrdersButton() {
        return makeButton(Material.CHEST,
                ColorUtil.colorize("&5&l" + font("Siparislerim")),
                ColorUtil.colorize("&f" + font("Siparislerini yonet")));
    }

    private ItemStack buildOrderItem(Order order) {
        ItemStack base = order.getRequestedItem().clone();
        String itemName = TurkishItemNames.get(order.getRequestedItem().getType());
        ItemUtil.setDisplayName(base, ColorUtil.colorize("&6" + order.getOwnerName() + " &7- &a" + font(itemName)));
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.colorize("&a" + font("Kalan") + ": &f" + NumberFormatter.format(order.getRemainingAmount()) + " " + font(itemName)));
        lore.add(ColorUtil.colorize("&a" + font("Fiyat") + ": &f$" + NumberFormatter.format(order.getPricePerItem()) + " &7" + font("her biri")));
        lore.add(" ");
        lore.add(ColorUtil.colorize("&7" + font("Teslim") + ": &f" + order.getFilledAmount() + "/" + order.getTotalAmount()));
        double paid  = order.getFilledAmount() * order.getPricePerItem();
        double total = order.getTotalAmount()  * order.getPricePerItem();
        lore.add(ColorUtil.colorize("&7" + font("Odenen") + ": &f$" + NumberFormatter.format(paid) + "/$" + NumberFormatter.format(total)));
        if (order.getRequiredEnchantments() != null && !order.getRequiredEnchantments().isEmpty()) {
            lore.add(" ");
            lore.add(ColorUtil.colorize("&7" + font("Gerekli Buyuler") + ":"));
            for (EnchantmentData ed : order.getRequiredEnchantments()) {
                lore.add(ColorUtil.colorize("  &5" + prettifyKey(ed.getEnchantmentKey()) + " " + ed.getLevel()));
            }
        }
        lore.add(" ");
        lore.add(ColorUtil.colorize("&a" + font("Teslim etmek icin tikla")));
        long remaining = order.getExpiresAt() - System.currentTimeMillis();
        lore.add(ColorUtil.colorize("&7" + TimeUtil.formatDuration(remaining) + " " + font("bitimine kalan")));
        ItemUtil.setLore(base, lore);
        return ItemUtil.hideAttributes(base);
    }


    private boolean matchesCategory(Order order) {
        if (filterCategory == FilterCategory.HEPSI) return true;
        Material mat = order.getRequestedItem().getType();
        return switch (filterCategory) {
            case BLOKLAR    -> mat.isBlock();
            case ALETLER    -> isToolMaterial(mat);
            case YIYECEK    -> mat.isEdible();
            case SAVAS      -> isCombatMaterial(mat);
            case IKSIRLER   -> isPotionMaterial(mat);
            case KITAPLAR   -> isBookMaterial(mat);
            case MALZEMELER -> isIngredientMaterial(mat);
            case DIGER      -> isUtilityMaterial(mat);
            default         -> true;
        };
    }

    private boolean matchesSearch(Order order) {
        if (searchQuery == null || searchQuery.isBlank()) return true;
        String name = ItemUtil.getDisplayName(order.getRequestedItem()).toLowerCase();
        return name.contains(searchQuery.toLowerCase())
                || order.getOwnerName().toLowerCase().contains(searchQuery.toLowerCase());
    }

    private Comparator<Order> buildComparator() {
        return switch (sortMode) {
            case EN_YENI         -> Comparator.comparingLong(Order::getCreatedAt).reversed();
            case EN_COK_ODEME    -> Comparator.comparingDouble(
                    (Order o) -> o.getFilledAmount() * o.getPricePerItem()).reversed();
            case EN_COK_TESLIM   -> Comparator.comparingInt(Order::getFilledAmount).reversed();
            case EN_YUKSEK_FIYAT -> Comparator.comparingDouble(Order::getPricePerItem).reversed();
        };
    }

    private String turkishSortName(SortMode mode) {
        return font(switch (mode) {
            case EN_YENI         -> "En Yeni";
            case EN_COK_ODEME    -> "En Cok Odeme";
            case EN_COK_TESLIM   -> "En Cok Teslim";
            case EN_YUKSEK_FIYAT -> "En Yuksek Fiyat";
        });
    }

    private String turkishCatName(FilterCategory cat) {
        return font(switch (cat) {
            case HEPSI      -> "Hepsi";
            case BLOKLAR    -> "Bloklar";
            case ALETLER    -> "Aletler";
            case YIYECEK    -> "Yiyecek";
            case SAVAS      -> "Savas";
            case IKSIRLER   -> "Iksirler";
            case KITAPLAR   -> "Kitaplar";
            case MALZEMELER -> "Malzemeler";
            case DIGER      -> "Diger";
        });
    }

    private static final List<Material> TOOL_MATERIALS = Arrays.asList(
            Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE,
            Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE,
            Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE,
            Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE,
            Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL,
            Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL,
            Material.WOODEN_HOE, Material.STONE_HOE, Material.IRON_HOE,
            Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE,
            Material.SHEARS, Material.FISHING_ROD, Material.FLINT_AND_STEEL,
            Material.COMPASS, Material.CLOCK, Material.SPYGLASS,
            Material.CARROT_ON_A_STICK, Material.WARPED_FUNGUS_ON_A_STICK
    );

    private static final List<Material> COMBAT_MATERIALS = Arrays.asList(
            Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD,
            Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD,
            Material.BOW, Material.CROSSBOW, Material.SHIELD, Material.TRIDENT,
            Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE,
            Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS,
            Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE,
            Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS,
            Material.IRON_HELMET, Material.IRON_CHESTPLATE,
            Material.IRON_LEGGINGS, Material.IRON_BOOTS,
            Material.GOLDEN_HELMET, Material.GOLDEN_CHESTPLATE,
            Material.GOLDEN_LEGGINGS, Material.GOLDEN_BOOTS,
            Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE,
            Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS,
            Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE,
            Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS,
            Material.TURTLE_HELMET, Material.TOTEM_OF_UNDYING,
            Material.END_CRYSTAL, Material.SPECTRAL_ARROW, Material.TIPPED_ARROW
    );

    private static final List<Material> POTION_MATERIALS = Arrays.asList(
            Material.POTION, Material.SPLASH_POTION,
            Material.LINGERING_POTION, Material.TIPPED_ARROW
    );

    private static final List<Material> BOOK_MATERIALS = Arrays.asList(
            Material.BOOK, Material.ENCHANTED_BOOK, Material.WRITTEN_BOOK,
            Material.WRITABLE_BOOK, Material.KNOWLEDGE_BOOK
    );

    private static final List<Material> INGREDIENT_MATERIALS = Arrays.asList(
            Material.GUNPOWDER, Material.BLAZE_POWDER, Material.BLAZE_ROD,
            Material.BONE, Material.BONE_MEAL, Material.COAL, Material.CHARCOAL,
            Material.IRON_INGOT, Material.GOLD_INGOT, Material.NETHERITE_INGOT,
            Material.DIAMOND, Material.EMERALD, Material.LAPIS_LAZULI,
            Material.REDSTONE, Material.QUARTZ, Material.SLIME_BALL,
            Material.MAGMA_CREAM, Material.SPIDER_EYE, Material.FERMENTED_SPIDER_EYE,
            Material.GHAST_TEAR, Material.NETHER_WART, Material.PHANTOM_MEMBRANE,
            Material.RABBIT_FOOT, Material.DRAGON_BREATH, Material.GOLDEN_CARROT,
            Material.GLISTERING_MELON_SLICE, Material.SUGAR, Material.GLOWSTONE_DUST,
            Material.ENDER_PEARL, Material.ENDER_EYE, Material.PRISMARINE_CRYSTALS,
            Material.PRISMARINE_SHARD, Material.NAUTILUS_SHELL, Material.HEART_OF_THE_SEA,
            Material.STRING, Material.FEATHER, Material.LEATHER, Material.INK_SAC,
            Material.GLOW_INK_SAC, Material.PAPER, Material.STICK, Material.FLINT,
            Material.GRAVEL, Material.SAND, Material.CLAY_BALL, Material.BRICK,
            Material.NETHER_BRICK, Material.GLASS_BOTTLE, Material.BREWING_STAND,
            Material.HONEYCOMB, Material.HONEY_BOTTLE, Material.HONEY_BLOCK,
            Material.TURTLE_SCUTE, Material.TURTLE_EGG, Material.AMETHYST_SHARD,
            Material.RAW_IRON, Material.RAW_GOLD, Material.RAW_COPPER,
            Material.COPPER_INGOT, Material.ECHO_SHARD, Material.DISC_FRAGMENT_5
    );

    private boolean isToolMaterial(Material mat)       { return TOOL_MATERIALS.contains(mat); }
    private boolean isCombatMaterial(Material mat)     { return COMBAT_MATERIALS.contains(mat); }
    private boolean isPotionMaterial(Material mat)     { return POTION_MATERIALS.contains(mat); }
    private boolean isBookMaterial(Material mat)       { return BOOK_MATERIALS.contains(mat); }
    private boolean isIngredientMaterial(Material mat) { return INGREDIENT_MATERIALS.contains(mat); }

    private boolean isUtilityMaterial(Material mat) {
        return !mat.isBlock() && !isToolMaterial(mat) && !mat.isEdible()
                && !isCombatMaterial(mat) && !isPotionMaterial(mat)
                && !isBookMaterial(mat) && !isIngredientMaterial(mat);
    }

    private static String font(String text) { return FontConverter.convert(text); }

    private boolean isFillerItem(ItemStack item) {
        if (item == null) return false;
        if (item.getType() == Material.GRAY_STAINED_GLASS_PANE) return true;
        if (!item.hasItemMeta()) return false;
        String name = item.getItemMeta().getDisplayName();
        return name != null && name.equals(" ");
    }

    private String prettifyKey(String key) {
        if (key == null) return "Unknown";
        String bare = key.contains(":") ? key.split(":")[1] : key;
        return Arrays.stream(bare.split("_"))
                .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
    }
}

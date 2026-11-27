package dev.esorder.gui;

import dev.esorder.font.FontConverter;
import dev.esorder.model.EnchantmentData;
import dev.esorder.util.ColorUtil;
import dev.esorder.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Büyü seçim GUI'sı — 54 slot.
 *
 * Ekran görüntüsü 4 stili:
 *   Slot 0      : Seçilen eşya (sadece görüntü)
 *   Slot 1      : gri cam ayraç
 *   Slot 2-44   : Büyülü kitaplar — SADECE seçili eşyaya uygulanabilenler
 *                 (Enchantment.canEnchantItem kontrolü)
 *   Kontrol (45-53):
 *     45  — İptal (RED_STAINED_GLASS_PANE)
 *     46-52 — boş
 *     53  — Onayla (LIME_STAINED_GLASS_PANE)
 *
 * Eğer eşyaya hiç büyü uygulanamıyorsa bu GUI açılmaz;
 * ItemSelectorGui direkt NewOrderGui'ye döner.
 *
 * Tıklama davranışı:
 *   - Seçilmemiş büyü → level 1 ile seç
 *   - Seçilmiş, max level değil → level+1
 *   - Seçilmiş, max level → seçimi kaldır
 */
public class EnchantmentPickerGui extends BaseGui {

    private final NewOrderGui            parentGui;
    private final ItemStack              targetItem;
    private final List<EnchantmentData>  selectedEnchantments;

    /** Bu eşyaya uygulanabilir büyüler — bir kez hesaplanır */
    private final List<Enchantment> applicable;

    // Slot sabitleri
    private static final int SLOT_ITEM      = 0;
    private static final int SLOT_SEP       = 1;
    private static final int ENCHANT_START  = 2;   // büyüler slot 2'den başlar
    private static final int ENCHANT_END    = 44;  // slot 44'e kadar (43 büyü kapasitesi)
    private static final int SLOT_CANCEL    = 45;
    private static final int SLOT_CONFIRM   = 53;

    public EnchantmentPickerGui(NewOrderGui parentGui, ItemStack targetItem,
                                List<EnchantmentData> existing) {
        this.parentGui            = parentGui;
        this.targetItem           = targetItem.clone();
        this.selectedEnchantments = new ArrayList<>(existing);

        // Sadece bu eşyaya uygulanabilir büyüleri al
        this.applicable = ItemSelectorGui.getApplicableEnchantments(targetItem);
    }

    // -----------------------------------------------------------------------
    // Aç
    // -----------------------------------------------------------------------

    @Override
    public void open(Player player) {
        inventory = Bukkit.createInventory(this, 54, cfg().getGuiTitle("enchantment-picker"));

        // Slot 0: Seçilen eşya (görüntü)
        ItemStack display = targetItem.clone();
        ItemUtil.setDisplayName(display,
                ColorUtil.colorize("&f" + font("Secilen Esya") + ": &a"
                        + ItemUtil.getDisplayName(targetItem)));
        List<String> displayLore = new ArrayList<>();
        displayLore.add(ColorUtil.colorize("&7" + font("Bu esyaya uygulanabilir buyuler")));
        displayLore.add(ColorUtil.colorize("&7" + font("asagida listelenmektedir")));
        ItemUtil.setLore(display, displayLore);
        inventory.setItem(SLOT_ITEM, ItemUtil.hideAttributes(display));

        // Slot 1: gri cam ayraç
        inventory.setItem(SLOT_SEP, ItemUtil.createFillerGlass());

        // Slot 2-44: Büyüler
        int maxSlot = ENCHANT_END; // dahil
        for (int i = 0; i < applicable.size() && (ENCHANT_START + i) <= maxSlot; i++) {
            Enchantment ench = applicable.get(i);
            inventory.setItem(ENCHANT_START + i, buildEnchantmentItem(ench));
        }
        // Kalan büyü slotları boş kalır (cam yok)

        // ── Kontrol (45-53) ───────────────────────────────────────────────────
        // 45: İptal (kırmızı cam)
        inventory.setItem(SLOT_CANCEL, makeButton(Material.RED_STAINED_GLASS_PANE,
                ColorUtil.colorize("&c&l" + font("Iptal")),
                ColorUtil.colorize("&f" + font("Buyusuz devam et"))));

        // 46-52: boş

        // 53: Onayla (yeşil cam)
        int selectedCount = selectedEnchantments.size();
        String confirmName = selectedCount > 0
                ? ColorUtil.colorize("&a&l" + font("Onayla") + " &7(" + selectedCount + ")")
                : ColorUtil.colorize("&a&l" + font("Onayla"));
        List<String> confirmLore = new ArrayList<>();
        if (!selectedEnchantments.isEmpty()) {
            confirmLore.add(ColorUtil.colorize("&7" + font("Secilen buyuler") + ":"));
            for (EnchantmentData ed : selectedEnchantments) {
                confirmLore.add(ColorUtil.colorize("  &d" + prettifyKey(ed.getEnchantmentKey())
                        + " " + toRoman(ed.getLevel())));
            }
        }
        confirmLore.add(ColorUtil.colorize("&f" + font("Onaylamak icin tikla")));
        inventory.setItem(SLOT_CONFIRM, makeButton(Material.LIME_STAINED_GLASS_PANE,
                confirmName, confirmLore.toArray(new String[0])));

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
        int maxEnch = cfg().getMaxEnchantmentsPerOrder();

        // Büyü slotları (2-44)
        if (slot >= ENCHANT_START && slot <= ENCHANT_END) {
            int idx = slot - ENCHANT_START;
            if (idx >= applicable.size()) return;

            Enchantment ench = applicable.get(idx);
            String key = ench.getKey().toString();

            // Mevcut seçimi kontrol et
            EnchantmentData existing = selectedEnchantments.stream()
                    .filter(e -> e.getEnchantmentKey().equals(key))
                    .findFirst().orElse(null);

            if (existing == null) {
                // Seçilmemiş → level 1 ile ekle
                if (maxEnch > 0 && selectedEnchantments.size() >= maxEnch) {
                    msg().sendMessage(player, "errors.max-enchantments-reached",
                            Map.of("%limit%", String.valueOf(maxEnch)));
                    return;
                }
                selectedEnchantments.add(new EnchantmentData(key, 1));
            } else if (existing.getLevel() < ench.getMaxLevel()) {
                // Level artır
                existing.setLevel(existing.getLevel() + 1);
            } else {
                // Max level → seçimi kaldır
                selectedEnchantments.removeIf(e -> e.getEnchantmentKey().equals(key));
            }
            open(player); // yenile
            return;
        }

        switch (slot) {
            // İptal — büyüsüz NewOrderGui'ye dön
            case SLOT_CANCEL -> {
                parentGui.setSelectedEnchantments(new ArrayList<>());
                parentGui.open(player);
            }
            // Onayla — seçilen büyüleri uygula ve NewOrderGui'ye dön
            case SLOT_CONFIRM -> {
                parentGui.setSelectedEnchantments(new ArrayList<>(selectedEnchantments));
                parentGui.open(player);
            }
        }
    }

    @Override
    public Inventory getInventory() { return inventory; }

    // -----------------------------------------------------------------------
    // Büyü item oluşturucu
    // -----------------------------------------------------------------------

    private ItemStack buildEnchantmentItem(Enchantment ench) {
        String key = ench.getKey().toString();

        // Seçili mi? Hangi level?
        EnchantmentData sel = selectedEnchantments.stream()
                .filter(e -> e.getEnchantmentKey().equals(key))
                .findFirst().orElse(null);

        boolean isSelected = sel != null;
        int     curLevel   = isSelected ? sel.getLevel() : 0;
        String  enchName   = prettifyKey(ench.getKey().getKey());

        ItemStack item = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta  meta = item.getItemMeta();
        if (meta == null) return item;

        // İsim: seçiliyse altın, değilse mor
        if (isSelected) {
            meta.setDisplayName(ColorUtil.colorize(
                    "&6&l" + enchName + " " + toRoman(curLevel)));
        } else {
            meta.setDisplayName(ColorUtil.colorize(
                    "&5" + enchName + " &8(Max: " + ench.getMaxLevel() + ")"));
        }

        List<String> lore = new ArrayList<>();
        if (isSelected) {
            lore.add(ColorUtil.colorize("&a✔ " + font("Secildi") + " &7(Level " + curLevel + ")"));
            if (curLevel < ench.getMaxLevel()) {
                lore.add(ColorUtil.colorize("&7" + font("Tikla: level artir") + " (" + (curLevel + 1) + ")"));
            } else {
                lore.add(ColorUtil.colorize("&7" + font("Tikla: secimi kaldir")));
            }
            // Seçili olunca parıltı efekti
            meta.addEnchant(ench, curLevel, true);
        } else {
            lore.add(ColorUtil.colorize("&7" + font("Tikla: sec (level 1)")));
        }
        meta.setLore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES,
                ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        item.setItemMeta(meta);
        return item;
    }

    // -----------------------------------------------------------------------
    // Yardımcılar
    // -----------------------------------------------------------------------

    private static String font(String text) { return FontConverter.convert(text); }

    private String prettifyKey(String key) {
        if (key == null) return "Unknown";
        String bare = key.contains(":") ? key.split(":")[1] : key;
        return Arrays.stream(bare.split("_"))
                .map(w -> w.isEmpty() ? w
                        : Character.toUpperCase(w.charAt(0)) + w.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
    }

    /** 1→I, 2→II, 3→III, 4→IV, 5→V */
    private String toRoman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(level);
        };
    }
}

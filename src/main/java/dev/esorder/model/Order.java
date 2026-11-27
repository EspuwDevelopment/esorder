package dev.esorder.model;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Order {

    private UUID id;
    private UUID ownerUUID;
    private String ownerName;
    private ItemStack requestedItem;
    private int totalAmount;
    private int filledAmount;
    private double pricePerItem;
    private double taxRate;
    private long createdAt;
    private long expiresAt;
    private OrderStatus status;
    private List<EnchantmentData> requiredEnchantments;
    private ItemStack[] collectionStash;
    private boolean removedByAdmin;
    private String removeAdminName;

    public Order(UUID ownerUUID, String ownerName, ItemStack requestedItem,
                 int totalAmount, double pricePerItem, double taxRate, long expiresAt) {
        this.id = UUID.randomUUID();
        this.ownerUUID = ownerUUID;
        this.ownerName = ownerName;
        this.requestedItem = requestedItem;
        this.totalAmount = totalAmount;
        this.filledAmount = 0;
        this.pricePerItem = pricePerItem;
        this.taxRate = taxRate;
        this.createdAt = System.currentTimeMillis();
        this.expiresAt = expiresAt;
        this.status = OrderStatus.ACTIVE;
        this.requiredEnchantments = new ArrayList<>();
        this.collectionStash = new ItemStack[45];
        this.removedByAdmin = false;
        this.removeAdminName = null;
    }

    public Order() {
        this.collectionStash = new ItemStack[45];
        this.requiredEnchantments = new ArrayList<>();
    }

    public int getRemainingAmount() { return totalAmount - filledAmount; }
    public double getTotalPrice() { return pricePerItem * totalAmount; }
    public double getTotalCostWithTax() { return getTotalPrice() * (1.0 + taxRate); }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiresAt && status == OrderStatus.ACTIVE;
    }

    public boolean isComplete() { return filledAmount >= totalAmount; }

    public boolean hasItemsInStash() {
        if (collectionStash == null) return false;
        for (ItemStack is : collectionStash) {
            if (is != null) return true;
        }
        return false;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getOwnerUUID() { return ownerUUID; }
    public void setOwnerUUID(UUID ownerUUID) { this.ownerUUID = ownerUUID; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public ItemStack getRequestedItem() { return requestedItem; }
    public void setRequestedItem(ItemStack requestedItem) { this.requestedItem = requestedItem; }
    public int getTotalAmount() { return totalAmount; }
    public void setTotalAmount(int totalAmount) { this.totalAmount = totalAmount; }
    public int getFilledAmount() { return filledAmount; }
    public void setFilledAmount(int filledAmount) { this.filledAmount = filledAmount; }
    public double getPricePerItem() { return pricePerItem; }
    public void setPricePerItem(double pricePerItem) { this.pricePerItem = pricePerItem; }
    public double getTaxRate() { return taxRate; }
    public void setTaxRate(double taxRate) { this.taxRate = taxRate; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getExpiresAt() { return expiresAt; }
    public void setExpiresAt(long expiresAt) { this.expiresAt = expiresAt; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public List<EnchantmentData> getRequiredEnchantments() { return requiredEnchantments; }
    public void setRequiredEnchantments(List<EnchantmentData> requiredEnchantments) {
        this.requiredEnchantments = requiredEnchantments != null ? requiredEnchantments : new ArrayList<>();
    }
    public ItemStack[] getCollectionStash() { return collectionStash; }
    public void setCollectionStash(ItemStack[] collectionStash) { this.collectionStash = collectionStash; }
    public boolean isRemovedByAdmin() { return removedByAdmin; }
    public void setRemovedByAdmin(boolean removedByAdmin) { this.removedByAdmin = removedByAdmin; }
    public String getRemoveAdminName() { return removeAdminName; }
    public void setRemoveAdminName(String removeAdminName) { this.removeAdminName = removeAdminName; }

    @Override
    public String toString() {
        return "Order{id=" + id + ", owner=" + ownerName + ", item=" + requestedItem.getType()
                + ", total=" + totalAmount + ", filled=" + filledAmount + ", status=" + status + "}";
    }
}

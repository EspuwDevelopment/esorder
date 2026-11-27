package dev.esorder.storage;

import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MemoryStorage implements StorageProvider {

    private final ConcurrentHashMap<UUID, Order> orders = new ConcurrentHashMap<>();

    @Override
    public void init() {}

    @Override
    public void shutdown() { orders.clear(); }

    @Override
    public void saveOrder(Order order) {
        if (order == null || order.getId() == null) {
            throw new IllegalArgumentException("Order and its ID must not be null.");
        }
        orders.put(order.getId(), order);
    }

    @Override
    public void deleteOrder(UUID orderId) {
        if (orderId != null) orders.remove(orderId);
    }

    @Override
    public void deleteAllExpiredOrders() {
        orders.entrySet().removeIf(e -> e.getValue().getStatus() == OrderStatus.ACTIVE && e.getValue().isExpired());
    }

    @Override
    public Order getOrder(UUID orderId) {
        if (orderId == null) return null;
        return orders.get(orderId);
    }

    @Override
    public List<Order> getAllActiveOrders() {
        List<Order> result = new ArrayList<>();
        for (Order order : orders.values()) {
            if (order.getStatus() == OrderStatus.ACTIVE && !order.isExpired()) result.add(order);
        }
        return result;
    }

    @Override
    public List<Order> getAllOrders() { return new ArrayList<>(orders.values()); }

    @Override
    public List<Order> getPlayerOrders(UUID playerUUID) {
        List<Order> result = new ArrayList<>();
        if (playerUUID == null) return result;
        for (Order order : orders.values()) {
            if (playerUUID.equals(order.getOwnerUUID())) result.add(order);
        }
        return result;
    }

    @Override
    public List<Order> getExpiredOrders() {
        List<Order> result = new ArrayList<>();
        for (Order order : orders.values()) {
            if (order.getStatus() == OrderStatus.ACTIVE && order.isExpired()) result.add(order);
        }
        return result;
    }
}

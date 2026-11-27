package dev.esorder.storage;

import dev.esorder.model.Order;

import java.util.List;
import java.util.UUID;

public interface StorageProvider {
    void init();
    void shutdown();
    void saveOrder(Order order);
    void deleteOrder(UUID orderId);
    Order getOrder(UUID orderId);
    List<Order> getAllActiveOrders();
    List<Order> getAllOrders();
    List<Order> getPlayerOrders(UUID playerUUID);
    List<Order> getExpiredOrders();
    void deleteAllExpiredOrders();
}

package dev.esorder.storage;

import dev.esorder.ESOrderPlugin;
import dev.esorder.model.EnchantmentData;
import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;
import dev.esorder.util.ItemUtil;
import org.bukkit.inventory.ItemStack;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SQLiteStorage implements StorageProvider {

    private final String fileName;
    private Connection connection;

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS esorder_orders (
                id TEXT PRIMARY KEY,
                owner_uuid TEXT NOT NULL,
                owner_name TEXT NOT NULL,
                requested_item TEXT NOT NULL,
                total_amount INTEGER NOT NULL,
                filled_amount INTEGER NOT NULL DEFAULT 0,
                price_per_item REAL NOT NULL,
                tax_rate REAL NOT NULL DEFAULT 0.0,
                created_at INTEGER NOT NULL,
                expires_at INTEGER NOT NULL,
                status TEXT NOT NULL DEFAULT 'ACTIVE',
                required_enchantments TEXT,
                collection_stash TEXT,
                removed_by_admin INTEGER NOT NULL DEFAULT 0,
                remove_admin_name TEXT
            );
            """;

    private static final String UPSERT_ORDER = """
            INSERT OR REPLACE INTO esorder_orders
                (id, owner_uuid, owner_name, requested_item, total_amount, filled_amount,
                 price_per_item, tax_rate, created_at, expires_at, status,
                 required_enchantments, collection_stash, removed_by_admin, remove_admin_name)
            VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?);
            """;

    private static final String SELECT_BY_ID  = "SELECT * FROM esorder_orders WHERE id = ?;";
    private static final String SELECT_ALL    = "SELECT * FROM esorder_orders;";
    private static final String SELECT_PLAYER = "SELECT * FROM esorder_orders WHERE owner_uuid = ?;";
    private static final String DELETE_BY_ID  = "DELETE FROM esorder_orders WHERE id = ?;";
    private static final String DELETE_EXPIRED = "DELETE FROM esorder_orders WHERE status = 'ACTIVE' AND expires_at < ?;";

    public SQLiteStorage(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public void init() {
        try {
            Class.forName("org.sqlite.JDBC");
            String path = ESOrderPlugin.getInstance().getDataFolder().getAbsolutePath() + "/" + fileName;
            connection = DriverManager.getConnection("jdbc:sqlite:" + path);
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA journal_mode=WAL;");
            }
            try (Statement st = connection.createStatement()) {
                st.execute(CREATE_TABLE);
            }
        } catch (ClassNotFoundException | SQLException e) {
            throw new RuntimeException("Failed to initialize SQLite storage.", e);
        }
    }

    @Override
    public void shutdown() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) connection.close();
            } catch (SQLException e) {
                ESOrderPlugin.getInstance().getLogger().warning("SQLite close error: " + e.getMessage());
            }
        }
    }

    private static final String UPDATE_STATUS_ONLY =
            "UPDATE esorder_orders SET owner_uuid=?, owner_name=?, total_amount=?, filled_amount=?, " +
            "price_per_item=?, tax_rate=?, created_at=?, expires_at=?, status=?, " +
            "required_enchantments=?, collection_stash=?, removed_by_admin=?, remove_admin_name=? WHERE id=?;";

    @Override
    public void saveOrder(Order order) {
        String serializedItem = ItemUtil.serialize(order.getRequestedItem());
        if (serializedItem == null) {
            try (PreparedStatement ps = connection.prepareStatement(UPDATE_STATUS_ONLY)) {
                ps.setString(1, order.getOwnerUUID().toString());
                ps.setString(2, order.getOwnerName());
                ps.setInt(3, order.getTotalAmount());
                ps.setInt(4, order.getFilledAmount());
                ps.setDouble(5, order.getPricePerItem());
                ps.setDouble(6, order.getTaxRate());
                ps.setLong(7, order.getCreatedAt());
                ps.setLong(8, order.getExpiresAt());
                ps.setString(9, order.getStatus().name());
                ps.setString(10, serializeEnchantments(order.getRequiredEnchantments()));
                ps.setString(11, ItemUtil.serialize(order.getCollectionStash()));
                ps.setInt(12, order.isRemovedByAdmin() ? 1 : 0);
                ps.setString(13, order.getRemoveAdminName());
                ps.setString(14, order.getId().toString());
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException("Failed to save order " + order.getId(), e);
            }
            return;
        }
        try (PreparedStatement ps = connection.prepareStatement(UPSERT_ORDER)) {
            ps.setString(1, order.getId().toString());
            ps.setString(2, order.getOwnerUUID().toString());
            ps.setString(3, order.getOwnerName());
            ps.setString(4, serializedItem);
            ps.setInt(5, order.getTotalAmount());
            ps.setInt(6, order.getFilledAmount());
            ps.setDouble(7, order.getPricePerItem());
            ps.setDouble(8, order.getTaxRate());
            ps.setLong(9, order.getCreatedAt());
            ps.setLong(10, order.getExpiresAt());
            ps.setString(11, order.getStatus().name());
            ps.setString(12, serializeEnchantments(order.getRequiredEnchantments()));
            ps.setString(13, ItemUtil.serialize(order.getCollectionStash()));
            ps.setInt(14, order.isRemovedByAdmin() ? 1 : 0);
            ps.setString(15, order.getRemoveAdminName());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save order " + order.getId(), e);
        }
    }

    @Override
    public void deleteOrder(UUID orderId) {
        try (PreparedStatement ps = connection.prepareStatement(DELETE_BY_ID)) {
            ps.setString(1, orderId.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete order " + orderId, e);
        }
    }

    @Override
    public void deleteAllExpiredOrders() {
        try (PreparedStatement ps = connection.prepareStatement(DELETE_EXPIRED)) {
            ps.setLong(1, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete expired orders.", e);
        }
    }

    @Override
    public Order getOrder(UUID orderId) {
        try (PreparedStatement ps = connection.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, orderId.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch order " + orderId, e);
        }
        return null;
    }

    @Override
    public List<Order> getAllActiveOrders() {
        List<Order> all = new ArrayList<>();
        String sql = "SELECT * FROM esorder_orders WHERE status = 'ACTIVE' AND expires_at > ?;";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, System.currentTimeMillis());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) all.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch active orders.", e);
        }
        return all;
    }

    @Override
    public List<Order> getAllOrders() {
        List<Order> all = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) all.add(mapRow(rs));
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch all orders.", e);
        }
        return all;
    }

    @Override
    public List<Order> getPlayerOrders(UUID playerUUID) {
        List<Order> all = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(SELECT_PLAYER)) {
            ps.setString(1, playerUUID.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) all.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch player orders.", e);
        }
        return all;
    }

    @Override
    public List<Order> getExpiredOrders() {
        List<Order> all = new ArrayList<>();
        String sql = "SELECT * FROM esorder_orders WHERE status = 'ACTIVE' AND expires_at < ?;";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, System.currentTimeMillis());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) all.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch expired orders.", e);
        }
        return all;
    }

    private Order mapRow(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setId(UUID.fromString(rs.getString("id")));
        order.setOwnerUUID(UUID.fromString(rs.getString("owner_uuid")));
        order.setOwnerName(rs.getString("owner_name"));
        order.setRequestedItem(ItemUtil.deserialize(rs.getString("requested_item")));
        order.setTotalAmount(rs.getInt("total_amount"));
        order.setFilledAmount(rs.getInt("filled_amount"));
        order.setPricePerItem(rs.getDouble("price_per_item"));
        order.setTaxRate(rs.getDouble("tax_rate"));
        order.setCreatedAt(rs.getLong("created_at"));
        order.setExpiresAt(rs.getLong("expires_at"));
        order.setStatus(OrderStatus.valueOf(rs.getString("status")));
        order.setRequiredEnchantments(deserializeEnchantments(rs.getString("required_enchantments")));
        order.setCollectionStash(parseStash(ItemUtil.deserializeArray(rs.getString("collection_stash"))));
        order.setRemovedByAdmin(rs.getInt("removed_by_admin") == 1);
        order.setRemoveAdminName(rs.getString("remove_admin_name"));
        return order;
    }

    private ItemStack[] parseStash(ItemStack[] raw) {
        if (raw == null || raw.length == 0) return new ItemStack[45];
        if (raw.length == 45) return raw;
        ItemStack[] stash = new ItemStack[45];
        System.arraycopy(raw, 0, stash, 0, Math.min(raw.length, 45));
        return stash;
    }

    private String serializeEnchantments(List<EnchantmentData> enchantments) {
        if (enchantments == null || enchantments.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < enchantments.size(); i++) {
            EnchantmentData ed = enchantments.get(i);
            sb.append("{\"key\":\"").append(escapeJson(ed.getEnchantmentKey()))
              .append("\",\"level\":").append(ed.getLevel()).append("}");
            if (i < enchantments.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    private List<EnchantmentData> deserializeEnchantments(String json) {
        List<EnchantmentData> list = new ArrayList<>();
        if (json == null || json.isBlank() || json.equals("[]")) return list;
        String trimmed = json.trim();
        if (trimmed.startsWith("[")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("]")) trimmed = trimmed.substring(0, trimmed.length() - 1);
        trimmed = trimmed.trim();
        if (trimmed.isEmpty()) return list;
        for (String entry : trimmed.split("\\},\\{")) {
            entry = entry.replace("{", "").replace("}", "").trim();
            String key = extractJsonString(entry, "key");
            int level = extractJsonInt(entry, "level");
            if (key != null) list.add(new EnchantmentData(key, level));
        }
        return list;
    }

    private String extractJsonString(String entry, String fieldName) {
        String search = "\"" + fieldName + "\":\"";
        int start = entry.indexOf(search);
        if (start == -1) return null;
        start += search.length();
        int end = entry.indexOf("\"", start);
        if (end == -1) return null;
        return entry.substring(start, end);
    }

    private int extractJsonInt(String entry, String fieldName) {
        String search = "\"" + fieldName + "\":";
        int start = entry.indexOf(search);
        if (start == -1) return 0;
        start += search.length();
        int end = start;
        while (end < entry.length() && (Character.isDigit(entry.charAt(end)) || entry.charAt(end) == '-')) end++;
        try {
            return Integer.parseInt(entry.substring(start, end).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}

package dev.esorder.config;

import dev.esorder.ESOrderPlugin;
import dev.esorder.storage.StorageType;
import dev.esorder.util.ColorUtil;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public class ConfigManager {

    private final ESOrderPlugin plugin;
    private FileConfiguration config;

    public ConfigManager(ESOrderPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        config = plugin.getConfig();
    }

    public String getLanguage() {
        return config.getString("Language", "tr");
    }

    public String getRawPrefix() {
        return config.getString("prefix", "&8[&bESOrder&8]&r ");
    }

    public String getPrefix() {
        String raw = getRawPrefix();
        if (raw == null || raw.trim().isEmpty()) return "";
        return ColorUtil.colorize(raw);
    }

    public int getMaxOrdersPerPlayer() {
        return config.getInt("orders.max-orders-per-player", 10);
    }

    public double getMinPricePerItem() {
        return config.getDouble("orders.min-price-per-item", 0.01);
    }

    public double getTaxRate() {
        double raw = config.getDouble("orders.tax-rate", 0.0);
        return Math.max(0.0, Math.min(1.0, raw));
    }

    public int getMaxEnchantmentsPerOrder() {
        return config.getInt("orders.max-enchantments-per-order", 5);
    }

    public int getExpiryDays() {
        return config.getInt("orders.expiry-days", 7);
    }

    public String getGuiTitle(String key) {
        return config.getString("gui-titles." + key, key);
    }

    public StorageType getStorageType() {
        String raw = config.getString("storage.type", "SQLITE");
        try {
            return StorageType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            return StorageType.SQLITE;
        }
    }

    public String getSqliteFile() {
        return config.getString("storage.sqlite.file", "esorder.db");
    }

    public String getMysqlHost() {
        return config.getString("storage.mysql.host", "localhost");
    }

    public int getMysqlPort() {
        return config.getInt("storage.mysql.port", 3306);
    }

    public String getMysqlDatabase() {
        return config.getString("storage.mysql.database", "esorder");
    }

    public String getMysqlUsername() {
        return config.getString("storage.mysql.username", "root");
    }

    public String getMysqlPassword() {
        return config.getString("storage.mysql.password", "");
    }

    public int getMysqlPoolSize() {
        return config.getInt("storage.mysql.pool-size", 10);
    }

    public List<String> getAliases() {
        return config.getStringList("commands.aliases");
    }
}

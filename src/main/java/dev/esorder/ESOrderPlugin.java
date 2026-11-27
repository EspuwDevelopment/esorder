package dev.esorder;

import dev.esorder.command.ESOrderAdminCommand;
import dev.esorder.command.OrderCommand;
import dev.esorder.config.ConfigManager;
import dev.esorder.config.MessageManager;
import dev.esorder.economy.EconomyManager;
import dev.esorder.gui.GuiManager;
import dev.esorder.listener.ChatInputListener;
import dev.esorder.listener.InventoryListener;
import dev.esorder.listener.PlayerListener;
import dev.esorder.listener.SignInputListener;
import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;
import dev.esorder.storage.MemoryStorage;
import dev.esorder.storage.MySQLStorage;
import dev.esorder.storage.SQLiteStorage;
import dev.esorder.storage.StorageProvider;
import dev.esorder.util.SchedulerUtil;
import dev.esorder.util.SignInputManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;

public class ESOrderPlugin extends JavaPlugin {

    private static ESOrderPlugin instance;

    private ConfigManager   configManager;
    private MessageManager  messageManager;
    private EconomyManager  economyManager;
    private StorageProvider storageProvider;
    private GuiManager      guiManager;

    public static ESOrderPlugin getInstance() { return instance; }

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        configManager = new ConfigManager(this);
        try {
            configManager.reload();
        } catch (Exception ex) {
            severe("Espuw Order hata verdi! Plugin kapatılıyor...");
            severe("config.yml de hata var");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        messageManager = new MessageManager(this);
        try {
            messageManager.reload();
        } catch (Exception ex) {
            severe("Espuw Order hata verdi! Plugin kapatılıyor...");
            String lang = configManager.getLanguage();
            severe("messages_" + lang + ".yml de hata var");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        guiManager = new GuiManager();

        SignInputManager signInputManager = new SignInputManager();
        SignInputManager.setInstance(signInputManager);

        economyManager = new EconomyManager();
        if (!economyManager.setup(this)) {
            severe("Espuw Order hata verdi! Plugin kapatılıyor...");
            severe("Vault ekonomi eklentisi bulunamadı. (EssentialsX vb. gerekli)");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        storageProvider = createStorage();
        try {
            storageProvider.init();
        } catch (Exception ex) {
            severe("Espuw Order hata verdi! Plugin kapatılıyor...");
            severe("Veritabanı başlatılamadı: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        OrderCommand orderCmd = new OrderCommand(this);
        getCommand("order").setExecutor(orderCmd);
        getCommand("order").setTabCompleter(orderCmd);

        ESOrderAdminCommand adminCmd = new ESOrderAdminCommand(this);
        getCommand("esorderadmin").setExecutor(adminCmd);
        getCommand("esorderadmin").setTabCompleter(adminCmd);

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new InventoryListener(), this);
        pm.registerEvents(new ChatInputListener(), this);
        pm.registerEvents(new PlayerListener(), this);
        pm.registerEvents(new SignInputListener(), this);

        SchedulerUtil.runTimerAsync(this::processExpiredOrders, 20L * 60 * 5, 20L * 60 * 5);

        getLogger().info("Espuw Order Başarıyla Aktif Hale Getirildi! discord.gg/mcdev");
    }

    @Override
    public void onDisable() {
        for (Player p : getServer().getOnlinePlayers()) {
            if (guiManager != null && guiManager.getOpenGui(p.getUniqueId()) != null) {
                p.closeInventory();
            }
        }
        if (storageProvider != null) {
            storageProvider.shutdown();
        }
    }

    private StorageProvider createStorage() {
        return switch (configManager.getStorageType()) {
            case MYSQL -> new MySQLStorage(
                    configManager.getMysqlHost(),
                    configManager.getMysqlPort(),
                    configManager.getMysqlDatabase(),
                    configManager.getMysqlUsername(),
                    configManager.getMysqlPassword(),
                    configManager.getMysqlPoolSize());
            case SQLITE -> new SQLiteStorage(configManager.getSqliteFile());
            default -> new MemoryStorage();
        };
    }

    private void processExpiredOrders() {
        List<Order> expired;
        try {
            expired = storageProvider.getExpiredOrders();
        } catch (Exception ex) {
            getLogger().warning("Süresi dolan siparişler işlenirken hata: " + ex.getMessage());
            return;
        }
        if (expired.isEmpty()) return;

        for (Order order : expired) {
            double refund = order.getPricePerItem() * order.getRemainingAmount();
            order.setStatus(OrderStatus.ARCHIVED);
            storageProvider.saveOrder(order);

            SchedulerUtil.runSync(() -> {
                Player owner = getServer().getPlayer(order.getOwnerUUID());
                if (owner != null && owner.isOnline() && refund > 0) {
                    economyManager.deposit(owner, refund);
                    owner.sendMessage(messageManager.get("success.order-cancelled",
                            Map.of("%price%", economyManager.format(refund))));
                }
            });
        }
    }

    private void severe(String msg) {
        getLogger().severe(msg);
    }

    public ConfigManager   getConfigManager()   { return configManager; }
    public MessageManager  getMessageManager()  { return messageManager; }
    public EconomyManager  getEconomyManager()  { return economyManager; }
    public StorageProvider getStorageProvider() { return storageProvider; }
    public GuiManager      getGuiManager()      { return guiManager; }
}

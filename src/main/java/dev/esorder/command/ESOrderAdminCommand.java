package dev.esorder.command;

import dev.esorder.ESOrderPlugin;
import dev.esorder.gui.AdminOrdersGui;
import dev.esorder.model.Order;
import dev.esorder.model.OrderStatus;
import dev.esorder.util.SchedulerUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ESOrderAdminCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION_ADMIN = "esorder.admin";
    private final ESOrderPlugin plugin;

    public ESOrderAdminCommand(ESOrderPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION_ADMIN)) {
            plugin.getMessageManager().sendMessage(sender, "general.no-permission");
            return true;
        }
        if (args.length == 0) { sendUsage(sender); return true; }
        switch (args[0].toLowerCase()) {
            case "reload"      -> handleReload(sender);
            case "removeorder" -> handleRemoveOrder(sender, args);
            case "gui"         -> handleGui(sender);
            default            -> sendUsage(sender);
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        plugin.getConfigManager().reload();
        plugin.getMessageManager().reload();
        plugin.getMessageManager().sendMessage(sender, "general.reload-success");
    }

    private void handleGui(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cBu komut sadece oyuncular için kullanılabilir.");
            return;
        }
        new AdminOrdersGui(0).open(player);
    }

    private void handleRemoveOrder(CommandSender sender, String[] args) {
        if (args.length < 3) {
            plugin.getMessageManager().sendMessage(sender, "general.invalid-usage");
            return;
        }
        UUID orderId;
        try {
            orderId = UUID.fromString(args[2]);
        } catch (IllegalArgumentException e) {
            plugin.getMessageManager().sendMessage(sender, "errors.invalid-uuid");
            return;
        }
        SchedulerUtil.runAsync(() -> {
            Order order = plugin.getStorageProvider().getOrder(orderId);
            if (order == null) {
                SchedulerUtil.runSync(() -> plugin.getMessageManager().sendMessage(sender, "errors.order-not-found"));
                return;
            }
            order.setStatus(OrderStatus.REMOVED_BY_ADMIN);
            order.setRemovedByAdmin(true);
            String adminName = (sender instanceof Player p) ? p.getName() : "Console";
            order.setRemoveAdminName(adminName);
            double refund = order.getPricePerItem() * (order.getTotalAmount() - order.getFilledAmount());
            UUID ownerUUID = order.getOwnerUUID();
            String ownerName = order.getOwnerName();
            boolean hasStash = order.hasItemsInStash();
            plugin.getStorageProvider().saveOrder(order);
            SchedulerUtil.runSync(() -> {
                Player owner = Bukkit.getPlayer(ownerUUID);
                if (owner != null && refund > 0.0) plugin.getEconomyManager().deposit(owner, refund);
                String key = hasStash ? "admin.order-removed-with-items" : "admin.order-removed";
                plugin.getMessageManager().sendMessage(sender, key, Map.of(
                        "%player%", ownerName,
                        "%orderid%", orderId.toString(),
                        "%refund%", plugin.getEconomyManager().format(refund)));
                if (owner != null) {
                    plugin.getMessageManager().sendMessage(owner, "admin.order-removed-player",
                            Map.of("%orderid%", orderId.toString(), "%admin%", adminName));
                    if (hasStash) plugin.getMessageManager().sendMessage(owner, "admin.order-removed-collect");
                }
            });
        });
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(plugin.getConfigManager().getPrefix() + "§eKullanim: /esorderadmin <reload|removeorder|gui>");
        sender.sendMessage(plugin.getConfigManager().getPrefix() + "§e  gui §7- Tüm aktif siparişleri görüntüle");
        sender.sendMessage(plugin.getConfigManager().getPrefix() + "§e  removeorder <oyuncu> <orderId>");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION_ADMIN)) return Collections.emptyList();
        if (args.length == 1) {
            List<String> subs = List.of("reload", "removeorder", "gui");
            String partial = args[0].toLowerCase();
            List<String> out = new ArrayList<>();
            for (String s : subs) if (s.startsWith(partial)) out.add(s);
            return out;
        }
        if (args.length == 2 && "removeorder".equalsIgnoreCase(args[0])) {
            String partial = args[1].toLowerCase();
            List<String> out = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(partial)) out.add(p.getName());
            }
            return out;
        }
        return Collections.emptyList();
    }
}

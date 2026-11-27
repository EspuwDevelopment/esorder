package dev.esorder.listener;

import dev.esorder.ESOrderPlugin;
import dev.esorder.gui.ItemSelectorGui;
import dev.esorder.gui.MainMenuGui;
import dev.esorder.gui.NewOrderGui;
import dev.esorder.model.ChatInputSession;
import dev.esorder.util.NumberFormatter;
import dev.esorder.util.SchedulerUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Map;

public class ChatInputListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        ESOrderPlugin plugin = ESOrderPlugin.getInstance();
        if (!plugin.getGuiManager().isInChatSession(player.getUniqueId())) return;
        event.setCancelled(true);
        String input = event.getMessage().trim();
        ChatInputSession session = plugin.getGuiManager().getChatSession(player.getUniqueId());
        plugin.getGuiManager().removeChatSession(player.getUniqueId());
        SchedulerUtil.runSync(() -> handleInput(player, session, input));
    }

    private void handleInput(Player player, ChatInputSession session, String input) {
        var msg = ESOrderPlugin.getInstance().getMessageManager();
        switch (session.getType()) {
            case AMOUNT -> {
                double val;
                try {
                    val = NumberFormatter.parse(input);
                } catch (NumberFormatException e) {
                    msg.sendMessage(player, "errors.invalid-number-format");
                    reopenContext(player, session);
                    return;
                }
                if (val <= 0) {
                    msg.sendMessage(player, "errors.positive-only");
                    reopenContext(player, session);
                    return;
                }
                if (val != Math.floor(val)) {
                    msg.sendMessage(player, "errors.invalid-number");
                    reopenContext(player, session);
                    return;
                }
                if (session.getContext() instanceof NewOrderGui gui) {
                    gui.setSelectedAmount((int) val);
                    msg.sendMessage(player, "success.amount-set", Map.of("%amount%", NumberFormatter.format(val)));
                    gui.open(player);
                }
            }
            case PRICE -> {
                double val;
                try {
                    val = NumberFormatter.parse(input);
                } catch (NumberFormatException e) {
                    msg.sendMessage(player, "errors.invalid-number-format");
                    reopenContext(player, session);
                    return;
                }
                if (val <= 0) {
                    msg.sendMessage(player, "errors.positive-only");
                    reopenContext(player, session);
                    return;
                }
                if (session.getContext() instanceof NewOrderGui gui) {
                    gui.setSelectedPrice(val);
                    msg.sendMessage(player, "success.price-set", Map.of("%price%", NumberFormatter.formatPrice(val)));
                    gui.open(player);
                }
            }
            case FILTER -> {
                if (session.getContext() instanceof ItemSelectorGui gui) {
                    gui.setFilterQuery(input.trim().isEmpty() ? null : input.trim());
                    gui.setPage(0);
                    msg.sendMessage(player, "success.filter-applied", Map.of("%search%", input));
                    gui.open(player);
                }
            }
            case SEARCH -> {
                boolean clear = input.equalsIgnoreCase("clear")
                        || input.equalsIgnoreCase("temizle")
                        || input.isEmpty();
                String query = clear ? null : input.trim();
                if (clear) {
                    msg.sendMessage(player, "success.search-cleared");
                } else {
                    msg.sendMessage(player, "success.search-applied", Map.of("%search%", query));
                }
                MainMenuGui gui = new MainMenuGui(player, 0, null, null);
                gui.setSearchQuery(query);
                gui.open(player);
            }
        }
    }

    private void reopenContext(Player player, ChatInputSession session) {
        if (session.getContext() instanceof NewOrderGui gui) {
            gui.open(player);
        } else if (session.getContext() instanceof ItemSelectorGui gui) {
            gui.open(player);
        }
    }
}

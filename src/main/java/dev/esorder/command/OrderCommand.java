package dev.esorder.command;

import dev.esorder.ESOrderPlugin;
import dev.esorder.gui.MainMenuGui;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class OrderCommand implements CommandExecutor, TabCompleter {

    private final ESOrderPlugin plugin;

    public OrderCommand(ESOrderPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getMessageManager().sendMessage(sender, "general.player-only");
            return true;
        }
        if (!player.hasPermission("esorder.use")) {
            plugin.getMessageManager().sendMessage(player, "general.no-permission");
            return true;
        }
        new MainMenuGui(player, 0, null, null).open(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return Collections.emptyList();
    }
}

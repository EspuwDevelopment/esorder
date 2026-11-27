package dev.esorder.listener;

import dev.esorder.ESOrderPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class PlayerListener implements Listener {

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        ESOrderPlugin plugin = ESOrderPlugin.getInstance();
        plugin.getGuiManager().removeOpenGui(uuid);
        plugin.getGuiManager().removeChatSession(uuid);
    }
}

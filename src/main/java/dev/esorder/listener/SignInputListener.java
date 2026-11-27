package dev.esorder.listener;

import dev.esorder.ESOrderPlugin;
import dev.esorder.util.SignInputManager;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class SignInputListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    @SuppressWarnings("deprecation")
    public void onSignChange(SignChangeEvent event) {
        Player player = event.getPlayer();
        SignInputManager mgr = SignInputManager.getInstance();
        if (mgr == null || !mgr.hasSession(player.getUniqueId())) return;

        SignInputManager.SignSession session = mgr.popSession(player.getUniqueId());
        if (session == null) return;

        event.setCancelled(true);

        String input = event.getLine(0);
        if (input == null) input = "";
        final String captured = input.trim();
        final Block block = session.getBlock();

        ESOrderPlugin.getInstance().getServer().getScheduler().runTask(
                ESOrderPlugin.getInstance(), () -> {
                    block.setType(session.getOriginalMaterial(), false);
                    session.getCallback().accept(captured);
                }
        );
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        SignInputManager mgr = SignInputManager.getInstance();
        if (mgr == null) return;
        SignInputManager.SignSession session = mgr.popSession(event.getPlayer().getUniqueId());
        if (session != null) mgr.restoreBlock(session);
    }
}

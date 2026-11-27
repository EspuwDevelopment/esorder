package dev.esorder.util;

import dev.esorder.ESOrderPlugin;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class SignInputManager {

    public static class SignSession {
        private final Block block;
        private final Material originalMaterial;
        private final Consumer<String> callback;

        public SignSession(Block block, Material original, Consumer<String> callback) {
            this.block = block;
            this.originalMaterial = original;
            this.callback = callback;
        }

        public Block getBlock()              { return block; }
        public Material getOriginalMaterial(){ return originalMaterial; }
        public Consumer<String> getCallback(){ return callback; }
    }

    private static SignInputManager instance;
    private final Map<UUID, SignSession> sessions = new ConcurrentHashMap<>();

    public static SignInputManager getInstance() { return instance; }
    public static void setInstance(SignInputManager m) { instance = m; }

    @SuppressWarnings("deprecation")
    public void requestInput(Player player, String promptLine, Consumer<String> callback) {
        Location loc = findSafeLocation(player);
        Block block = loc.getBlock();
        Material original = block.getType();

        block.setType(Material.OAK_SIGN, false);

        if (!(block.getState() instanceof Sign sign)) {
            block.setType(original, false);
            return;
        }

        try {
            sign.setLine(0, promptLine);
            sign.setLine(1, "");
            sign.setLine(2, "");
            sign.setLine(3, "");
            sign.update(true, false);
        } catch (Exception ignored) {}

        sessions.put(player.getUniqueId(), new SignSession(block, original, callback));

        try {
            player.openSign(sign);
        } catch (Exception e) {
            sessions.remove(player.getUniqueId());
            block.setType(original, false);
        }

        ESOrderPlugin.getInstance().getServer().getScheduler().runTaskLater(
                ESOrderPlugin.getInstance(), () -> {
                    if (sessions.containsKey(player.getUniqueId())) {
                        SignSession s = sessions.remove(player.getUniqueId());
                        restoreBlock(s);
                    }
                }, 300L
        );
    }

    public SignSession popSession(UUID playerId) {
        return sessions.remove(playerId);
    }

    public boolean hasSession(UUID playerId) {
        return sessions.containsKey(playerId);
    }

    public void restoreBlock(SignSession session) {
        if (session == null) return;
        session.getBlock().setType(session.getOriginalMaterial(), false);
    }

    private Location findSafeLocation(Player player) {
        Location base = player.getLocation().clone();
        int baseY = base.getBlockY();
        for (int dy = 3; dy <= 10; dy++) {
            Location candidate = base.clone();
            candidate.setY(baseY + dy);
            if (candidate.getBlock().getType().isAir()) {
                return candidate;
            }
        }
        Location fallback = base.clone();
        fallback.setY(baseY + 3);
        return fallback;
    }
}

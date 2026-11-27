package dev.esorder.gui;

import dev.esorder.model.ChatInputSession;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GuiManager {

    private final Map<UUID, BaseGui> openGuis = new ConcurrentHashMap<>();
    private final Map<UUID, ChatInputSession> chatSessions = new ConcurrentHashMap<>();

    public void setOpenGui(UUID playerId, BaseGui gui) {
        openGuis.put(playerId, gui);
    }

    public BaseGui getOpenGui(UUID playerId) {
        return openGuis.get(playerId);
    }

    public void removeOpenGui(UUID playerId) {
        openGuis.remove(playerId);
    }

    public void startChatSession(UUID playerId, ChatInputSession session) {
        chatSessions.put(playerId, session);
    }

    public ChatInputSession getChatSession(UUID playerId) {
        return chatSessions.get(playerId);
    }

    public boolean isInChatSession(UUID playerId) {
        return chatSessions.containsKey(playerId);
    }

    public void removeChatSession(UUID playerId) {
        chatSessions.remove(playerId);
    }
}

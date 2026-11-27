package dev.esorder.model;

import java.util.UUID;

public class ChatInputSession {

    public enum Type {
        AMOUNT, PRICE, FILTER, SEARCH
    }

    private final UUID playerUUID;
    private final Type type;
    private final Object context;

    public ChatInputSession(UUID playerUUID, Type type, Object context) {
        this.playerUUID = playerUUID;
        this.type = type;
        this.context = context;
    }

    public UUID getPlayerUUID() { return playerUUID; }
    public Type getType() { return type; }
    public Object getContext() { return context; }
}

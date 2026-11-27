package dev.esorder.model;

/**
 * Represents the lifecycle status of an {@link Order}.
 */
public enum OrderStatus {
    ACTIVE,
    COMPLETE,
    CANCELLED,
    ARCHIVED,
    REMOVED_BY_ADMIN
}

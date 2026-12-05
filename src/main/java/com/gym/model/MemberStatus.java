package com.gym.model;

public enum MemberStatus {
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring soon"),
    EXPIRED("Expired"),
    NONE("No subscription");

    private final String label;

    MemberStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }

    /** CSS class used to color this status, e.g. "status-expiring-soon" (defined in style.css). */
    public String cssClass() {
        return "status-" + name().toLowerCase().replace('_', '-');
    }
}

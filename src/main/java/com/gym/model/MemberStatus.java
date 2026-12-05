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
}

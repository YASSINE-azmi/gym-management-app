package com.gym.model;

import com.gym.util.I18n;

public enum MemberStatus {
    ACTIVE,
    EXPIRING_SOON,
    EXPIRED,
    NONE;

    /** Translated label, e.g. "Expiring soon" / "Expire bientôt" (key status.EXPIRING_SOON). */
    @Override
    public String toString() {
        return I18n.t("status." + name());
    }

    /** CSS class used to color this status, e.g. "status-expiring-soon" (defined in style.css). */
    public String cssClass() {
        return "status-" + name().toLowerCase().replace('_', '-');
    }
}

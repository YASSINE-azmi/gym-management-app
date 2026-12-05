package com.gym.util;

import com.gym.model.MemberOverview;
import com.gym.model.MemberStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Who should get a WhatsApp reminder, and what it says. Pure functions: easy to test. */
public final class Reminders {

    /** Expiring within this many days, or expired at most this many days ago. */
    public static final int WINDOW_DAYS = SubscriptionRules.EXPIRING_SOON_DAYS;

    private Reminders() {
    }

    /** Expiring soon, recently expired, or owing money. Long-expired members are left out (they left the gym). */
    public static boolean needed(MemberOverview m, LocalDate today) {
        MemberStatus status = SubscriptionRules.status(m.endDate(), today);
        boolean recentlyExpired = status == MemberStatus.EXPIRED && !m.endDate().isBefore(today.minusDays(WINDOW_DAYS));
        return status == MemberStatus.EXPIRING_SOON || recentlyExpired || owes(m);
    }

    /** Short reason shown in the list, e.g. "Ends on 2026-12-10" / "Owes 150.00". */
    public static String reason(MemberOverview m, LocalDate today) {
        String about = switch (SubscriptionRules.status(m.endDate(), today)) {
            case EXPIRING_SOON -> I18n.t("reminders.reasonEnds", m.endDate());
            case EXPIRED -> I18n.t("reminders.reasonEnded", m.endDate());
            default -> null;
        };
        String due = owes(m) ? I18n.t("reminders.reasonOwes", Forms.money(m.balanceDue())) : null;
        return about == null ? due : due == null ? about : about + " · " + due;
    }

    /** The WhatsApp message, in the app's language, addressed by first name. */
    public static String message(MemberOverview m, LocalDate today) {
        String name = m.member().firstName();
        String text = switch (SubscriptionRules.status(m.endDate(), today)) {
            case EXPIRING_SOON -> I18n.t("reminders.msgExpiring", name, m.endDate());
            case EXPIRED -> I18n.t("reminders.msgExpired", name, m.endDate());
            default -> I18n.t("reminders.msgDue", name, Forms.money(m.balanceDue()));
        };
        boolean dueAlreadySaid = SubscriptionRules.status(m.endDate(), today) == MemberStatus.ACTIVE
                || SubscriptionRules.status(m.endDate(), today) == MemberStatus.NONE;
        if (owes(m) && !dueAlreadySaid) {
            text += " " + I18n.t("reminders.msgAlsoDue", Forms.money(m.balanceDue()));
        }
        return text + "\n" + I18n.t("app.title");
    }

    /** "never", "today", "yesterday" or "N days ago". */
    public static String lastReminded(LocalDateTime at, LocalDate today) {
        if (at == null) {
            return I18n.t("reminders.never");
        }
        long days = ChronoUnit.DAYS.between(at.toLocalDate(), today);
        return days <= 0 ? I18n.t("reminders.today") : days == 1 ? I18n.t("reminders.yesterday") : I18n.t("reminders.daysAgo", days);
    }

    private static boolean owes(MemberOverview m) {
        return m.balanceDue() > 0.005;
    }
}

package com.gym.model;

import com.gym.util.MemberCode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * One row of the members table: the member, their latest subscription (may be null), what they still owe,
 * and when they were last sent a reminder (null = never).
 */
public record MemberOverview(Member member, String planName, LocalDate endDate, double balanceDue,
                             LocalDateTime lastRemindedAt) {

    /** Never reminded. */
    public MemberOverview(Member member, String planName, LocalDate endDate, double balanceDue) {
        this(member, planName, endDate, balanceDue, null);
    }

    /**
     * Search match. A full member code (typed or scanned, e.g. M000123) matches only that member;
     * otherwise name (either order), phone or part of the code. An empty query matches everyone.
     */
    public boolean matches(String query) {
        Integer scannedId = MemberCode.parse(query);
        if (scannedId != null) {
            return scannedId.equals(member.id());
        }
        String q = query.trim().toLowerCase();
        return q.isEmpty()
                || member.fullName().toLowerCase().contains(q)
                || (member.lastName() + " " + member.firstName()).toLowerCase().contains(q)
                || member.phone().contains(q)
                || MemberCode.of(member.id()).toLowerCase().contains(q);
    }
}

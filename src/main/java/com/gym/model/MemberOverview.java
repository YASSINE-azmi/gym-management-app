package com.gym.model;

import java.time.LocalDate;

/** One row of the members table: the member, their latest subscription (may be null) and what they still owe. */
public record MemberOverview(Member member, String planName, LocalDate endDate, double balanceDue) {

    /** Search match on name (either order) or phone; an empty query matches everyone. */
    public boolean matches(String query) {
        String q = query.trim().toLowerCase();
        return q.isEmpty()
                || member.fullName().toLowerCase().contains(q)
                || (member.lastName() + " " + member.firstName()).toLowerCase().contains(q)
                || member.phone().contains(q);
    }
}

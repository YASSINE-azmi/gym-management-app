package com.gym.model;

import java.time.LocalDate;

/** One row of the members table: the member, their latest subscription (may be null) and what they still owe. */
public record MemberOverview(Member member, String planName, LocalDate endDate, double balanceDue) {
}

package com.gym.model;

import java.time.LocalDateTime;

/** One visit (check-in) to the gym. */
public record Attendance(int memberId, String memberName, LocalDateTime checkedInAt) {
}

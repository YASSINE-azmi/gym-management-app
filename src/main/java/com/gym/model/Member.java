package com.gym.model;

import java.time.LocalDate;

/** A gym member. {@code id} is null until saved; email, birthDate, gender and notes are optional. */
public record Member(Integer id, String firstName, String lastName, String phone, String email,
                     LocalDate birthDate, String gender, LocalDate joinDate, String notes) {

    public String fullName() {
        return firstName + " " + lastName;
    }
}

package com.campuspulse.campuspulse.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class StudentDtos {

    private StudentDtos() {
    }

    /** Used by admins to create and update students. Password is required on create, optional on update (reset). */
    public record Request(
            @NotBlank(message = "Student ID is required")
            @Size(max = 30, message = "Student ID must be at most 30 characters")
            @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Student ID may contain only letters, digits, - and _") String studentCode,
            @NotBlank(message = "Name is required") @Size(max = 100) String name,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 120) String email,
            @Pattern(regexp = "^$|^[0-9+\\- ]{7,20}$", message = "Enter a valid phone number") String phone,
            @NotBlank(message = "Branch is required") @Size(max = 40) String branch,
            @NotNull(message = "CGPA is required")
            @DecimalMin(value = "0.0", message = "CGPA cannot be negative")
            @DecimalMax(value = "10.0", message = "CGPA cannot exceed 10") Double cgpa,
            @NotNull(message = "Backlogs is required") @Min(value = 0, message = "Backlogs cannot be negative") @Max(50) Integer backlogs,
            @Size(max = 500, message = "Skills must be at most 500 characters") String skills,
            @NotNull(message = "Graduation year is required")
            @Min(value = 2000, message = "Enter a valid graduation year") @Max(value = 2100, message = "Enter a valid graduation year") Integer graduationYear,
            @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters") String password) {
    }

    /** Students may only edit these fields on their own profile. */
    public record SelfUpdateRequest(
            @Pattern(regexp = "^$|^[0-9+\\- ]{7,20}$", message = "Enter a valid phone number") String phone,
            @Size(max = 500, message = "Skills must be at most 500 characters") String skills) {
    }

    public record Response(
            Long id,
            String studentCode,
            String name,
            String email,
            String phone,
            String branch,
            double cgpa,
            int backlogs,
            String skills,
            int graduationYear,
            boolean placed,
            LocalDateTime createdAt) {
    }
}

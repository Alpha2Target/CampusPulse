package com.campuspulse.campuspulse.dto;

import com.campuspulse.campuspulse.entity.ApplicationStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class DriveDtos {

    private DriveDtos() {
    }

    public record Request(
            @NotNull(message = "Company is required") Long companyId,
            @NotBlank(message = "Job role is required") @Size(max = 120) String jobRole,
            @NotNull(message = "Minimum CGPA is required")
            @DecimalMin(value = "0.0", message = "Minimum CGPA cannot be negative")
            @DecimalMax(value = "10.0", message = "Minimum CGPA cannot exceed 10") Double minCgpa,
            @Size(max = 300, message = "Eligible branches must be at most 300 characters") String eligibleBranches,
            @NotNull(message = "Maximum backlogs is required") @Min(value = 0, message = "Maximum backlogs cannot be negative") @Max(50) Integer maxBacklogs,
            @NotNull(message = "Package is required") @DecimalMin(value = "0.1", message = "Package must be greater than 0") Double packageLpa,
            @Size(max = 2000, message = "Description must be at most 2000 characters") String description,
            @NotNull(message = "Application deadline is required") LocalDate deadline,
            @Size(max = 500, message = "Required skills must be at most 500 characters") String requiredSkills,
            @Min(2000) @Max(2100) Integer graduationYear) {
    }

    public record Response(
            Long id,
            Long companyId,
            String companyName,
            String jobRole,
            double minCgpa,
            String eligibleBranches,
            int maxBacklogs,
            double packageLpa,
            String description,
            LocalDate deadline,
            String requiredSkills,
            Integer graduationYear,
            boolean open,
            long applicationCount) {
    }

    /** What a student sees for each drive: the drive plus a personal eligibility verdict. */
    public record StudentView(
            Response drive,
            boolean eligible,
            List<String> reasons,
            boolean applied,
            ApplicationStatus applicationStatus,
            Integer skillMatchPercent) {
    }

    /** What an admin sees when checking who is eligible for one drive. */
    public record StudentEligibility(
            Long studentId,
            String studentCode,
            String name,
            String branch,
            double cgpa,
            int backlogs,
            boolean eligible,
            List<String> reasons,
            ApplicationStatus applicationStatus) {
    }
}

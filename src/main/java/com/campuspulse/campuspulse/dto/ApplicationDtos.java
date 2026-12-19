package com.campuspulse.campuspulse.dto;

import com.campuspulse.campuspulse.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ApplicationDtos {

    private ApplicationDtos() {
    }

    public record StatusUpdateRequest(
            @NotNull(message = "Status is required") ApplicationStatus status,
            @Size(max = 1000, message = "Notes must be at most 1000 characters") String adminNotes) {
    }

    public record Response(
            Long id,
            Long studentId,
            String studentCode,
            String studentName,
            String branch,
            double cgpa,
            Long driveId,
            String companyName,
            String jobRole,
            double packageLpa,
            ApplicationStatus status,
            String adminNotes,
            LocalDateTime appliedAt,
            LocalDateTime updatedAt) {
    }
}

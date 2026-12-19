package com.campuspulse.campuspulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CompanyDtos {

    private CompanyDtos() {
    }

    public record Request(
            @NotBlank(message = "Company name is required") @Size(max = 150) String name,
            @Size(max = 200, message = "Website must be at most 200 characters") String website,
            @Size(max = 2000, message = "Description must be at most 2000 characters") String description,
            @NotBlank(message = "Industry is required") @Size(max = 80) String industry) {
    }

    public record Response(Long id, String name, String website, String description, String industry, long driveCount) {
    }
}

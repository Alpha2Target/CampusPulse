package com.campuspulse.campuspulse.dto;

import java.util.List;
import java.util.Map;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record BranchStat(String branch, long totalStudents, long placedStudents, double placementPercentage) {
    }

    public record Admin(
            long totalStudents,
            long totalCompanies,
            long totalDrives,
            long openDrives,
            long totalApplications,
            long shortlisted,
            long selected,
            long placedStudents,
            double placementPercentage,
            double averagePackageLpa,
            double highestPackageLpa,
            Map<String, Long> statusCounts,
            List<BranchStat> branchStats,
            List<ApplicationDtos.Response> recentApplications) {
    }

    public record Student(
            StudentDtos.Response profile,
            long openDrives,
            long eligibleDrives,
            long appliedCount,
            Map<String, Long> statusCounts,
            List<DriveDtos.StudentView> recommendedDrives,
            List<ApplicationDtos.Response> recentApplications) {
    }
}

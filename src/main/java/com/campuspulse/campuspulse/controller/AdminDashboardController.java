package com.campuspulse.campuspulse.controller;

import com.campuspulse.campuspulse.dto.DashboardDtos;
import com.campuspulse.campuspulse.entity.ApplicationStatus;
import com.campuspulse.campuspulse.service.DashboardService;
import com.campuspulse.campuspulse.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {

    private final DashboardService dashboard;
    private final ReportService reports;

    public AdminDashboardController(DashboardService dashboard, ReportService reports) {
        this.dashboard = dashboard;
        this.reports = reports;
    }

    @GetMapping("/dashboard")
    public DashboardDtos.Admin dashboard() {
        return dashboard.admin();
    }

    @GetMapping("/reports/students.csv")
    public ResponseEntity<byte[]> students() {
        return csv("students", reports.studentsCsv());
    }

    @GetMapping("/reports/applications.csv")
    public ResponseEntity<byte[]> applications(@RequestParam(required = false) ApplicationStatus status,
                                               @RequestParam(required = false) Long driveId,
                                               @RequestParam(required = false) String branch,
                                               @RequestParam(required = false) Double minCgpa,
                                               @RequestParam(required = false) String search) {
        return csv("applications", reports.applicationsCsv(status, driveId, branch, minCgpa, search));
    }

    @GetMapping("/reports/placements.csv")
    public ResponseEntity<byte[]> placements() {
        return csv("placements", reports.placementsCsv());
    }

    private ResponseEntity<byte[]> csv(String name, byte[] content) {
        String filename = "campuspulse-" + name + "-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(content);
    }
}

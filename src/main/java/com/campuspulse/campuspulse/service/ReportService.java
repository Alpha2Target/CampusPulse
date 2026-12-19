package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.dto.ApplicationDtos;
import com.campuspulse.campuspulse.dto.StudentDtos;
import com.campuspulse.campuspulse.entity.ApplicationStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds Excel-compatible CSV reports (UTF-8 with a byte order mark so Excel shows all characters correctly).
 * Cells that start with =, +, - or @ are prefixed with an apostrophe so spreadsheets never run them as formulas.
 */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final StudentService studentService;
    private final ApplicationService applicationService;

    public ReportService(StudentService studentService, ApplicationService applicationService) {
        this.studentService = studentService;
        this.applicationService = applicationService;
    }

    public byte[] studentsCsv() {
        List<String> lines = new ArrayList<>();
        lines.add(row("Student ID", "Name", "Email", "Phone", "Branch", "CGPA", "Backlogs", "Skills", "Graduation year", "Placed"));
        for (StudentDtos.Response s : studentService.search(null, null, null, null)) {
            lines.add(row(s.studentCode(), s.name(), s.email(), s.phone(), s.branch(), s.cgpa(), s.backlogs(),
                    s.skills(), s.graduationYear(), s.placed() ? "Yes" : "No"));
        }
        return toBytes(lines);
    }

    public byte[] applicationsCsv(ApplicationStatus status, Long driveId, String branch, Double minCgpa, String search) {
        List<String> lines = new ArrayList<>();
        lines.add(row("Application ID", "Student ID", "Student", "Branch", "CGPA", "Company", "Role", "Package (LPA)",
                "Status", "Admin notes", "Applied at", "Updated at"));
        for (ApplicationDtos.Response a : applicationService.adminList(status, driveId, branch, minCgpa, search)) {
            lines.add(row(a.id(), a.studentCode(), a.studentName(), a.branch(), a.cgpa(), a.companyName(), a.jobRole(),
                    a.packageLpa(), a.status(), a.adminNotes(), a.appliedAt(), a.updatedAt()));
        }
        return toBytes(lines);
    }

    /** Placement report: one row per SELECTED application. */
    public byte[] placementsCsv() {
        List<String> lines = new ArrayList<>();
        lines.add(row("Student ID", "Student", "Branch", "CGPA", "Company", "Role", "Package (LPA)", "Selected on"));
        for (ApplicationDtos.Response a : applicationService.adminList(ApplicationStatus.SELECTED, null, null, null, null)) {
            lines.add(row(a.studentCode(), a.studentName(), a.branch(), a.cgpa(), a.companyName(), a.jobRole(),
                    a.packageLpa(), a.updatedAt()));
        }
        return toBytes(lines);
    }

    private byte[] toBytes(List<String> lines) {
        return ("\uFEFF" + String.join("\r\n", lines) + "\r\n").getBytes(StandardCharsets.UTF_8);
    }

    private String row(Object... cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(cell(cells[i]));
        }
        return sb.toString();
    }

    private String cell(Object value) {
        String text = value == null ? "" : value.toString();
        if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            text = "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}

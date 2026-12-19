package com.campuspulse.campuspulse.controller;

import com.campuspulse.campuspulse.dto.ApplicationDtos;
import com.campuspulse.campuspulse.dto.DashboardDtos;
import com.campuspulse.campuspulse.dto.DriveDtos;
import com.campuspulse.campuspulse.dto.StudentDtos;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.security.CurrentUserService;
import com.campuspulse.campuspulse.service.ApplicationService;
import com.campuspulse.campuspulse.service.DashboardService;
import com.campuspulse.campuspulse.service.StudentPortalService;
import com.campuspulse.campuspulse.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Everything under /api/student acts on the student linked to the logged-in account.
 * No endpoint here accepts a student ID, so one student cannot reach another student's data.
 */
@RestController
@RequestMapping("/api/student")
public class StudentPortalController {

    private final CurrentUserService currentUser;
    private final StudentPortalService portal;
    private final StudentService studentService;
    private final ApplicationService applicationService;
    private final DashboardService dashboard;

    public StudentPortalController(CurrentUserService currentUser, StudentPortalService portal, StudentService studentService,
                                   ApplicationService applicationService, DashboardService dashboard) {
        this.currentUser = currentUser;
        this.portal = portal;
        this.studentService = studentService;
        this.applicationService = applicationService;
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public DashboardDtos.Student dashboard() {
        return dashboard.student(currentUser.requireStudent().getId());
    }

    @GetMapping("/profile")
    public StudentDtos.Response profile() {
        return portal.profile(currentUser.requireStudent().getId());
    }

    @PutMapping("/profile")
    public StudentDtos.Response updateProfile(@Valid @RequestBody StudentDtos.SelfUpdateRequest request) {
        Student student = currentUser.requireStudent();
        return studentService.updateOwnProfile(student, request);
    }

    @GetMapping("/drives")
    public List<DriveDtos.StudentView> drives() {
        return portal.drives(currentUser.requireStudent().getId());
    }

    @GetMapping("/drives/{id}")
    public DriveDtos.StudentView drive(@PathVariable Long id) {
        return portal.drive(currentUser.requireStudent().getId(), id);
    }

    @PostMapping("/drives/{id}/apply")
    public ResponseEntity<ApplicationDtos.Response> apply(@PathVariable Long id) {
        Long studentId = currentUser.requireStudent().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.apply(studentId, id));
    }

    @GetMapping("/applications")
    public List<ApplicationDtos.Response> applications() {
        return applicationService.forStudent(currentUser.requireStudent().getId());
    }
}

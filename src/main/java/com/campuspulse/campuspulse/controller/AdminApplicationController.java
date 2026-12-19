package com.campuspulse.campuspulse.controller;

import com.campuspulse.campuspulse.dto.ApplicationDtos;
import com.campuspulse.campuspulse.entity.ApplicationStatus;
import com.campuspulse.campuspulse.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/applications")
public class AdminApplicationController {

    private final ApplicationService service;

    public AdminApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping
    public List<ApplicationDtos.Response> list(@RequestParam(required = false) ApplicationStatus status,
                                               @RequestParam(required = false) Long driveId,
                                               @RequestParam(required = false) String branch,
                                               @RequestParam(required = false) Double minCgpa,
                                               @RequestParam(required = false) String search) {
        return service.adminList(status, driveId, branch, minCgpa, search);
    }

    @PatchMapping("/{id}/status")
    public ApplicationDtos.Response updateStatus(@PathVariable Long id,
                                                 @Valid @RequestBody ApplicationDtos.StatusUpdateRequest request) {
        return service.updateStatus(id, request);
    }
}

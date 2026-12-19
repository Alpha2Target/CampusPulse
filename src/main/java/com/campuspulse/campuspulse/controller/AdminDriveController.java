package com.campuspulse.campuspulse.controller;

import com.campuspulse.campuspulse.dto.DriveDtos;
import com.campuspulse.campuspulse.service.DriveService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/drives")
public class AdminDriveController {

    private final DriveService service;

    public AdminDriveController(DriveService service) {
        this.service = service;
    }

    @GetMapping
    public List<DriveDtos.Response> list(@RequestParam(required = false) String search,
                                         @RequestParam(required = false) Long companyId,
                                         @RequestParam(required = false) String state) {
        return service.search(search, companyId, state);
    }

    @GetMapping("/{id}")
    public DriveDtos.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/{id}/eligibility")
    public List<DriveDtos.StudentEligibility> eligibility(@PathVariable Long id) {
        return service.eligibilityForDrive(id);
    }

    @PostMapping
    public ResponseEntity<DriveDtos.Response> create(@Valid @RequestBody DriveDtos.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public DriveDtos.Response update(@PathVariable Long id, @Valid @RequestBody DriveDtos.Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        service.delete(id, force);
        return ResponseEntity.noContent().build();
    }
}

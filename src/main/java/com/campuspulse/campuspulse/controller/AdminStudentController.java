package com.campuspulse.campuspulse.controller;

import com.campuspulse.campuspulse.dto.StudentDtos;
import com.campuspulse.campuspulse.service.StudentService;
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
@RequestMapping("/api/admin/students")
public class AdminStudentController {

    private final StudentService service;

    public AdminStudentController(StudentService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudentDtos.Response> list(@RequestParam(required = false) String search,
                                           @RequestParam(required = false) String branch,
                                           @RequestParam(required = false) Double minCgpa,
                                           @RequestParam(required = false) Double maxCgpa) {
        return service.search(search, branch, minCgpa, maxCgpa);
    }

    @GetMapping("/{id}")
    public StudentDtos.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<StudentDtos.Response> create(@Valid @RequestBody StudentDtos.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public StudentDtos.Response update(@PathVariable Long id, @Valid @RequestBody StudentDtos.Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        service.delete(id, force);
        return ResponseEntity.noContent().build();
    }
}

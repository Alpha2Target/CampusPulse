package com.campuspulse.campuspulse.controller;

import com.campuspulse.campuspulse.dto.CompanyDtos;
import com.campuspulse.campuspulse.service.CompanyService;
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
@RequestMapping("/api/admin/companies")
public class AdminCompanyController {

    private final CompanyService service;

    public AdminCompanyController(CompanyService service) {
        this.service = service;
    }

    @GetMapping
    public List<CompanyDtos.Response> list(@RequestParam(required = false) String search) {
        return service.search(search);
    }

    @GetMapping("/{id}")
    public CompanyDtos.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<CompanyDtos.Response> create(@Valid @RequestBody CompanyDtos.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public CompanyDtos.Response update(@PathVariable Long id, @Valid @RequestBody CompanyDtos.Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        service.delete(id, force);
        return ResponseEntity.noContent().build();
    }
}

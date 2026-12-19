package com.campuspulse.campuspulse.controller;

import com.campuspulse.campuspulse.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final UserRepository users;

    public HealthController(UserRepository users) {
        this.users = users;
    }

    @GetMapping
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("application", "CampusPulse");
        body.put("time", LocalDateTime.now().toString());
        try {
            users.count();
            body.put("database", "UP");
        } catch (RuntimeException ex) {
            body.put("database", "DOWN");
        }
        return body;
    }
}

package com.campuspulse.campuspulse.controller;

import com.campuspulse.campuspulse.dto.AuthDtos;
import com.campuspulse.campuspulse.entity.AppUser;
import com.campuspulse.campuspulse.exception.BadRequestException;
import com.campuspulse.campuspulse.repository.UserRepository;
import com.campuspulse.campuspulse.security.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final CurrentUserService currentUser;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthController(AuthenticationManager authenticationManager, SecurityContextRepository securityContextRepository,
                          CurrentUserService currentUser, UserRepository users, PasswordEncoder encoder) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.currentUser = currentUser;
        this.users = users;
        this.encoder = encoder;
    }

    @PostMapping("/login")
    public AuthDtos.UserInfo login(@Valid @RequestBody AuthDtos.LoginRequest body,
                                   HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(body.username().trim(), body.password()));

        // Protect against session fixation: use a fresh session id once the user is authenticated.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        return toInfo(currentUser.requireUser());
    }

    @GetMapping("/me")
    public AuthDtos.UserInfo me() {
        return toInfo(currentUser.requireUser());
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(@Valid @RequestBody AuthDtos.ChangePasswordRequest body) {
        AppUser user = currentUser.requireUser();
        if (!encoder.matches(body.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(encoder.encode(body.newPassword()));
        users.save(user);
        return Map.of("message", "Password updated");
    }

    private AuthDtos.UserInfo toInfo(AppUser user) {
        Long studentId = user.getStudent() == null ? null : user.getStudent().getId();
        return new AuthDtos.UserInfo(user.getUsername(), user.getRole().name(), user.getDisplayName(), studentId);
    }
}

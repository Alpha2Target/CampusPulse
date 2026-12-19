package com.campuspulse.campuspulse.security;

import com.campuspulse.campuspulse.entity.AppUser;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Resolves the logged-in user from the security context. Student endpoints use this so a student
 * can only ever reach the record linked to their own account, never an ID taken from the request.
 */
@Component
public class CurrentUserService {

    private final UserRepository users;

    public CurrentUserService(UserRepository users) {
        this.users = users;
    }

    public AppUser requireUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Not authenticated");
        }
        return users.findByUsernameIgnoreCase(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Unknown user"));
    }

    public Student requireStudent() {
        AppUser user = requireUser();
        if (user.getStudent() == null) {
            throw new AccessDeniedException("This account is not linked to a student profile");
        }
        return user.getStudent();
    }
}

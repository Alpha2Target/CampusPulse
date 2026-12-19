package com.campuspulse.campuspulse.repository;

import com.campuspulse.campuspulse.entity.AppUser;
import com.campuspulse.campuspulse.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByRole(Role role);

    Optional<AppUser> findByStudentId(Long studentId);
}

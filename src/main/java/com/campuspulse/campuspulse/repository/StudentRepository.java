package com.campuspulse.campuspulse.repository;

import com.campuspulse.campuspulse.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsByStudentCodeIgnoreCase(String studentCode);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Student> findByStudentCodeIgnoreCase(String studentCode);

    Optional<Student> findByEmailIgnoreCase(String email);
}

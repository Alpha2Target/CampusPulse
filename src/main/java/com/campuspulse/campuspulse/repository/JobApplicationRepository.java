package com.campuspulse.campuspulse.repository;

import com.campuspulse.campuspulse.entity.ApplicationStatus;
import com.campuspulse.campuspulse.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    boolean existsByStudentIdAndDriveId(Long studentId, Long driveId);

    List<JobApplication> findByStudentId(Long studentId);

    List<JobApplication> findByDriveId(Long driveId);

    List<JobApplication> findByStatus(ApplicationStatus status);

    long countByStudentId(Long studentId);

    long countByDriveId(Long driveId);
}

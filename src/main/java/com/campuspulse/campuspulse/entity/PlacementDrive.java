package com.campuspulse.campuspulse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cp_drives")
@Getter
@Setter
public class PlacementDrive {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "job_role", nullable = false, length = 120)
    private String jobRole;

    @Column(name = "min_cgpa", nullable = false)
    private double minCgpa;

    /** Comma separated branch codes, or the single value ALL. */
    @Column(name = "eligible_branches", nullable = false, length = 300)
    private String eligibleBranches;

    @Column(name = "max_backlogs", nullable = false)
    private int maxBacklogs;

    @Column(name = "package_lpa", nullable = false)
    private double packageLpa;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private LocalDate deadline;

    @Column(name = "required_skills", length = 500)
    private String requiredSkills;

    /** Optional extra criterion: only this graduation batch may apply. */
    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}

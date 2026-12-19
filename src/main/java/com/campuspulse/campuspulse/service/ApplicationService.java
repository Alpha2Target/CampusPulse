package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.dto.ApplicationDtos;
import com.campuspulse.campuspulse.entity.ApplicationStatus;
import com.campuspulse.campuspulse.entity.JobApplication;
import com.campuspulse.campuspulse.entity.PlacementDrive;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.exception.BusinessRuleException;
import com.campuspulse.campuspulse.exception.ConflictException;
import com.campuspulse.campuspulse.exception.NotFoundException;
import com.campuspulse.campuspulse.repository.JobApplicationRepository;
import com.campuspulse.campuspulse.repository.PlacementDriveRepository;
import com.campuspulse.campuspulse.repository.StudentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ApplicationService {

    private final JobApplicationRepository applications;
    private final PlacementDriveRepository drives;
    private final StudentRepository students;
    private final EligibilityService eligibility;
    private final DtoMapper mapper;

    public ApplicationService(JobApplicationRepository applications, PlacementDriveRepository drives,
                              StudentRepository students, EligibilityService eligibility, DtoMapper mapper) {
        this.applications = applications;
        this.drives = drives;
        this.students = students;
        this.eligibility = eligibility;
        this.mapper = mapper;
    }

    public List<ApplicationDtos.Response> adminList(ApplicationStatus status, Long driveId, String branch,
                                                    Double minCgpa, String search) {
        String needle = TextUtil.lower(search);
        String branchFilter = TextUtil.clean(branch);
        return applications.findAll().stream()
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> driveId == null || a.getDrive().getId().equals(driveId))
                .filter(a -> branchFilter == null || a.getStudent().getBranch().equalsIgnoreCase(branchFilter))
                .filter(a -> minCgpa == null || a.getStudent().getCgpa() >= minCgpa)
                .filter(a -> needle.isEmpty()
                        || TextUtil.contains(a.getStudent().getName(), needle)
                        || TextUtil.contains(a.getStudent().getStudentCode(), needle)
                        || TextUtil.contains(a.getDrive().getCompany().getName(), needle)
                        || TextUtil.contains(a.getDrive().getJobRole(), needle))
                .sorted(Comparator.comparing(JobApplication::getUpdatedAt).reversed())
                .map(mapper::application)
                .collect(Collectors.toList());
    }

    public List<ApplicationDtos.Response> forStudent(Long studentId) {
        // Admin notes are internal, so they are removed from everything a student can see.
        return applications.findByStudentId(studentId).stream()
                .sorted(Comparator.comparing(JobApplication::getAppliedAt).reversed())
                .map(mapper::application)
                .map(a -> new ApplicationDtos.Response(a.id(), a.studentId(), a.studentCode(), a.studentName(), a.branch(),
                        a.cgpa(), a.driveId(), a.companyName(), a.jobRole(), a.packageLpa(), a.status(), null,
                        a.appliedAt(), a.updatedAt()))
                .collect(Collectors.toList());
    }

    @Transactional
    public ApplicationDtos.Response updateStatus(Long id, ApplicationDtos.StatusUpdateRequest r) {
        JobApplication a = applications.findById(id)
                .orElseThrow(() -> new NotFoundException("Application not found: " + id));
        a.setStatus(r.status());
        if (r.adminNotes() != null) {
            a.setAdminNotes(TextUtil.clean(r.adminNotes()));
        }
        applications.saveAndFlush(a);
        return mapper.application(a);
    }

    /**
     * Student applies to a drive. The student comes from the authenticated account, never from the request.
     * Rules: the drive must exist, the student must not have applied before, and the eligibility engine must pass.
     */
    @Transactional
    public ApplicationDtos.Response apply(Long studentId, Long driveId) {
        PlacementDrive drive = drives.findById(driveId)
                .orElseThrow(() -> new NotFoundException("Placement drive not found: " + driveId));
        Student student = students.findById(studentId)
                .orElseThrow(() -> new NotFoundException("Student not found: " + studentId));

        if (applications.existsByStudentIdAndDriveId(studentId, driveId)) {
            throw new ConflictException("You have already applied to this drive");
        }
        EligibilityService.Result result = eligibility.check(student, drive);
        if (!result.eligible()) {
            throw new BusinessRuleException("You are not eligible for this drive: " + String.join("; ", result.reasons()));
        }

        JobApplication application = new JobApplication();
        application.setStudent(student);
        application.setDrive(drive);
        application.setStatus(ApplicationStatus.APPLIED);
        try {
            applications.saveAndFlush(application);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("You have already applied to this drive");
        }
        return mapper.application(application);
    }
}

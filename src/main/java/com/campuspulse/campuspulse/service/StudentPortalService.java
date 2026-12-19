package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.dto.DriveDtos;
import com.campuspulse.campuspulse.dto.StudentDtos;
import com.campuspulse.campuspulse.entity.ApplicationStatus;
import com.campuspulse.campuspulse.entity.JobApplication;
import com.campuspulse.campuspulse.entity.PlacementDrive;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.exception.NotFoundException;
import com.campuspulse.campuspulse.repository.JobApplicationRepository;
import com.campuspulse.campuspulse.repository.PlacementDriveRepository;
import com.campuspulse.campuspulse.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Read-only views for the logged-in student: profile and per-drive eligibility. */
@Service
@Transactional(readOnly = true)
public class StudentPortalService {

    private final StudentRepository students;
    private final PlacementDriveRepository drives;
    private final JobApplicationRepository applications;
    private final EligibilityService eligibility;
    private final DtoMapper mapper;

    public StudentPortalService(StudentRepository students, PlacementDriveRepository drives,
                                JobApplicationRepository applications, EligibilityService eligibility, DtoMapper mapper) {
        this.students = students;
        this.drives = drives;
        this.applications = applications;
        this.eligibility = eligibility;
        this.mapper = mapper;
    }

    public StudentDtos.Response profile(Long studentId) {
        Student s = load(studentId);
        boolean placed = applications.findByStudentId(studentId).stream()
                .anyMatch(a -> a.getStatus() == ApplicationStatus.SELECTED);
        return mapper.student(s, placed);
    }

    /** Open drives first (soonest deadline first), then closed drives. */
    public List<DriveDtos.StudentView> drives(Long studentId) {
        Student s = load(studentId);
        LocalDate today = LocalDate.now();
        Map<Long, JobApplication> mine = new HashMap<>();
        for (JobApplication a : applications.findByStudentId(studentId)) {
            mine.put(a.getDrive().getId(), a);
        }
        return drives.findAll().stream()
                .sorted(Comparator.comparing((PlacementDrive d) -> d.getDeadline().isBefore(today))
                        .thenComparing(PlacementDrive::getDeadline))
                .map(d -> view(s, d, mine.get(d.getId())))
                .collect(Collectors.toList());
    }

    public DriveDtos.StudentView drive(Long studentId, Long driveId) {
        Student s = load(studentId);
        PlacementDrive d = drives.findById(driveId)
                .orElseThrow(() -> new NotFoundException("Placement drive not found: " + driveId));
        JobApplication mine = applications.findByStudentId(studentId).stream()
                .filter(a -> a.getDrive().getId().equals(driveId))
                .findFirst().orElse(null);
        return view(s, d, mine);
    }

    private DriveDtos.StudentView view(Student s, PlacementDrive d, JobApplication application) {
        EligibilityService.Result result = eligibility.check(s, d);
        return new DriveDtos.StudentView(
                mapper.drive(d, applications.countByDriveId(d.getId())),
                result.eligible(),
                result.reasons(),
                application != null,
                application == null ? null : application.getStatus(),
                eligibility.skillMatchPercent(s, d));
    }

    private Student load(Long id) {
        return students.findById(id).orElseThrow(() -> new NotFoundException("Student not found: " + id));
    }
}

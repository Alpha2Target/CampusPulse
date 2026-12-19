package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.dto.DriveDtos;
import com.campuspulse.campuspulse.entity.Company;
import com.campuspulse.campuspulse.entity.JobApplication;
import com.campuspulse.campuspulse.entity.PlacementDrive;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.exception.ConflictException;
import com.campuspulse.campuspulse.exception.NotFoundException;
import com.campuspulse.campuspulse.repository.CompanyRepository;
import com.campuspulse.campuspulse.repository.JobApplicationRepository;
import com.campuspulse.campuspulse.repository.PlacementDriveRepository;
import com.campuspulse.campuspulse.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DriveService {

    private final PlacementDriveRepository drives;
    private final CompanyRepository companies;
    private final StudentRepository students;
    private final JobApplicationRepository applications;
    private final EligibilityService eligibility;
    private final DtoMapper mapper;

    public DriveService(PlacementDriveRepository drives, CompanyRepository companies, StudentRepository students,
                        JobApplicationRepository applications, EligibilityService eligibility, DtoMapper mapper) {
        this.drives = drives;
        this.companies = companies;
        this.students = students;
        this.applications = applications;
        this.eligibility = eligibility;
        this.mapper = mapper;
    }

    /** state is "open", "closed" or empty for all. */
    public List<DriveDtos.Response> search(String search, Long companyId, String state) {
        String needle = TextUtil.lower(search);
        String wanted = TextUtil.lower(state);
        LocalDate today = LocalDate.now();
        return drives.findAll().stream()
                .filter(d -> needle.isEmpty()
                        || TextUtil.contains(d.getJobRole(), needle)
                        || TextUtil.contains(d.getCompany().getName(), needle)
                        || TextUtil.contains(d.getRequiredSkills(), needle)
                        || TextUtil.contains(d.getDescription(), needle))
                .filter(d -> companyId == null || d.getCompany().getId().equals(companyId))
                .filter(d -> wanted.isEmpty()
                        || (wanted.equals("open") && !d.getDeadline().isBefore(today))
                        || (wanted.equals("closed") && d.getDeadline().isBefore(today)))
                .sorted(Comparator.comparing(PlacementDrive::getDeadline).reversed())
                .map(d -> mapper.drive(d, applications.countByDriveId(d.getId())))
                .collect(Collectors.toList());
    }

    public DriveDtos.Response get(Long id) {
        PlacementDrive d = find(id);
        return mapper.drive(d, applications.countByDriveId(id));
    }

    @Transactional
    public DriveDtos.Response create(DriveDtos.Request r) {
        PlacementDrive d = new PlacementDrive();
        copy(d, r);
        drives.save(d);
        return mapper.drive(d, 0);
    }

    @Transactional
    public DriveDtos.Response update(Long id, DriveDtos.Request r) {
        PlacementDrive d = find(id);
        copy(d, r);
        drives.save(d);
        return mapper.drive(d, applications.countByDriveId(id));
    }

    /** A drive with applications needs force=true, which removes those applications too. */
    @Transactional
    public void delete(Long id, boolean force) {
        PlacementDrive d = find(id);
        List<JobApplication> apps = applications.findByDriveId(id);
        if (!apps.isEmpty() && !force) {
            throw new ConflictException("This drive has " + apps.size() + " application(s). Deleting will remove them as well.");
        }
        applications.deleteAll(apps);
        drives.delete(d);
    }

    /** Evaluates every student against one drive. Used by admins to see who can apply and why others cannot. */
    public List<DriveDtos.StudentEligibility> eligibilityForDrive(Long driveId) {
        PlacementDrive d = find(driveId);
        Map<Long, JobApplication> byStudent = new HashMap<>();
        for (JobApplication a : applications.findByDriveId(driveId)) {
            byStudent.put(a.getStudent().getId(), a);
        }
        return students.findAll().stream()
                .sorted(Comparator.comparing((Student s) -> s.getName().toLowerCase(Locale.ROOT)))
                .map(s -> {
                    EligibilityService.Result result = eligibility.check(s, d);
                    JobApplication app = byStudent.get(s.getId());
                    return new DriveDtos.StudentEligibility(s.getId(), s.getStudentCode(), s.getName(), s.getBranch(),
                            s.getCgpa(), s.getBacklogs(), result.eligible(), result.reasons(),
                            app == null ? null : app.getStatus());
                })
                .collect(Collectors.toList());
    }

    private PlacementDrive find(Long id) {
        return drives.findById(id).orElseThrow(() -> new NotFoundException("Placement drive not found: " + id));
    }

    private void copy(PlacementDrive d, DriveDtos.Request r) {
        Company company = companies.findById(r.companyId())
                .orElseThrow(() -> new NotFoundException("Company not found: " + r.companyId()));
        d.setCompany(company);
        d.setJobRole(r.jobRole().trim());
        d.setMinCgpa(r.minCgpa());
        d.setEligibleBranches(TextUtil.normalizeBranches(r.eligibleBranches()));
        d.setMaxBacklogs(r.maxBacklogs());
        d.setPackageLpa(r.packageLpa());
        d.setDescription(TextUtil.clean(r.description()));
        d.setDeadline(r.deadline());
        d.setRequiredSkills(TextUtil.normalizeSkills(r.requiredSkills()));
        d.setGraduationYear(r.graduationYear());
    }
}

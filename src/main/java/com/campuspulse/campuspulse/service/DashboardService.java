package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.dto.ApplicationDtos;
import com.campuspulse.campuspulse.dto.DashboardDtos;
import com.campuspulse.campuspulse.dto.DriveDtos;
import com.campuspulse.campuspulse.entity.ApplicationStatus;
import com.campuspulse.campuspulse.entity.JobApplication;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.repository.CompanyRepository;
import com.campuspulse.campuspulse.repository.JobApplicationRepository;
import com.campuspulse.campuspulse.repository.PlacementDriveRepository;
import com.campuspulse.campuspulse.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final StudentRepository students;
    private final CompanyRepository companies;
    private final PlacementDriveRepository drives;
    private final JobApplicationRepository applications;
    private final StudentPortalService portal;
    private final ApplicationService applicationService;
    private final DtoMapper mapper;

    public DashboardService(StudentRepository students, CompanyRepository companies, PlacementDriveRepository drives,
                            JobApplicationRepository applications, StudentPortalService portal,
                            ApplicationService applicationService, DtoMapper mapper) {
        this.students = students;
        this.companies = companies;
        this.drives = drives;
        this.applications = applications;
        this.portal = portal;
        this.applicationService = applicationService;
        this.mapper = mapper;
    }

    public DashboardDtos.Admin admin() {
        List<Student> allStudents = students.findAll();
        List<JobApplication> allApplications = applications.findAll();
        LocalDate today = LocalDate.now();

        Map<String, Long> statusCounts = countByStatus(allApplications);
        List<JobApplication> selected = allApplications.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SELECTED)
                .collect(Collectors.toList());
        Set<Long> placedIds = new HashSet<>();
        for (JobApplication a : selected) {
            placedIds.add(a.getStudent().getId());
        }

        double average = selected.stream().mapToDouble(a -> a.getDrive().getPackageLpa()).average().orElse(0);
        double highest = selected.stream().mapToDouble(a -> a.getDrive().getPackageLpa()).max().orElse(0);

        Map<String, long[]> perBranch = new TreeMap<>();
        for (Student s : allStudents) {
            long[] counts = perBranch.computeIfAbsent(s.getBranch(), key -> new long[2]);
            counts[0]++;
            if (placedIds.contains(s.getId())) {
                counts[1]++;
            }
        }
        List<DashboardDtos.BranchStat> branchStats = new ArrayList<>();
        for (Map.Entry<String, long[]> entry : perBranch.entrySet()) {
            long total = entry.getValue()[0];
            long placed = entry.getValue()[1];
            branchStats.add(new DashboardDtos.BranchStat(entry.getKey(), total, placed, percent(placed, total)));
        }

        long openDrives = drives.findAll().stream().filter(d -> !d.getDeadline().isBefore(today)).count();
        List<ApplicationDtos.Response> recent = allApplications.stream()
                .sorted(Comparator.comparing(JobApplication::getUpdatedAt).reversed())
                .limit(6)
                .map(mapper::application)
                .collect(Collectors.toList());

        return new DashboardDtos.Admin(
                allStudents.size(),
                companies.count(),
                drives.count(),
                openDrives,
                allApplications.size(),
                statusCounts.get(ApplicationStatus.SHORTLISTED.name()),
                statusCounts.get(ApplicationStatus.SELECTED.name()),
                placedIds.size(),
                percent(placedIds.size(), allStudents.size()),
                round2(average),
                round2(highest),
                statusCounts,
                branchStats,
                recent);
    }

    public DashboardDtos.Student student(Long studentId) {
        List<DriveDtos.StudentView> views = portal.drives(studentId);
        List<ApplicationDtos.Response> mine = applicationService.forStudent(studentId);

        long open = views.stream().filter(v -> v.drive().open()).count();
        long eligible = views.stream().filter(v -> v.eligible() && !v.applied()).count();
        List<DriveDtos.StudentView> recommended = views.stream()
                .filter(v -> v.eligible() && !v.applied())
                .limit(4)
                .collect(Collectors.toList());

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (ApplicationStatus status : ApplicationStatus.values()) {
            statusCounts.put(status.name(), mine.stream().filter(a -> a.status() == status).count());
        }
        List<ApplicationDtos.Response> recent = mine.stream().limit(5).collect(Collectors.toList());

        return new DashboardDtos.Student(portal.profile(studentId), open, eligible, mine.size(), statusCounts, recommended, recent);
    }

    private Map<String, Long> countByStatus(List<JobApplication> list) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status.name(), list.stream().filter(a -> a.getStatus() == status).count());
        }
        return counts;
    }

    private static double percent(long part, long whole) {
        return whole == 0 ? 0 : round1(part * 100.0 / whole);
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

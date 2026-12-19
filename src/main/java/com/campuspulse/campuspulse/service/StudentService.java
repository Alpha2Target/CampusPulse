package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.dto.StudentDtos;
import com.campuspulse.campuspulse.entity.AppUser;
import com.campuspulse.campuspulse.entity.ApplicationStatus;
import com.campuspulse.campuspulse.entity.JobApplication;
import com.campuspulse.campuspulse.entity.Role;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.exception.BadRequestException;
import com.campuspulse.campuspulse.exception.ConflictException;
import com.campuspulse.campuspulse.exception.NotFoundException;
import com.campuspulse.campuspulse.repository.JobApplicationRepository;
import com.campuspulse.campuspulse.repository.StudentRepository;
import com.campuspulse.campuspulse.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository students;
    private final UserRepository users;
    private final JobApplicationRepository applications;
    private final PasswordEncoder encoder;
    private final DtoMapper mapper;

    public StudentService(StudentRepository students, UserRepository users, JobApplicationRepository applications,
                          PasswordEncoder encoder, DtoMapper mapper) {
        this.students = students;
        this.users = users;
        this.applications = applications;
        this.encoder = encoder;
        this.mapper = mapper;
    }

    public List<StudentDtos.Response> search(String search, String branch, Double minCgpa, Double maxCgpa) {
        Set<Long> placed = placedStudentIds();
        String needle = TextUtil.lower(search);
        String branchFilter = TextUtil.clean(branch);
        return students.findAll().stream()
                .filter(s -> needle.isEmpty()
                        || TextUtil.contains(s.getName(), needle)
                        || TextUtil.contains(s.getStudentCode(), needle)
                        || TextUtil.contains(s.getEmail(), needle)
                        || TextUtil.contains(s.getSkills(), needle))
                .filter(s -> branchFilter == null || s.getBranch().equalsIgnoreCase(branchFilter))
                .filter(s -> minCgpa == null || s.getCgpa() >= minCgpa)
                .filter(s -> maxCgpa == null || s.getCgpa() <= maxCgpa)
                .sorted(Comparator.comparing((Student s) -> s.getName().toLowerCase(Locale.ROOT)))
                .map(s -> mapper.student(s, placed.contains(s.getId())))
                .collect(Collectors.toList());
    }

    public StudentDtos.Response get(Long id) {
        Student s = find(id);
        return mapper.student(s, placedStudentIds().contains(id));
    }

    @Transactional
    public StudentDtos.Response create(StudentDtos.Request r) {
        if (r.password() == null || r.password().length() < 8) {
            throw new BadRequestException("An initial password is required (minimum 8 characters)");
        }
        String code = r.studentCode().trim();
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (students.existsByStudentCodeIgnoreCase(code) || users.existsByUsernameIgnoreCase(code)) {
            throw new ConflictException("Student ID already exists: " + code);
        }
        if (students.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered: " + email);
        }

        Student s = new Student();
        copy(s, r);
        students.save(s);

        AppUser account = new AppUser();
        account.setUsername(code);
        account.setPasswordHash(encoder.encode(r.password()));
        account.setRole(Role.STUDENT);
        account.setDisplayName(s.getName());
        account.setStudent(s);
        users.save(account);

        return mapper.student(s, false);
    }

    @Transactional
    public StudentDtos.Response update(Long id, StudentDtos.Request r) {
        Student s = find(id);
        String code = r.studentCode().trim();
        String email = r.email().trim().toLowerCase(Locale.ROOT);

        students.findByStudentCodeIgnoreCase(code).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new ConflictException("Student ID already exists: " + code);
            }
        });
        students.findByEmailIgnoreCase(email).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new ConflictException("Email is already registered: " + email);
            }
        });

        copy(s, r);
        students.save(s);

        AppUser account = users.findByStudentId(id).orElse(null);
        if (account != null) {
            if (!account.getUsername().equalsIgnoreCase(code)) {
                if (users.existsByUsernameIgnoreCase(code)) {
                    throw new ConflictException("A login named " + code + " already exists");
                }
                account.setUsername(code);
            }
            account.setDisplayName(s.getName());
            if (r.password() != null && !r.password().isBlank()) {
                account.setPasswordHash(encoder.encode(r.password()));
            }
            users.save(account);
        }
        return mapper.student(s, placedStudentIds().contains(id));
    }

    @Transactional
    public StudentDtos.Response updateOwnProfile(Student current, StudentDtos.SelfUpdateRequest r) {
        Student s = find(current.getId());
        s.setPhone(TextUtil.clean(r.phone()));
        s.setSkills(TextUtil.normalizeSkills(r.skills()));
        students.save(s);
        return mapper.student(s, placedStudentIds().contains(s.getId()));
    }

    /** Deleting a student who has applications needs force=true, which removes those applications too. */
    @Transactional
    public void delete(Long id, boolean force) {
        Student s = find(id);
        List<JobApplication> apps = applications.findByStudentId(id);
        if (!apps.isEmpty() && !force) {
            throw new ConflictException("This student has " + apps.size() + " application(s). Deleting will remove them as well.");
        }
        applications.deleteAll(apps);
        users.findByStudentId(id).ifPresent(users::delete);
        students.delete(s);
    }

    private Student find(Long id) {
        return students.findById(id).orElseThrow(() -> new NotFoundException("Student not found: " + id));
    }

    private Set<Long> placedStudentIds() {
        return applications.findByStatus(ApplicationStatus.SELECTED).stream()
                .map(a -> a.getStudent().getId())
                .collect(Collectors.toSet());
    }

    private void copy(Student s, StudentDtos.Request r) {
        s.setStudentCode(r.studentCode().trim());
        s.setName(r.name().trim());
        s.setEmail(r.email().trim().toLowerCase(Locale.ROOT));
        s.setPhone(TextUtil.clean(r.phone()));
        s.setBranch(r.branch().trim().toUpperCase(Locale.ROOT));
        s.setCgpa(r.cgpa());
        s.setBacklogs(r.backlogs());
        s.setSkills(TextUtil.normalizeSkills(r.skills()));
        s.setGraduationYear(r.graduationYear());
    }
}

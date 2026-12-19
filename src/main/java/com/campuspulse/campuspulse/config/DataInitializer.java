package com.campuspulse.campuspulse.config;

import com.campuspulse.campuspulse.entity.AppUser;
import com.campuspulse.campuspulse.entity.ApplicationStatus;
import com.campuspulse.campuspulse.entity.Company;
import com.campuspulse.campuspulse.entity.JobApplication;
import com.campuspulse.campuspulse.entity.PlacementDrive;
import com.campuspulse.campuspulse.entity.Role;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.repository.CompanyRepository;
import com.campuspulse.campuspulse.repository.JobApplicationRepository;
import com.campuspulse.campuspulse.repository.PlacementDriveRepository;
import com.campuspulse.campuspulse.repository.StudentRepository;
import com.campuspulse.campuspulse.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Creates the first admin account and (optionally) demo data on an empty database.
 * Nothing is overwritten on later runs: each block only runs when its table is empty.
 * Credentials come from application.properties / environment variables, not from the code.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository users;
    private final StudentRepository students;
    private final CompanyRepository companies;
    private final PlacementDriveRepository drives;
    private final JobApplicationRepository applications;
    private final PasswordEncoder encoder;

    @Value("${campuspulse.admin.username}")
    private String adminUsername;

    @Value("${campuspulse.admin.password}")
    private String adminPassword;

    @Value("${campuspulse.seed-demo-data:false}")
    private boolean seedDemoData;

    @Value("${campuspulse.demo-student-password}")
    private String demoStudentPassword;

    public DataInitializer(UserRepository users, StudentRepository students, CompanyRepository companies,
                           PlacementDriveRepository drives, JobApplicationRepository applications, PasswordEncoder encoder) {
        this.users = users;
        this.students = students;
        this.companies = companies;
        this.drives = drives;
        this.applications = applications;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        createAdminIfMissing();
        if (seedDemoData && students.count() == 0 && companies.count() == 0) {
            seedDemo();
        }
    }

    private void createAdminIfMissing() {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        AppUser admin = new AppUser();
        admin.setUsername(adminUsername);
        admin.setPasswordHash(encoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setDisplayName("Placement Cell Admin");
        users.save(admin);
        log.warn("Created admin account '{}'. Change its password after the first login if this is not a local demo.", adminUsername);
    }

    private void seedDemo() {
        log.info("Seeding demo data (students, companies, drives, applications)...");
        String hash = encoder.encode(demoStudentPassword);

        Student aarav = student(hash, "CP2025001", "Aarav Sharma", "aarav.sharma@example.com", "9876500001", "CSE", 8.9, 0, "Java, Spring Boot, SQL, React", 2025);
        Student diya = student(hash, "CP2025002", "Diya Verma", "diya.verma@example.com", "9876500002", "IT", 8.2, 0, "Python, SQL, Data Analysis", 2025);
        Student rohan = student(hash, "CP2025003", "Rohan Gupta", "rohan.gupta@example.com", "9876500003", "ECE", 7.4, 1, "C, Embedded Systems, Verilog", 2025);
        Student isha = student(hash, "CP2025004", "Isha Jain", "isha.jain@example.com", "9876500004", "CSE", 6.4, 2, "Java, HTML, CSS", 2025);
        Student kabir = student(hash, "CP2025005", "Kabir Singh", "kabir.singh@example.com", "9876500005", "ME", 7.8, 0, "AutoCAD, SolidWorks", 2025);
        Student meera = student(hash, "CP2025006", "Meera Nair", "meera.nair@example.com", "9876500006", "IT", 9.2, 0, "Java, Spring Boot, MySQL, Docker", 2025);
        Student nikhil = student(hash, "CP2025007", "Nikhil Rao", "nikhil.rao@example.com", "9876500007", "EEE", 7.1, 0, "MATLAB, PLC", 2025);
        Student sara = student(hash, "CP2025008", "Sara Khan", "sara.khan@example.com", "9876500008", "CSE", 8.0, 1, "JavaScript, Node.js, MongoDB", 2025);
        Student tanvi = student(hash, "CP2025009", "Tanvi Joshi", "tanvi.joshi@example.com", "9876500009", "CSE", 8.5, 0, "Java, DSA, SQL", 2026);
        Student yash = student(hash, "CP2025010", "Yash Patel", "yash.patel@example.com", "9876500010", "IT", 6.9, 0, "PHP, MySQL, JavaScript", 2025);

        Company tcs = company("Tata Consultancy Services", "https://www.tcs.com", "Global IT services and consulting company hiring at scale through campus drives.", "IT Services");
        Company infosys = company("Infosys", "https://www.infosys.com", "Digital services and consulting with large fresher hiring programs.", "IT Services");
        Company zoho = company("Zoho Corporation", "https://www.zoho.com", "Product company building business software used worldwide.", "Software Product");
        Company wipro = company("Wipro", "https://www.wipro.com", "Technology services with campus hiring across engineering branches.", "IT Services");
        Company bosch = company("Bosch Global Software Technologies", "https://www.bosch.in", "Engineering and embedded software for mobility and industry.", "Engineering");
        Company accenture = company("Accenture", "https://www.accenture.com", "Consulting, technology and operations services.", "Consulting");

        LocalDate today = LocalDate.now();
        PlacementDrive tcsNinja = drive(tcs, "Ninja Developer", 6.0, "ALL", 1, 3.36, "Entry level developer role. Training provided in Java and web technologies.", today.plusDays(20), "Java, SQL", null);
        PlacementDrive tcsDigital = drive(tcs, "Digital Developer", 7.5, "CSE,IT,ECE", 0, 7.0, "Digital track for strong coders working on cloud and enterprise apps.", today.plusDays(14), "Java, Spring Boot, SQL", null);
        PlacementDrive infosysSe = drive(infosys, "Systems Engineer", 6.5, "ALL", 1, 3.6, "Systems engineer role across Infosys delivery units.", today.plusDays(10), "SQL", 2025);
        PlacementDrive zohoDev = drive(zoho, "Member Technical Staff", 8.0, "CSE,IT", 0, 9.0, "Build core product features. Strong DSA and Java or JavaScript required.", today.plusDays(7), "Java, DSA", 2025);
        PlacementDrive wiproElite = drive(wipro, "Project Engineer", 6.0, "ALL", 2, 3.5, "Project engineer role in Wipro Turbo and Elite programs.", today.plusDays(5), null, null);
        PlacementDrive boschEmb = drive(bosch, "Embedded Software Engineer", 7.0, "ECE,EEE,CSE", 0, 6.5, "Embedded software for automotive systems.", today.plusDays(25), "C, Embedded Systems", 2025);
        PlacementDrive accAsa = drive(accenture, "Associate Software Engineer", 6.0, "ALL", 1, 4.6, "Associate role in application development and testing.", today.minusDays(3), "SQL", null);
        PlacementDrive infosysSp = drive(infosys, "Specialist Programmer", 8.5, "CSE,IT", 0, 9.5, "High compensation track for top coders.", today.plusDays(30), "Java, DSA", null);

        application(aarav, zohoDev, ApplicationStatus.SHORTLISTED, "Cleared online test. Interview on campus.");
        application(aarav, tcsDigital, ApplicationStatus.SELECTED, "Offer released.");
        application(meera, zohoDev, ApplicationStatus.SELECTED, "Excellent technical round.");
        application(meera, infosysSp, ApplicationStatus.APPLIED, null);
        application(diya, tcsDigital, ApplicationStatus.UNDER_REVIEW, null);
        application(diya, infosysSe, ApplicationStatus.APPLIED, null);
        application(rohan, boschEmb, ApplicationStatus.APPLIED, null);
        application(kabir, wiproElite, ApplicationStatus.REJECTED, "Aptitude cut-off not met.");
        application(sara, tcsNinja, ApplicationStatus.UNDER_REVIEW, null);
        application(nikhil, wiproElite, ApplicationStatus.SHORTLISTED, "Technical interview scheduled.");
        application(yash, tcsNinja, ApplicationStatus.APPLIED, null);
        application(isha, wiproElite, ApplicationStatus.APPLIED, null);
        application(aarav, accAsa, ApplicationStatus.REJECTED, "Drive closed with other selections.");

        log.info("Demo data ready. Demo students log in with their Student ID (for example CP2025001).");
    }

    private Student student(String hash, String code, String name, String email, String phone, String branch,
                            double cgpa, int backlogs, String skills, int year) {
        Student s = new Student();
        s.setStudentCode(code);
        s.setName(name);
        s.setEmail(email);
        s.setPhone(phone);
        s.setBranch(branch);
        s.setCgpa(cgpa);
        s.setBacklogs(backlogs);
        s.setSkills(skills);
        s.setGraduationYear(year);
        students.save(s);

        AppUser account = new AppUser();
        account.setUsername(code);
        account.setPasswordHash(hash);
        account.setRole(Role.STUDENT);
        account.setDisplayName(name);
        account.setStudent(s);
        users.save(account);
        return s;
    }

    private Company company(String name, String website, String description, String industry) {
        Company c = new Company();
        c.setName(name);
        c.setWebsite(website);
        c.setDescription(description);
        c.setIndustry(industry);
        return companies.save(c);
    }

    private PlacementDrive drive(Company company, String role, double minCgpa, String branches, int maxBacklogs,
                                 double packageLpa, String description, LocalDate deadline, String skills, Integer year) {
        PlacementDrive d = new PlacementDrive();
        d.setCompany(company);
        d.setJobRole(role);
        d.setMinCgpa(minCgpa);
        d.setEligibleBranches(branches);
        d.setMaxBacklogs(maxBacklogs);
        d.setPackageLpa(packageLpa);
        d.setDescription(description);
        d.setDeadline(deadline);
        d.setRequiredSkills(skills);
        d.setGraduationYear(year);
        return drives.save(d);
    }

    private void application(Student student, PlacementDrive drive, ApplicationStatus status, String notes) {
        JobApplication a = new JobApplication();
        a.setStudent(student);
        a.setDrive(drive);
        a.setStatus(status);
        a.setAdminNotes(notes);
        applications.save(a);
    }
}

package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.dto.ApplicationDtos;
import com.campuspulse.campuspulse.dto.CompanyDtos;
import com.campuspulse.campuspulse.dto.DriveDtos;
import com.campuspulse.campuspulse.dto.StudentDtos;
import com.campuspulse.campuspulse.entity.Company;
import com.campuspulse.campuspulse.entity.JobApplication;
import com.campuspulse.campuspulse.entity.PlacementDrive;
import com.campuspulse.campuspulse.entity.Student;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DtoMapper {

    public StudentDtos.Response student(Student s, boolean placed) {
        return new StudentDtos.Response(s.getId(), s.getStudentCode(), s.getName(), s.getEmail(), s.getPhone(),
                s.getBranch(), s.getCgpa(), s.getBacklogs(), s.getSkills(), s.getGraduationYear(), placed, s.getCreatedAt());
    }

    public CompanyDtos.Response company(Company c, long driveCount) {
        return new CompanyDtos.Response(c.getId(), c.getName(), c.getWebsite(), c.getDescription(), c.getIndustry(), driveCount);
    }

    public DriveDtos.Response drive(PlacementDrive d, long applicationCount) {
        boolean open = !d.getDeadline().isBefore(LocalDate.now());
        return new DriveDtos.Response(d.getId(), d.getCompany().getId(), d.getCompany().getName(), d.getJobRole(),
                d.getMinCgpa(), d.getEligibleBranches(), d.getMaxBacklogs(), d.getPackageLpa(), d.getDescription(),
                d.getDeadline(), d.getRequiredSkills(), d.getGraduationYear(), open, applicationCount);
    }

    public ApplicationDtos.Response application(JobApplication a) {
        Student s = a.getStudent();
        PlacementDrive d = a.getDrive();
        return new ApplicationDtos.Response(a.getId(), s.getId(), s.getStudentCode(), s.getName(), s.getBranch(), s.getCgpa(),
                d.getId(), d.getCompany().getName(), d.getJobRole(), d.getPackageLpa(), a.getStatus(), a.getAdminNotes(),
                a.getAppliedAt(), a.getUpdatedAt());
    }
}

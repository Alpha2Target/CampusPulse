package com.campuspulse.campuspulse.service;

import com.campuspulse.campuspulse.entity.PlacementDrive;
import com.campuspulse.campuspulse.entity.Student;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The eligibility engine. Pure business logic: it looks only at the student and drive records passed in
 * (loaded from the database by the callers) and returns a verdict with every reason for ineligibility.
 */
@Service
public class EligibilityService {

    public record Result(boolean eligible, List<String> reasons) {
    }

    public Result check(Student student, PlacementDrive drive) {
        return check(student, drive, LocalDate.now());
    }

    public Result check(Student student, PlacementDrive drive, LocalDate today) {
        List<String> reasons = new ArrayList<>();

        if (drive.getDeadline().isBefore(today)) {
            reasons.add("Application deadline passed on " + drive.getDeadline());
        }
        if (student.getCgpa() < drive.getMinCgpa()) {
            reasons.add(String.format(Locale.ROOT, "CGPA %.2f is below the minimum of %.2f", student.getCgpa(), drive.getMinCgpa()));
        }
        if (student.getBacklogs() > drive.getMaxBacklogs()) {
            reasons.add("You have " + student.getBacklogs() + " backlog(s); this drive allows at most " + drive.getMaxBacklogs());
        }
        if (!branchAllowed(drive.getEligibleBranches(), student.getBranch())) {
            reasons.add("Branch " + student.getBranch() + " is not eligible (eligible branches: " + drive.getEligibleBranches() + ")");
        }
        if (drive.getGraduationYear() != null && drive.getGraduationYear() != student.getGraduationYear()) {
            reasons.add("Only the " + drive.getGraduationYear() + " batch may apply (your batch: " + student.getGraduationYear() + ")");
        }
        return new Result(reasons.isEmpty(), List.copyOf(reasons));
    }

    public boolean branchAllowed(String eligibleBranches, String branch) {
        List<String> allowed = TextUtil.tokens(eligibleBranches);
        if (allowed.isEmpty()) {
            return true;
        }
        for (String item : allowed) {
            if (item.equalsIgnoreCase("ALL") || item.equalsIgnoreCase(branch == null ? "" : branch.trim())) {
                return true;
            }
        }
        return false;
    }

    /** Share of the drive's required skills that the student lists, or null when the drive has none. Informational only. */
    public Integer skillMatchPercent(Student student, PlacementDrive drive) {
        List<String> required = TextUtil.tokens(drive.getRequiredSkills());
        if (required.isEmpty()) {
            return null;
        }
        Set<String> owned = new HashSet<>();
        for (String skill : TextUtil.tokens(student.getSkills())) {
            owned.add(skill.toLowerCase(Locale.ROOT));
        }
        int matched = 0;
        for (String skill : required) {
            if (owned.contains(skill.toLowerCase(Locale.ROOT))) {
                matched++;
            }
        }
        return (int) Math.round(matched * 100.0 / required.size());
    }
}

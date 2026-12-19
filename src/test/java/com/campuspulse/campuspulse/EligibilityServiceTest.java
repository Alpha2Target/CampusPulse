package com.campuspulse.campuspulse;

import com.campuspulse.campuspulse.entity.PlacementDrive;
import com.campuspulse.campuspulse.entity.Student;
import com.campuspulse.campuspulse.service.EligibilityService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EligibilityServiceTest {

    private final EligibilityService service = new EligibilityService();
    private final LocalDate today = LocalDate.of(2026, 12, 19);

    private Student student(String branch, double cgpa, int backlogs, int year, String skills) {
        Student s = new Student();
        s.setBranch(branch);
        s.setCgpa(cgpa);
        s.setBacklogs(backlogs);
        s.setGraduationYear(year);
        s.setSkills(skills);
        return s;
    }

    private PlacementDrive drive(double minCgpa, String branches, int maxBacklogs, LocalDate deadline, Integer year, String skills) {
        PlacementDrive d = new PlacementDrive();
        d.setMinCgpa(minCgpa);
        d.setEligibleBranches(branches);
        d.setMaxBacklogs(maxBacklogs);
        d.setDeadline(deadline);
        d.setGraduationYear(year);
        d.setRequiredSkills(skills);
        return d;
    }

    @Test
    void studentMeetingAllCriteriaIsEligible() {
        var result = service.check(student("CSE", 8.0, 0, 2027, null), drive(7.0, "CSE,IT", 0, today.plusDays(5), null, null), today);
        assertTrue(result.eligible());
        assertTrue(result.reasons().isEmpty());
    }

    @Test
    void lowCgpaIsRejectedWithExactReason() {
        var result = service.check(student("CSE", 6.5, 0, 2027, null), drive(7.0, "ALL", 0, today.plusDays(5), null, null), today);
        assertFalse(result.eligible());
        assertEquals(1, result.reasons().size());
        assertTrue(result.reasons().get(0).contains("6.50"));
        assertTrue(result.reasons().get(0).contains("7.00"));
    }

    @Test
    void tooManyBacklogsIsRejected() {
        var result = service.check(student("CSE", 9.0, 3, 2027, null), drive(7.0, "ALL", 1, today.plusDays(5), null, null), today);
        assertFalse(result.eligible());
        assertTrue(result.reasons().get(0).contains("3 backlog"));
    }

    @Test
    void backlogsEqualToLimitAreAllowed() {
        var result = service.check(student("CSE", 9.0, 1, 2027, null), drive(7.0, "ALL", 1, today.plusDays(5), null, null), today);
        assertTrue(result.eligible());
    }

    @Test
    void branchOutsideListIsRejectedAndMatchingIsCaseInsensitive() {
        var d = drive(6.0, "CSE,IT", 0, today.plusDays(5), null, null);
        assertFalse(service.check(student("ME", 8.0, 0, 2027, null), d, today).eligible());
        assertTrue(service.check(student("it", 8.0, 0, 2027, null), d, today).eligible());
    }

    @Test
    void allBranchesKeywordAllowsEveryone() {
        var d = drive(6.0, "ALL", 0, today.plusDays(5), null, null);
        assertTrue(service.check(student("CIVIL", 8.0, 0, 2027, null), d, today).eligible());
    }

    @Test
    void expiredDeadlineIsRejectedButDeadlineDayItselfIsOpen() {
        assertFalse(service.check(student("CSE", 8.0, 0, 2027, null), drive(6.0, "ALL", 0, today.minusDays(1), null, null), today).eligible());
        assertTrue(service.check(student("CSE", 8.0, 0, 2027, null), drive(6.0, "ALL", 0, today, null, null), today).eligible());
    }

    @Test
    void graduationYearMismatchIsRejected() {
        var result = service.check(student("CSE", 8.0, 0, 2026, null), drive(6.0, "ALL", 0, today.plusDays(5), 2027, null), today);
        assertFalse(result.eligible());
        assertTrue(result.reasons().get(0).contains("2027"));
    }

    @Test
    void allFailingReasonsAreReportedTogether() {
        var result = service.check(student("ME", 5.0, 4, 2026, null), drive(7.0, "CSE", 0, today.minusDays(2), 2027, null), today);
        assertFalse(result.eligible());
        assertEquals(5, result.reasons().size());
    }

    @Test
    void skillMatchIsPercentageOfRequiredSkills() {
        var s = student("CSE", 8.0, 0, 2027, "java, SQL");
        assertEquals(67, service.skillMatchPercent(s, drive(6.0, "ALL", 0, today, null, "Java, SQL, Docker")));
        assertEquals(100, service.skillMatchPercent(s, drive(6.0, "ALL", 0, today, null, "JAVA")));
        assertNull(service.skillMatchPercent(s, drive(6.0, "ALL", 0, today, null, null)));
    }
}

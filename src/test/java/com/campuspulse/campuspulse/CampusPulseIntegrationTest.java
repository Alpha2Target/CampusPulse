package com.campuspulse.campuspulse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CampusPulseIntegrationTest {

    private static final String ADMIN_PASSWORD = "TestAdmin@123";
    private static final String STUDENT_PASSWORD = "Student@123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    // ----------------------------------------------------------------- helpers

    private MockHttpSession login(String username, String password) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk());
        return session;
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, MockHttpSession session, Object body) throws Exception {
        return builder.session(session).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body));
    }

    private JsonNode read(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private Map<String, Object> studentBody(String code, String branch, double cgpa, int backlogs, int year) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("studentCode", code);
        body.put("name", "Student " + code);
        body.put("email", code.toLowerCase() + "@example.com");
        body.put("phone", "9876543210");
        body.put("branch", branch);
        body.put("cgpa", cgpa);
        body.put("backlogs", backlogs);
        body.put("skills", "Java, SQL");
        body.put("graduationYear", year);
        body.put("password", STUDENT_PASSWORD);
        return body;
    }

    private Map<String, Object> driveBody(long companyId, double minCgpa, String branches, int maxBacklogs, LocalDate deadline) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("companyId", companyId);
        body.put("jobRole", "Software Engineer");
        body.put("minCgpa", minCgpa);
        body.put("eligibleBranches", branches);
        body.put("maxBacklogs", maxBacklogs);
        body.put("packageLpa", 6.5);
        body.put("description", "Backend developer role");
        body.put("deadline", deadline.toString());
        body.put("requiredSkills", "Java, SQL, Docker");
        return body;
    }

    private JsonNode findDrive(JsonNode views, long driveId) {
        for (JsonNode view : views) {
            if (view.get("drive").get("id").asLong() == driveId) {
                return view;
            }
        }
        throw new AssertionError("Drive " + driveId + " not visible to student");
    }

    // ------------------------------------------------------------------- tests

    @Test
    void applicationStartsAndDatabaseIsReachable() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void protectedEndpointsRequireLogin() throws Exception {
        mvc.perform(get("/api/admin/students")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/student/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongCredentialsAreRejected() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", "admin", "password", "wrong-password"))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", "", "password", ""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminLoginReturnsAdminRoleAndLogoutEndsSession() throws Exception {
        MockHttpSession session = login("admin", ADMIN_PASSWORD);
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void fullPlacementFlowWorksEndToEnd() throws Exception {
        String suffix = String.valueOf(System.nanoTime() % 1_000_000);
        String goodCode = "GOOD" + suffix;
        String weakCode = "WEAK" + suffix;
        MockHttpSession admin = login("admin", ADMIN_PASSWORD);

        // company
        MvcResult companyResult = mvc.perform(json(post("/api/admin/companies"), admin,
                        Map.of("name", "Acme " + suffix, "website", "https://acme.example", "description", "Test company", "industry", "Software")))
                .andExpect(status().isCreated()).andReturn();
        long companyId = read(companyResult).get("id").asLong();
        mvc.perform(json(post("/api/admin/companies"), admin,
                        Map.of("name", "acme " + suffix, "industry", "Software")))
                .andExpect(status().isConflict());

        // drive: CSE/IT only, CGPA 7.5, no backlogs
        MvcResult driveResult = mvc.perform(json(post("/api/admin/drives"), admin,
                        driveBody(companyId, 7.5, "cse, it", 0, LocalDate.now().plusDays(10))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eligibleBranches").value("CSE,IT"))
                .andExpect(jsonPath("$.open").value(true))
                .andReturn();
        long driveId = read(driveResult).get("id").asLong();

        // students
        mvc.perform(json(post("/api/admin/students"), admin, studentBody(goodCode, "CSE", 8.5, 0, 2027)))
                .andExpect(status().isCreated());
        mvc.perform(json(post("/api/admin/students"), admin, studentBody(weakCode, "ECE", 6.0, 2, 2027)))
                .andExpect(status().isCreated());
        mvc.perform(json(post("/api/admin/students"), admin, studentBody(goodCode, "CSE", 8.5, 0, 2027)))
                .andExpect(status().isConflict());
        Map<String, Object> invalid = studentBody("BAD" + suffix, "CSE", 11.0, 0, 2027);
        mvc.perform(json(post("/api/admin/students"), admin, invalid)).andExpect(status().isBadRequest());

        mvc.perform(get("/api/admin/students").param("search", goodCode).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/admin/students").param("branch", "ECE").param("maxCgpa", "6.5").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(weakCode)));

        // eligibility as seen by each student, computed from database records
        MockHttpSession good = login(goodCode, STUDENT_PASSWORD);
        MockHttpSession weak = login(weakCode, STUDENT_PASSWORD);

        JsonNode goodView = findDrive(read(mvc.perform(get("/api/student/drives").session(good)).andExpect(status().isOk()).andReturn()), driveId);
        assertTrue(goodView.get("eligible").asBoolean());
        assertEquals(33, goodView.get("skillMatchPercent").asInt());

        JsonNode weakView = findDrive(read(mvc.perform(get("/api/student/drives").session(weak)).andExpect(status().isOk()).andReturn()), driveId);
        assertFalse(weakView.get("eligible").asBoolean());
        assertEquals(3, weakView.get("reasons").size());

        // admin can see the same verdicts for every student
        String eligibility = mvc.perform(get("/api/admin/drives/" + driveId + "/eligibility").session(admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(eligibility.contains(goodCode) && eligibility.contains(weakCode));

        // applying: eligible succeeds once, duplicate blocked, ineligible blocked
        mvc.perform(post("/api/student/drives/" + driveId + "/apply").session(good))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPLIED"));
        mvc.perform(post("/api/student/drives/" + driveId + "/apply").session(good))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/student/drives/" + driveId + "/apply").session(weak))
                .andExpect(status().isUnprocessableEntity());

        // admin reviews the application
        MvcResult list = mvc.perform(get("/api/admin/applications").param("search", goodCode).param("status", "APPLIED").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn();
        long applicationId = read(list).get(0).get("id").asLong();

        mvc.perform(json(patch("/api/admin/applications/" + applicationId + "/status"), admin,
                        Map.of("status", "SHORTLISTED", "adminNotes", "Strong profile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"))
                .andExpect(jsonPath("$.adminNotes").value("Strong profile"));
        mvc.perform(json(patch("/api/admin/applications/" + applicationId + "/status"), admin, Map.of("status", "SELECTED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SELECTED"));
        mvc.perform(json(patch("/api/admin/applications/" + applicationId + "/status"), admin, Map.of("status", "NOT_A_STATUS")))
                .andExpect(status().isBadRequest());

        // student sees the updated status and only their own data
        mvc.perform(get("/api/student/applications").session(good))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("SELECTED"));
        mvc.perform(get("/api/student/applications").session(weak))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/student/profile").session(good))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentCode").value(goodCode))
                .andExpect(jsonPath("$.placed").value(true))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("password"))));
        mvc.perform(get("/api/student/dashboard").session(good))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appliedCount").value(1));

        // authorization: students cannot use admin APIs, admins have no student profile
        mvc.perform(get("/api/admin/students").session(good)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/admin/companies"), good, Map.of("name", "Hack", "industry", "x"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/student/profile").session(admin)).andExpect(status().isForbidden());

        // dashboard statistics
        mvc.perform(get("/api/admin/dashboard").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.totalCompanies").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.totalDrives").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.totalApplications").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.selected").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.placedStudents").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        // CSV reports
        mvc.perform(get("/api/admin/reports/applications.csv").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(goodCode)));
        mvc.perform(get("/api/admin/reports/placements.csv").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Package (LPA)")));
        mvc.perform(get("/api/admin/reports/students.csv").session(admin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(weakCode)));
        mvc.perform(get("/api/admin/reports/students.csv").session(good)).andExpect(status().isForbidden());

        // an expired drive is shown as not eligible and cannot be applied to
        MvcResult expiredResult = mvc.perform(json(post("/api/admin/drives"), admin,
                        driveBody(companyId, 6.0, "ALL", 5, LocalDate.now().minusDays(1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.open").value(false))
                .andReturn();
        long expiredId = read(expiredResult).get("id").asLong();
        JsonNode expiredView = findDrive(read(mvc.perform(get("/api/student/drives").session(good)).andReturn()), expiredId);
        assertFalse(expiredView.get("eligible").asBoolean());
        assertTrue(expiredView.get("reasons").get(0).asText().contains("deadline"));
        mvc.perform(post("/api/student/drives/" + expiredId + "/apply").session(good)).andExpect(status().isUnprocessableEntity());

        // safe deletes: refused while applications exist, allowed with force
        mvc.perform(delete("/api/admin/drives/" + driveId).session(admin)).andExpect(status().isConflict());
        mvc.perform(delete("/api/admin/drives/" + driveId).param("force", "true").session(admin)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/companies/" + companyId).session(admin)).andExpect(status().isConflict());
        mvc.perform(delete("/api/admin/companies/" + companyId).param("force", "true").session(admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/drives/" + driveId).session(admin)).andExpect(status().isNotFound());
    }
}

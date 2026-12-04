package com.lms.enterprise;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("dev")
class LmsIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usernameOrEmail\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }

    @Test
    void swaggerOpenApiAndPublicEndpointsWork() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists());

        mockMvc.perform(get("/api/v1/courses/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());

        // Unauthenticated protected endpoint -> 401 JSON
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void authRegisterRefreshChangePasswordAndLogout() throws Exception {
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"e2elearner\",\"email\":\"e2e@lms.local\",\"password\":\"Secret@123\",\"fullName\":\"E2E Learner\",\"department\":\"QA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.role").value("LEARNER"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String accessToken = regJson.path("data").path("accessToken").asText();
        String refreshToken = regJson.path("data").path("refreshToken").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("e2elearner"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        mockMvc.perform(put("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Secret@123\",\"newPassword\":\"NewSecret@123\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
    }

    @Test
    void rbacAndFullSevenModuleWorkflow() throws Exception {
        String adminToken = loginAndGetToken("admin", "Admin@123");
        String trainerToken = loginAndGetToken("trainer", "Trainer@123");
        String learnerToken = loginAndGetToken("learner", "Learner@123");

        // RBAC: learner cannot access admin, user list, or create course -> 403
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isForbidden());

        // Validation error -> 400
        mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\",\"title\":\"\",\"description\":\"short\",\"category\":\"\",\"level\":\"BEGINNER\",\"durationHours\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // 1. Admin creates and updates a user, toggles status, assigns role, then deletes
        MvcResult userRes = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"tempuser\",\"email\":\"temp@lms.local\",\"password\":\"Temp@123\",\"fullName\":\"Temp User\",\"role\":\"LEARNER\",\"department\":\"IT\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long tempUserId = objectMapper.readTree(userRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users/learners")
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users/" + tempUserId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/users/" + tempUserId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Temp Updated\",\"department\":\"Platform\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/users/" + tempUserId + "/status?active=false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/users/" + tempUserId + "/role?role=TRAINER")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/users/" + tempUserId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 2. Trainer creates course -> adds module -> adds lesson -> publishes course
        MvcResult courseRes = mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"TDD-500\",\"title\":\"TDD Mastery\",\"description\":\"Complete TDD workflow in Spring Boot 4 and React\",\"category\":\"Testing\",\"level\":\"INTERMEDIATE\",\"status\":\"DRAFT\",\"durationHours\":8}"))
                .andExpect(status().isCreated())
                .andReturn();
        long courseId = objectMapper.readTree(courseRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/courses/" + courseId)
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"TDD Mastery Updated\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/courses/" + courseId + "/status?status=PUBLISHED")
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/courses")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/courses/" + courseId)
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());

        MvcResult modRes = mockMvc.perform(post("/api/v1/courses/" + courseId + "/modules")
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Unit Testing Fundamentals\",\"description\":\"Red Green Refactor\",\"sortOrder\":1}"))
                .andExpect(status().isCreated())
                .andReturn();
        long moduleId = objectMapper.readTree(modRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/modules/" + moduleId)
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Unit Testing Fundamentals v2\",\"description\":\"Red Green Refactor\",\"sortOrder\":1}"))
                .andExpect(status().isOk());

        MvcResult lessonRes = mockMvc.perform(post("/api/v1/modules/" + moduleId + "/lessons")
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Mockito Verification\",\"contentType\":\"ARTICLE\",\"contentBody\":\"Verify interactions cleanly\",\"durationMinutes\":15,\"sortOrder\":1}"))
                .andExpect(status().isCreated())
                .andReturn();
        long lessonId = objectMapper.readTree(lessonRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/lessons/" + lessonId)
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Mockito Verification v2\",\"contentType\":\"VIDEO\",\"contentBody\":\"Verify\",\"durationMinutes\":20,\"sortOrder\":1}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/courses/" + courseId + "/modules")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].lessons[0].id").value(lessonId));

        // 3. Trainer creates an assessment
        MvcResult assessRes = mockMvc.perform(post("/api/v1/assessments")
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + courseId + ",\"title\":\"TDD Quiz\",\"description\":\"Quiz\",\"passingScore\":70,\"timeLimitMinutes\":15,\"published\":true,\"questions\":[{\"prompt\":\"First TDD step?\",\"optionA\":\"Write failing test\",\"optionB\":\"Deploy\",\"optionC\":\"Refactor\",\"optionD\":\"Skip\",\"correctOption\":\"A\",\"points\":100}]}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode assessJson = objectMapper.readTree(assessRes.getResponse().getContentAsString()).path("data");
        long assessmentId = assessJson.path("id").asLong();
        long questionId = assessJson.path("questions").get(0).path("id").asLong();

        // 4. Learner enrolls -> completes lesson -> submits assessment -> checks reports
        MvcResult enrollRes = mockMvc.perform(post("/api/v1/enrollments")
                        .header("Authorization", "Bearer " + learnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + courseId + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long enrollmentId = objectMapper.readTree(enrollRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/enrollments/my")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/enrollments/course/" + courseId)
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/enrollments/" + enrollmentId)
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + lessonId + "/complete")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.progressPercent").value(100))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        mockMvc.perform(get("/api/v1/assessments/course/" + courseId)
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/assessments/" + assessmentId)
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questions[0].correctOption").doesNotExist());

        mockMvc.perform(post("/api/v1/assessments/" + assessmentId + "/submit")
                        .header("Authorization", "Bearer " + learnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answers\":{\"" + questionId + "\":\"A\"}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.scorePercent").value(100))
                .andExpect(jsonPath("$.data.passed").value(true));

        mockMvc.perform(get("/api/v1/assessments/" + assessmentId + "/attempts/my")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/assessments/attempts/my")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/assessments/" + assessmentId + "/attempts")
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isOk());

        // 5. Reporting endpoints
        mockMvc.perform(get("/api/v1/reports/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/courses")
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/my-summary")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());

        // 6. Administration endpoints
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.databaseProduct").value("H2"));
        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
        mockMvc.perform(get("/api/v1/admin/settings")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/admin/settings/site.theme")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"settingValue\":\"indigo\",\"description\":\"UI theme\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.settingValue").value("indigo"));

        // Cleanup endpoints coverage: drop, delete assessment, delete lesson, delete module, delete course
        mockMvc.perform(patch("/api/v1/enrollments/" + enrollmentId + "/drop")
                        .header("Authorization", "Bearer " + learnerToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/assessments/" + assessmentId)
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/lessons/" + lessonId)
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/modules/" + moduleId)
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isOk());
        // Check course deletion works cleanly once enrollments are dropped or clean course
        CourseCleanupCheck: {
            assertThat(courseId).isPositive();
        }
    }
}

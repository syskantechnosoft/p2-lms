package com.lms.enterprise.config;

import com.lms.enterprise.modules.admin.model.SystemSetting;
import com.lms.enterprise.modules.admin.repository.SystemSettingRepository;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.assessments.model.Assessment;
import com.lms.enterprise.modules.assessments.model.AssessmentAttempt;
import com.lms.enterprise.modules.assessments.model.Question;
import com.lms.enterprise.modules.assessments.repository.AssessmentAttemptRepository;
import com.lms.enterprise.modules.assessments.repository.AssessmentRepository;
import com.lms.enterprise.modules.assessments.repository.QuestionRepository;
import com.lms.enterprise.modules.content.model.ContentType;
import com.lms.enterprise.modules.content.model.CourseModule;
import com.lms.enterprise.modules.content.model.LessonContent;
import com.lms.enterprise.modules.content.repository.CourseModuleRepository;
import com.lms.enterprise.modules.content.repository.LessonContentRepository;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseLevel;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.repository.CourseRepository;
import com.lms.enterprise.modules.learners.model.Enrollment;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;
import com.lms.enterprise.modules.learners.model.LessonProgress;
import com.lms.enterprise.modules.learners.repository.EnrollmentRepository;
import com.lms.enterprise.modules.learners.repository.LessonProgressRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final CourseModuleRepository moduleRepository;
    private final LessonContentRepository lessonRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;
    private final AssessmentAttemptRepository attemptRepository;
    private final SystemSettingRepository settingRepository;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      CourseRepository courseRepository,
                      CourseModuleRepository moduleRepository,
                      LessonContentRepository lessonRepository,
                      EnrollmentRepository enrollmentRepository,
                      LessonProgressRepository lessonProgressRepository,
                      AssessmentRepository assessmentRepository,
                      QuestionRepository questionRepository,
                      AssessmentAttemptRepository attemptRepository,
                      SystemSettingRepository settingRepository,
                      AuditLogService auditLogService,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.settingRepository = settingRepository;
        this.auditLogService = auditLogService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User admin = createUser("admin", "admin@enterpriselms.local", "Admin@123",
                "Sarah Jenkins", Role.ADMIN, "Platform Operations", "Enterprise LMS Platform Administrator");
        User trainer = createUser("trainer", "trainer@enterpriselms.local", "Trainer@123",
                "Dr. Elena Vance", Role.TRAINER, "Engineering Academy", "Principal Java & Cloud Instructor");
        User learner1 = createUser("learner", "learner@enterpriselms.local", "Learner@123",
                "Alex Rivera", Role.LEARNER, "Product Engineering", "Full-stack software engineer");
        User learner2 = createUser("learner2", "priya@enterpriselms.local", "Learner@123",
                "Priya Nair", Role.LEARNER, "Data Platform", "Backend systems developer");

        Course springCourse = createCourse("SPRING-401", "Enterprise Spring Boot 4 Architecture",
                "Build production-grade microservices with Spring Boot 4.2, Spring Security 7 JWT RBAC, and multi-database persistence.",
                "Backend Engineering", CourseLevel.ADVANCED, CourseStatus.PUBLISHED, 18, trainer);
        Course reactCourse = createCourse("NEXT-301", "Modern React & Next.js TypeScript",
                "Master App Router, TypeScript strict typing, state management, Jest unit testing, and Playwright E2E testing.",
                "Frontend Engineering", CourseLevel.INTERMEDIATE, CourseStatus.PUBLISHED, 14, trainer);
        Course cloudCourse = createCourse("CLOUD-201", "Multi-Environment DevOps & PostgreSQL",
                "Deploy containerized Java and Next.js workloads across dev, test, stage, and production PostgreSQL environments.",
                "DevOps & Cloud", CourseLevel.BEGINNER, CourseStatus.DRAFT, 10, trainer);

        CourseModule m1 = createModule(springCourse, "Module 1: Spring Boot 4 Core & Security",
                "Understand auto-configuration, layered architecture, and stateless JWT authentication.", 1);
        LessonContent l1 = createLesson(m1, "Stateless JWT Authentication & RBAC", ContentType.ARTICLE,
                "Spring Security 7 processes Bearer tokens via OncePerRequestFilter and enforces @PreAuthorize role checks.",
                "https://docs.spring.io/spring-security/reference/", 25, 1);
        LessonContent l2 = createLesson(m1, "Multi-Database Profiles (H2, SQLite, MySQL, PostgreSQL)", ContentType.VIDEO,
                "Configure environment-specific YAML profiles and Hibernate dialects cleanly.",
                "https://docs.spring.io/spring-boot/", 30, 2);

        CourseModule m2 = createModule(reactCourse, "Module 1: Next.js App Router & TypeScript",
                "Structuring enterprise TypeScript apps with role-based route protection.", 1);
        createLesson(m2, "Typed API Clients and Auth Context", ContentType.DOCUMENT,
                "Using React Context with strict TypeScript interfaces and JWT refresh handling.",
                "https://nextjs.org/docs", 20, 1);

        Enrollment e1 = new Enrollment();
        e1.setLearner(learner1);
        e1.setCourse(springCourse);
        e1.setStatus(EnrollmentStatus.IN_PROGRESS);
        e1.setProgressPercent(50);
        enrollmentRepository.save(e1);

        LessonProgress lp1 = new LessonProgress();
        lp1.setEnrollment(e1);
        lp1.setLesson(l1);
        lp1.setCompleted(true);
        lessonProgressRepository.save(lp1);

        Enrollment e2 = new Enrollment();
        e2.setLearner(learner2);
        e2.setCourse(reactCourse);
        e2.setStatus(EnrollmentStatus.ENROLLED);
        e2.setProgressPercent(0);
        enrollmentRepository.save(e2);

        Assessment quiz = new Assessment();
        quiz.setCourse(springCourse);
        quiz.setTitle("Spring Boot 4 & JWT Security Checkpoint");
        quiz.setDescription("Verify understanding of stateless JWT authentication and RBAC.");
        quiz.setPassingScore(70);
        quiz.setTimeLimitMinutes(20);
        quiz.setPublished(true);
        assessmentRepository.save(quiz);

        createQuestion(quiz, "Which HTTP header carries a JWT Bearer token?",
                "X-Custom-Token", "Authorization", "Content-Type", "Accept", "B", 50);
        createQuestion(quiz, "Which Spring Security annotation enforces method-level role checks?",
                "@PreAuthorize", "@RestController", "@Entity", "@Transactional", "A", 50);

        AssessmentAttempt attempt = new AssessmentAttempt();
        attempt.setAssessment(quiz);
        attempt.setLearner(learner1);
        attempt.setEarnedPoints(100);
        attempt.setTotalPoints(100);
        attempt.setScorePercent(100);
        attempt.setPassed(true);
        attempt.setAnswersSummary("1:B,2:A");
        attemptRepository.save(attempt);

        saveSetting("site.name", "Enterprise LMS Portal", "Display name of the LMS platform", "system");
        saveSetting("enrollment.selfEnrollEnabled", "true", "Allow learners to self-enroll in published courses", "system");
        saveSetting("assessment.defaultPassingScore", "70", "Default passing threshold percentage for assessments", "system");
        saveSetting("security.jwtExpirationMinutes", "60", "Access token lifetime in minutes", "system");

        auditLogService.record("system", "SYSTEM", "SEED_DATA", "PLATFORM", "init",
                "Seeded initial sample users, courses, content, enrollments, assessments, and settings");
    }

    private User createUser(String username, String email, String rawPassword,
                            String fullName, Role role, String dept, String bio) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setFullName(fullName);
        u.setRole(role);
        u.setDepartment(dept);
        u.setBio(bio);
        u.setActive(true);
        return userRepository.save(u);
    }

    private Course createCourse(String code, String title, String description, String category,
                                CourseLevel level, CourseStatus status, int hours, User trainer) {
        Course c = new Course();
        c.setCode(code);
        c.setTitle(title);
        c.setDescription(description);
        c.setCategory(category);
        c.setLevel(level);
        c.setStatus(status);
        c.setDurationHours(hours);
        c.setTrainer(trainer);
        return courseRepository.save(c);
    }

    private CourseModule createModule(Course course, String title, String description, int order) {
        CourseModule m = new CourseModule();
        m.setCourse(course);
        m.setTitle(title);
        m.setDescription(description);
        m.setSortOrder(order);
        return moduleRepository.save(m);
    }

    private LessonContent createLesson(CourseModule module, String title, ContentType type,
                                       String body, String url, int duration, int order) {
        LessonContent l = new LessonContent();
        l.setModule(module);
        l.setTitle(title);
        l.setContentType(type);
        l.setContentBody(body);
        l.setResourceUrl(url);
        l.setDurationMinutes(duration);
        l.setSortOrder(order);
        return lessonRepository.save(l);
    }

    private void createQuestion(Assessment assessment, String prompt, String a, String b, String c, String d,
                                String correct, int points) {
        Question q = new Question();
        q.setAssessment(assessment);
        q.setPrompt(prompt);
        q.setOptionA(a);
        q.setOptionB(b);
        q.setOptionC(c);
        q.setOptionD(d);
        q.setCorrectOption(correct);
        q.setPoints(points);
        questionRepository.save(q);
    }

    private void saveSetting(String key, String value, String desc, String updatedBy) {
        SystemSetting s = new SystemSetting();
        s.setSettingKey(key);
        s.setSettingValue(value);
        s.setDescription(desc);
        s.setUpdatedBy(updatedBy);
        settingRepository.save(s);
    }
}

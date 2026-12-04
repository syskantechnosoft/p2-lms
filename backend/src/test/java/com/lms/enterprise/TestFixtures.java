package com.lms.enterprise;

import com.lms.enterprise.modules.assessments.model.Assessment;
import com.lms.enterprise.modules.assessments.model.Question;
import com.lms.enterprise.modules.content.model.ContentType;
import com.lms.enterprise.modules.content.model.CourseModule;
import com.lms.enterprise.modules.content.model.LessonContent;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseLevel;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.learners.model.Enrollment;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.security.CustomUserDetails;

public final class TestFixtures {

    private TestFixtures() {}

    public static User user(Long id, String username, Role role) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        u.setEmail(username + "@lms.local");
        u.setPasswordHash("$2a$10$hashed");
        u.setFullName("Test " + username);
        u.setRole(role);
        u.setDepartment("Engineering");
        u.setBio("Bio");
        u.setActive(true);
        return u;
    }

    public static CustomUserDetails details(User user) {
        return new CustomUserDetails(user);
    }

    public static Course course(Long id, String code, CourseStatus status, User trainer) {
        Course c = new Course();
        c.setId(id);
        c.setCode(code);
        c.setTitle("Title " + code);
        c.setDescription("Description for " + code);
        c.setCategory("Engineering");
        c.setLevel(CourseLevel.INTERMEDIATE);
        c.setStatus(status);
        c.setDurationHours(10);
        c.setTrainer(trainer);
        return c;
    }

    public static CourseModule module(Long id, Course course, String title) {
        CourseModule m = new CourseModule();
        m.setId(id);
        m.setCourse(course);
        m.setTitle(title);
        m.setDescription("Desc");
        m.setSortOrder(1);
        return m;
    }

    public static LessonContent lesson(Long id, CourseModule module, String title) {
        LessonContent l = new LessonContent();
        l.setId(id);
        l.setModule(module);
        l.setTitle(title);
        l.setContentType(ContentType.ARTICLE);
        l.setContentBody("Body");
        l.setResourceUrl("https://example.com");
        l.setDurationMinutes(15);
        l.setSortOrder(1);
        return l;
    }

    public static Enrollment enrollment(Long id, User learner, Course course, EnrollmentStatus status) {
        Enrollment e = new Enrollment();
        e.setId(id);
        e.setLearner(learner);
        e.setCourse(course);
        e.setStatus(status);
        e.setProgressPercent(0);
        return e;
    }

    public static Assessment assessment(Long id, Course course, boolean published) {
        Assessment a = new Assessment();
        a.setId(id);
        a.setCourse(course);
        a.setTitle("Quiz " + id);
        a.setDescription("Desc");
        a.setPassingScore(70);
        a.setTimeLimitMinutes(20);
        a.setPublished(published);
        return a;
    }

    public static Question question(Long id, Assessment assessment, String correctOption, int points) {
        Question q = new Question();
        q.setId(id);
        q.setAssessment(assessment);
        q.setPrompt("Prompt " + id);
        q.setOptionA("A");
        q.setOptionB("B");
        q.setOptionC("C");
        q.setOptionD("D");
        q.setCorrectOption(correctOption);
        q.setPoints(points);
        return q;
    }
}

package com.lms.enterprise.modules.assessments.service;

import com.lms.enterprise.modules.assessments.dto.CourseReportResponse;
import com.lms.enterprise.modules.assessments.dto.LearnerSummaryReportResponse;
import com.lms.enterprise.modules.assessments.dto.PlatformReportResponse;
import com.lms.enterprise.modules.assessments.model.AssessmentAttempt;
import com.lms.enterprise.modules.assessments.repository.AssessmentAttemptRepository;
import com.lms.enterprise.modules.assessments.repository.AssessmentRepository;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.repository.CourseRepository;
import com.lms.enterprise.modules.learners.model.Enrollment;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;
import com.lms.enterprise.modules.learners.repository.EnrollmentRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.repository.UserRepository;
import com.lms.enterprise.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportingService {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentAttemptRepository attemptRepository;

    public ReportingService(CourseRepository courseRepository,
                            UserRepository userRepository,
                            EnrollmentRepository enrollmentRepository,
                            AssessmentRepository assessmentRepository,
                            AssessmentAttemptRepository attemptRepository) {
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assessmentRepository = assessmentRepository;
        this.attemptRepository = attemptRepository;
    }

    public PlatformReportResponse getPlatformOverview(CustomUserDetails actor) {
        List<Course> courses = (actor.getRole() == Role.ADMIN)
                ? courseRepository.findAll()
                : courseRepository.findByTrainerId(actor.getId());

        long totalCourses = courses.size();
        long publishedCourses = courses.stream().filter(c -> c.getStatus() == CourseStatus.PUBLISHED).count();
        long totalLearners = userRepository.countByRole(Role.LEARNER);

        List<Enrollment> enrollments = (actor.getRole() == Role.ADMIN)
                ? enrollmentRepository.findAll()
                : courses.stream().flatMap(c -> enrollmentRepository.findByCourseIdOrderByEnrolledAtDesc(c.getId()).stream()).toList();

        long totalEnrollments = enrollments.size();
        long completedEnrollments = enrollments.stream().filter(e -> e.getStatus() == EnrollmentStatus.COMPLETED).count();
        double completionRate = totalEnrollments > 0 ? round1((completedEnrollments * 100.0) / totalEnrollments) : 0.0;

        List<AssessmentAttempt> attempts = (actor.getRole() == Role.ADMIN)
                ? attemptRepository.findAll()
                : courses.stream().flatMap(c -> attemptRepository.findByAssessmentCourseId(c.getId()).stream()).toList();

        long totalAttempts = attempts.size();
        double avgScore = attempts.stream().mapToInt(AssessmentAttempt::getScorePercent).average().orElse(0.0);
        long passedCount = attempts.stream().filter(AssessmentAttempt::isPassed).count();
        double passRate = totalAttempts > 0 ? round1((passedCount * 100.0) / totalAttempts) : 0.0;

        return new PlatformReportResponse(
                totalCourses,
                publishedCourses,
                totalLearners,
                totalEnrollments,
                completedEnrollments,
                completionRate,
                totalAttempts,
                round1(avgScore),
                passRate
        );
    }

    public List<CourseReportResponse> getCourseReports(CustomUserDetails actor) {
        List<Course> courses = (actor.getRole() == Role.ADMIN)
                ? courseRepository.findAll()
                : courseRepository.findByTrainerId(actor.getId());

        return courses.stream().map(course -> {
            List<Enrollment> enrollments = enrollmentRepository.findByCourseIdOrderByEnrolledAtDesc(course.getId());
            long enrolledCount = enrollments.size();
            long completedCount = enrollments.stream().filter(e -> e.getStatus() == EnrollmentStatus.COMPLETED).count();
            double avgProgress = enrollments.stream().mapToInt(Enrollment::getProgressPercent).average().orElse(0.0);
            long assessmentCount = assessmentRepository.countByCourseId(course.getId());
            List<AssessmentAttempt> attempts = attemptRepository.findByAssessmentCourseId(course.getId());
            double avgScore = attempts.stream().mapToInt(AssessmentAttempt::getScorePercent).average().orElse(0.0);

            return new CourseReportResponse(
                    course.getId(),
                    course.getCode(),
                    course.getTitle(),
                    course.getTrainer().getFullName(),
                    course.getStatus(),
                    enrolledCount,
                    completedCount,
                    round1(avgProgress),
                    assessmentCount,
                    attempts.size(),
                    round1(avgScore)
            );
        }).toList();
    }

    public LearnerSummaryReportResponse getLearnerSummary(CustomUserDetails actor) {
        List<Enrollment> enrollments = enrollmentRepository.findByLearnerIdOrderByEnrolledAtDesc(actor.getId());
        long enrolledCount = enrollments.size();
        long inProgressCount = enrollments.stream().filter(e -> e.getStatus() == EnrollmentStatus.IN_PROGRESS).count();
        long completedCount = enrollments.stream().filter(e -> e.getStatus() == EnrollmentStatus.COMPLETED).count();
        double avgProgress = enrollments.stream().mapToInt(Enrollment::getProgressPercent).average().orElse(0.0);

        List<AssessmentAttempt> attempts = attemptRepository.findByLearnerIdOrderBySubmittedAtDesc(actor.getId());
        long attemptsCount = attempts.size();
        long passedAttempts = attempts.stream().filter(AssessmentAttempt::isPassed).count();
        double avgScore = attempts.stream().mapToInt(AssessmentAttempt::getScorePercent).average().orElse(0.0);

        return new LearnerSummaryReportResponse(
                enrolledCount,
                inProgressCount,
                completedCount,
                round1(avgProgress),
                attemptsCount,
                passedAttempts,
                round1(avgScore)
        );
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}

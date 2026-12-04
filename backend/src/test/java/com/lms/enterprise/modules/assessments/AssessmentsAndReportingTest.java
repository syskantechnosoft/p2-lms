package com.lms.enterprise.modules.assessments;

import com.lms.enterprise.TestFixtures;
import com.lms.enterprise.common.BadRequestException;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.assessments.dto.*;
import com.lms.enterprise.modules.assessments.model.Assessment;
import com.lms.enterprise.modules.assessments.model.AssessmentAttempt;
import com.lms.enterprise.modules.assessments.model.Question;
import com.lms.enterprise.modules.assessments.repository.AssessmentAttemptRepository;
import com.lms.enterprise.modules.assessments.repository.AssessmentRepository;
import com.lms.enterprise.modules.assessments.repository.QuestionRepository;
import com.lms.enterprise.modules.assessments.service.AssessmentService;
import com.lms.enterprise.modules.assessments.service.ReportingService;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.repository.CourseRepository;
import com.lms.enterprise.modules.courses.service.CourseService;
import com.lms.enterprise.modules.learners.model.Enrollment;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;
import com.lms.enterprise.modules.learners.repository.EnrollmentRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
import com.lms.enterprise.modules.users.service.UserService;
import com.lms.enterprise.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssessmentsAndReportingTest {

    @Mock private AssessmentRepository assessmentRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private AssessmentAttemptRepository attemptRepository;
    @Mock private CourseService courseService;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private UserService userService;
    @Mock private AuditLogService auditLogService;

    @Mock private CourseRepository courseRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private AssessmentService assessmentService;
    @InjectMocks private ReportingService reportingService;

    @Test
    void assessmentLifecycleAndAutoGrading() {
        User trainer = TestFixtures.user(2L, "t1", Role.TRAINER);
        User learner = TestFixtures.user(3L, "l1", Role.LEARNER);
        CustomUserDetails trainerDetails = TestFixtures.details(trainer);
        CustomUserDetails learnerDetails = TestFixtures.details(learner);

        Course course = TestFixtures.course(10L, "C1", CourseStatus.PUBLISHED, trainer);
        Assessment pub = TestFixtures.assessment(100L, course, true);
        Assessment draft = TestFixtures.assessment(101L, course, false);
        Question q1 = TestFixtures.question(1L, pub, "B", 50);
        Question q2 = TestFixtures.question(2L, pub, "A", 50);

        when(courseService.findEntityById(10L)).thenReturn(course);
        when(assessmentRepository.findByCourseIdOrderByIdAsc(10L)).thenReturn(List.of(pub, draft));
        when(assessmentRepository.findByCourseIdAndPublishedTrueOrderByIdAsc(10L)).thenReturn(List.of(pub));
        when(questionRepository.findByAssessmentIdOrderByIdAsc(100L)).thenReturn(List.of(q1, q2));

        List<AssessmentResponse> forTrainer = assessmentService.listByCourse(10L, trainerDetails);
        assertThat(forTrainer).hasSize(2);
        assertThat(forTrainer.get(0).questions().get(0).correctOption()).isEqualTo("B");

        List<AssessmentResponse> forLearner = assessmentService.listByCourse(10L, learnerDetails);
        assertThat(forLearner).hasSize(1);
        assertThat(forLearner.get(0).questions().get(0).correctOption()).isNull();

        when(assessmentRepository.findById(101L)).thenReturn(Optional.of(draft));
        when(assessmentRepository.findById(100L)).thenReturn(Optional.of(pub));
        when(assessmentRepository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> assessmentService.getAssessment(101L, learnerDetails))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> assessmentService.getAssessment(999L, learnerDetails))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(assessmentService.getAssessment(100L, learnerDetails).title()).isEqualTo("Quiz 100");

        when(assessmentRepository.save(any(Assessment.class))).thenAnswer(inv -> {
            Assessment a = inv.getArgument(0);
            a.setId(100L);
            return a;
        });
        AssessmentResponse created = assessmentService.createAssessment(new CreateAssessmentRequest(
                10L, "New Quiz", "Desc", 70, 15, true,
                List.of(new CreateQuestionRequest("Q1?", "1", "2", "3", "4", "B", 10))
        ), trainerDetails);
        assertThat(created.title()).isEqualTo("New Quiz");

        // Submit checks
        assertThatThrownBy(() -> assessmentService.submitAssessment(101L, new SubmitAssessmentRequest(Map.of()), learnerDetails))
                .isInstanceOf(BadRequestException.class);

        when(enrollmentRepository.findByLearnerIdAndCourseId(3L, 10L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> assessmentService.submitAssessment(100L, new SubmitAssessmentRequest(Map.of(1L, "B")), learnerDetails))
                .isInstanceOf(ForbiddenOperationException.class);

        Enrollment dropped = TestFixtures.enrollment(1L, learner, course, EnrollmentStatus.DROPPED);
        when(enrollmentRepository.findByLearnerIdAndCourseId(3L, 10L)).thenReturn(Optional.of(dropped));
        assertThatThrownBy(() -> assessmentService.submitAssessment(100L, new SubmitAssessmentRequest(Map.of(1L, "B")), learnerDetails))
                .isInstanceOf(ForbiddenOperationException.class);

        Enrollment active = TestFixtures.enrollment(1L, learner, course, EnrollmentStatus.IN_PROGRESS);
        when(enrollmentRepository.findByLearnerIdAndCourseId(3L, 10L)).thenReturn(Optional.of(active));
        when(userService.findEntityById(3L)).thenReturn(learner);
        when(attemptRepository.save(any(AssessmentAttempt.class))).thenAnswer(inv -> {
            AssessmentAttempt at = inv.getArgument(0);
            at.setId(500L);
            return at;
        });

        AttemptResponse attempt = assessmentService.submitAssessment(100L,
                new SubmitAssessmentRequest(Map.of(1L, "B", 2L, "C")), learnerDetails);
        assertThat(attempt.scorePercent()).isEqualTo(50);
        assertThat(attempt.passed()).isFalse();

        when(attemptRepository.findByAssessmentIdAndLearnerIdOrderBySubmittedAtDesc(100L, 3L)).thenReturn(List.of());
        when(attemptRepository.findByLearnerIdOrderBySubmittedAtDesc(3L)).thenReturn(List.of());
        when(attemptRepository.findByAssessmentIdOrderBySubmittedAtDesc(100L)).thenReturn(List.of());
        assertThat(assessmentService.getMyAttempts(100L, learnerDetails)).isEmpty();
        assertThat(assessmentService.getAllMyAttempts(learnerDetails)).isEmpty();
        assertThat(assessmentService.getAssessmentAttempts(100L, trainerDetails)).isEmpty();

        assessmentService.deleteAssessment(100L, trainerDetails);
        verify(assessmentRepository).delete(pub);
    }

    @Test
    void reportingServiceCalculatesPlatformCourseAndLearnerMetrics() {
        User admin = TestFixtures.user(1L, "admin", Role.ADMIN);
        User trainer = TestFixtures.user(2L, "t1", Role.TRAINER);
        User learner = TestFixtures.user(3L, "l1", Role.LEARNER);

        Course course = TestFixtures.course(10L, "C1", CourseStatus.PUBLISHED, trainer);
        Enrollment e1 = TestFixtures.enrollment(1L, learner, course, EnrollmentStatus.COMPLETED);
        e1.setProgressPercent(100);
        Assessment a1 = TestFixtures.assessment(100L, course, true);
        AssessmentAttempt at1 = new AssessmentAttempt();
        at1.setAssessment(a1);
        at1.setLearner(learner);
        at1.setScorePercent(85);
        at1.setPassed(true);

        when(courseRepository.findAll()).thenReturn(List.of(course));
        when(courseRepository.findByTrainerId(2L)).thenReturn(List.of(course));
        when(userRepository.countByRole(Role.LEARNER)).thenReturn(1L);
        when(enrollmentRepository.findAll()).thenReturn(List.of(e1));
        when(enrollmentRepository.findByCourseIdOrderByEnrolledAtDesc(10L)).thenReturn(List.of(e1));
        when(attemptRepository.findAll()).thenReturn(List.of(at1));
        when(attemptRepository.findByAssessmentCourseId(10L)).thenReturn(List.of(at1));
        when(assessmentRepository.countByCourseId(10L)).thenReturn(1L);
        when(enrollmentRepository.findByLearnerIdOrderByEnrolledAtDesc(3L)).thenReturn(List.of(e1));
        when(attemptRepository.findByLearnerIdOrderBySubmittedAtDesc(3L)).thenReturn(List.of(at1));

        PlatformReportResponse adminOverview = reportingService.getPlatformOverview(TestFixtures.details(admin));
        assertThat(adminOverview.completionRatePercent()).isEqualTo(100.0);
        assertThat(adminOverview.passRatePercent()).isEqualTo(100.0);

        PlatformReportResponse trainerOverview = reportingService.getPlatformOverview(TestFixtures.details(trainer));
        assertThat(trainerOverview.totalCourses()).isEqualTo(1L);

        List<CourseReportResponse> courseReports = reportingService.getCourseReports(TestFixtures.details(admin));
        assertThat(courseReports).hasSize(1);
        assertThat(courseReports.get(0).averageAssessmentScore()).isEqualTo(85.0);

        LearnerSummaryReportResponse summary = reportingService.getLearnerSummary(TestFixtures.details(learner));
        assertThat(summary.completedCount()).isEqualTo(1L);
        assertThat(summary.averageScorePercent()).isEqualTo(85.0);
    }
}

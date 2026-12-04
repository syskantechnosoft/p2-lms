package com.lms.enterprise.modules.learners;

import com.lms.enterprise.TestFixtures;
import com.lms.enterprise.common.BadRequestException;
import com.lms.enterprise.common.ConflictException;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.content.model.CourseModule;
import com.lms.enterprise.modules.content.model.LessonContent;
import com.lms.enterprise.modules.content.repository.LessonContentRepository;
import com.lms.enterprise.modules.content.service.ContentService;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.service.CourseService;
import com.lms.enterprise.modules.learners.dto.EnrollRequest;
import com.lms.enterprise.modules.learners.dto.EnrollmentResponse;
import com.lms.enterprise.modules.learners.model.Enrollment;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;
import com.lms.enterprise.modules.learners.model.LessonProgress;
import com.lms.enterprise.modules.learners.repository.EnrollmentRepository;
import com.lms.enterprise.modules.learners.repository.LessonProgressRepository;
import com.lms.enterprise.modules.learners.service.EnrollmentService;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.service.UserService;
import com.lms.enterprise.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private LessonProgressRepository lessonProgressRepository;
    @Mock private LessonContentRepository lessonContentRepository;
    @Mock private CourseService courseService;
    @Mock private ContentService contentService;
    @Mock private UserService userService;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private EnrollmentService enrollmentService;

    @Test
    void enrollValidationsAndSuccess() {
        User trainer = TestFixtures.user(2L, "t1", Role.TRAINER);
        User learner = TestFixtures.user(3L, "l1", Role.LEARNER);
        User otherLearner = TestFixtures.user(4L, "l2", Role.LEARNER);
        CustomUserDetails learnerDetails = TestFixtures.details(learner);

        Course draft = TestFixtures.course(10L, "DRF", CourseStatus.DRAFT, trainer);
        Course pub = TestFixtures.course(11L, "PUB", CourseStatus.PUBLISHED, trainer);

        assertThatThrownBy(() -> enrollmentService.enroll(new EnrollRequest(11L, 4L), learnerDetails))
                .isInstanceOf(ForbiddenOperationException.class);

        when(userService.findEntityById(3L)).thenReturn(learner);
        when(courseService.findEntityById(10L)).thenReturn(draft);
        assertThatThrownBy(() -> enrollmentService.enroll(new EnrollRequest(10L, null), learnerDetails))
                .isInstanceOf(BadRequestException.class);

        when(courseService.findEntityById(11L)).thenReturn(pub);
        when(enrollmentRepository.existsByLearnerIdAndCourseId(3L, 11L)).thenReturn(true);
        assertThatThrownBy(() -> enrollmentService.enroll(new EnrollRequest(11L, null), learnerDetails))
                .isInstanceOf(ConflictException.class);

        when(enrollmentRepository.existsByLearnerIdAndCourseId(3L, 11L)).thenReturn(false);
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> {
            Enrollment e = inv.getArgument(0);
            e.setId(50L);
            return e;
        });
        EnrollmentResponse res = enrollmentService.enroll(new EnrollRequest(11L, null), learnerDetails);
        assertThat(res.status()).isEqualTo(EnrollmentStatus.ENROLLED);

        when(enrollmentRepository.findByLearnerIdOrderByEnrolledAtDesc(3L)).thenReturn(List.of(
                TestFixtures.enrollment(50L, learner, pub, EnrollmentStatus.ENROLLED)));
        assertThat(enrollmentService.getMyEnrollments(learnerDetails)).hasSize(1);

        when(enrollmentRepository.findByCourseIdOrderByEnrolledAtDesc(11L)).thenReturn(List.of(
                TestFixtures.enrollment(50L, learner, pub, EnrollmentStatus.ENROLLED)));
        assertThat(enrollmentService.getCourseEnrollments(11L, TestFixtures.details(trainer))).hasSize(1);

        assertThatThrownBy(() -> enrollmentService.getEnrollment(999L, learnerDetails))
                .isInstanceOf(ResourceNotFoundException.class);
        Enrollment e = TestFixtures.enrollment(50L, learner, pub, EnrollmentStatus.ENROLLED);
        when(enrollmentRepository.findById(50L)).thenReturn(Optional.of(e));
        assertThatThrownBy(() -> enrollmentService.getEnrollment(50L, TestFixtures.details(otherLearner)))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThat(enrollmentService.getEnrollment(50L, TestFixtures.details(trainer)).id()).isEqualTo(50L);
    }

    @Test
    void completeLessonProgressCalculationAndDrop() {
        User trainer = TestFixtures.user(2L, "t1", Role.TRAINER);
        User learner = TestFixtures.user(3L, "l1", Role.LEARNER);
        User other = TestFixtures.user(4L, "l2", Role.LEARNER);
        CustomUserDetails learnerDetails = TestFixtures.details(learner);

        Course pub = TestFixtures.course(11L, "PUB", CourseStatus.PUBLISHED, trainer);
        Course otherCourse = TestFixtures.course(12L, "OTH", CourseStatus.PUBLISHED, trainer);
        CourseModule m1 = TestFixtures.module(100L, pub, "M1");
        CourseModule mOther = TestFixtures.module(101L, otherCourse, "M2");
        LessonContent l1 = TestFixtures.lesson(200L, m1, "L1");
        LessonContent lWrong = TestFixtures.lesson(201L, mOther, "L2");

        Enrollment enrollment = TestFixtures.enrollment(50L, learner, pub, EnrollmentStatus.ENROLLED);
        when(enrollmentRepository.findById(50L)).thenReturn(Optional.of(enrollment));
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(contentService.findLessonById(200L)).thenReturn(l1);
        when(contentService.findLessonById(201L)).thenReturn(lWrong);

        assertThatThrownBy(() -> enrollmentService.completeLesson(50L, 200L, TestFixtures.details(other)))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> enrollmentService.completeLesson(50L, 201L, learnerDetails))
                .isInstanceOf(BadRequestException.class);

        when(lessonProgressRepository.findByEnrollmentIdAndLessonId(50L, 200L)).thenReturn(Optional.empty());
        when(lessonContentRepository.countByModuleCourseId(11L)).thenReturn(2L);
        when(lessonProgressRepository.countByEnrollmentIdAndCompletedTrue(50L)).thenReturn(1L);

        EnrollmentResponse partial = enrollmentService.completeLesson(50L, 200L, learnerDetails);
        assertThat(partial.progressPercent()).isEqualTo(50);
        assertThat(partial.status()).isEqualTo(EnrollmentStatus.IN_PROGRESS);

        when(lessonProgressRepository.countByEnrollmentIdAndCompletedTrue(50L)).thenReturn(2L);
        LessonProgress lp = new LessonProgress();
        lp.setLesson(l1);
        lp.setCompleted(true);
        when(lessonProgressRepository.findByEnrollmentId(50L)).thenReturn(List.of(lp));
        EnrollmentResponse done = enrollmentService.completeLesson(50L, 200L, learnerDetails);
        assertThat(done.progressPercent()).isEqualTo(100);
        assertThat(done.status()).isEqualTo(EnrollmentStatus.COMPLETED);

        EnrollmentResponse dropped = enrollmentService.dropEnrollment(50L, learnerDetails);
        assertThat(dropped.status()).isEqualTo(EnrollmentStatus.DROPPED);
        assertThatThrownBy(() -> enrollmentService.completeLesson(50L, 200L, learnerDetails))
                .isInstanceOf(BadRequestException.class);
    }
}

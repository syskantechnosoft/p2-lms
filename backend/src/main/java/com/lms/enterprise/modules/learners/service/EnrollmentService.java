package com.lms.enterprise.modules.learners.service;

import com.lms.enterprise.common.BadRequestException;
import com.lms.enterprise.common.ConflictException;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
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
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.service.UserService;
import com.lms.enterprise.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final LessonContentRepository lessonContentRepository;
    private final CourseService courseService;
    private final ContentService contentService;
    private final UserService userService;
    private final AuditLogService auditLogService;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             LessonProgressRepository lessonProgressRepository,
                             LessonContentRepository lessonContentRepository,
                             CourseService courseService,
                             ContentService contentService,
                             UserService userService,
                             AuditLogService auditLogService) {
        this.enrollmentRepository = enrollmentRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.lessonContentRepository = lessonContentRepository;
        this.courseService = courseService;
        this.contentService = contentService;
        this.userService = userService;
        this.auditLogService = auditLogService;
    }

    public EnrollmentResponse enroll(EnrollRequest request, CustomUserDetails actor) {
        Long targetLearnerId = actor.getId();
        if (request.learnerId() != null && !request.learnerId().equals(actor.getId())) {
            if (actor.getRole() == Role.LEARNER) {
                throw new ForbiddenOperationException("Learners cannot enroll other users");
            }
            targetLearnerId = request.learnerId();
        }

        User learner = userService.findEntityById(targetLearnerId);
        Course course = courseService.findEntityById(request.courseId());

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new BadRequestException("Cannot enroll in an unpublished course");
        }
        if (enrollmentRepository.existsByLearnerIdAndCourseId(learner.getId(), course.getId())) {
            throw new ConflictException("Learner is already enrolled in this course");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setLearner(learner);
        enrollment.setCourse(course);
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        enrollment.setProgressPercent(0);

        Enrollment saved = enrollmentRepository.save(enrollment);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "ENROLL_COURSE",
                "ENROLLMENT", String.valueOf(saved.getId()),
                "Enrolled " + learner.getUsername() + " in " + course.getCode());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getMyEnrollments(CustomUserDetails actor) {
        return enrollmentRepository.findByLearnerIdOrderByEnrolledAtDesc(actor.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getCourseEnrollments(Long courseId, CustomUserDetails actor) {
        Course course = courseService.findEntityById(courseId);
        courseService.assertCanManageCourse(course, actor);
        return enrollmentRepository.findByCourseIdOrderByEnrolledAtDesc(courseId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EnrollmentResponse getEnrollment(Long enrollmentId, CustomUserDetails actor) {
        Enrollment enrollment = findEntityById(enrollmentId);
        assertCanAccessEnrollment(enrollment, actor);
        return toResponse(enrollment);
    }

    public EnrollmentResponse completeLesson(Long enrollmentId, Long lessonId, CustomUserDetails actor) {
        Enrollment enrollment = findEntityById(enrollmentId);
        if (!enrollment.getLearner().getId().equals(actor.getId()) && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only the enrolled learner or ADMIN can mark lessons complete");
        }
        if (enrollment.getStatus() == EnrollmentStatus.DROPPED) {
            throw new BadRequestException("Cannot complete lessons for a dropped enrollment");
        }

        LessonContent lesson = contentService.findLessonById(lessonId);
        if (!lesson.getModule().getCourse().getId().equals(enrollment.getCourse().getId())) {
            throw new BadRequestException("Lesson does not belong to the enrolled course");
        }

        if (lessonProgressRepository.findByEnrollmentIdAndLessonId(enrollmentId, lessonId).isEmpty()) {
            LessonProgress progress = new LessonProgress();
            progress.setEnrollment(enrollment);
            progress.setLesson(lesson);
            progress.setCompleted(true);
            lessonProgressRepository.save(progress);
        }

        long totalLessons = lessonContentRepository.countByModuleCourseId(enrollment.getCourse().getId());
        long completedCount = lessonProgressRepository.countByEnrollmentIdAndCompletedTrue(enrollmentId);

        int percent = totalLessons > 0 ? (int) Math.min(100, Math.round((completedCount * 100.0) / totalLessons)) : 100;
        enrollment.setProgressPercent(percent);
        if (percent >= 100) {
            enrollment.setStatus(EnrollmentStatus.COMPLETED);
            enrollment.setCompletedAt(Instant.now());
        } else if (completedCount > 0) {
            enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        }

        Enrollment saved = enrollmentRepository.save(enrollment);
        return toResponse(saved);
    }

    public EnrollmentResponse dropEnrollment(Long enrollmentId, CustomUserDetails actor) {
        Enrollment enrollment = findEntityById(enrollmentId);
        assertCanAccessEnrollment(enrollment, actor);
        enrollment.setStatus(EnrollmentStatus.DROPPED);
        Enrollment saved = enrollmentRepository.save(enrollment);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "DROP_ENROLLMENT",
                "ENROLLMENT", String.valueOf(saved.getId()), "Dropped enrollment for course " + saved.getCourse().getCode());
        return toResponse(saved);
    }

    private Enrollment findEntityById(Long id) {
        return enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found with id: " + id));
    }

    private void assertCanAccessEnrollment(Enrollment enrollment, CustomUserDetails actor) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (enrollment.getLearner().getId().equals(actor.getId())) {
            return;
        }
        if (actor.getRole() == Role.TRAINER && enrollment.getCourse().getTrainer().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenOperationException("You do not have access to this enrollment");
    }

    private EnrollmentResponse toResponse(Enrollment enrollment) {
        List<Long> completedIds = lessonProgressRepository.findByEnrollmentId(enrollment.getId())
                .stream()
                .filter(LessonProgress::isCompleted)
                .map(lp -> lp.getLesson().getId())
                .toList();
        return EnrollmentResponse.from(enrollment, completedIds);
    }
}

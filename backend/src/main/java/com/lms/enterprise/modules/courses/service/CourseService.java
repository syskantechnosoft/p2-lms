package com.lms.enterprise.modules.courses.service;

import com.lms.enterprise.common.BadRequestException;
import com.lms.enterprise.common.ConflictException;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.courses.dto.CourseResponse;
import com.lms.enterprise.modules.courses.dto.CreateCourseRequest;
import com.lms.enterprise.modules.courses.dto.UpdateCourseRequest;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.repository.CourseRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
import com.lms.enterprise.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CourseService {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public CourseService(CourseRepository courseRepository,
                         UserRepository userRepository,
                         AuditLogService auditLogService) {
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> listPublicCourses() {
        return courseRepository.findByStatus(CourseStatus.PUBLISHED)
                .stream()
                .map(CourseResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> listCourses(CourseStatus status, String category, String search, CustomUserDetails actor) {
        String normCat = (category != null && !category.isBlank()) ? category.trim() : null;
        String normSearch = (search != null && !search.isBlank()) ? search.trim() : null;

        CourseStatus effectiveStatus = status;
        if (actor.getRole() == Role.LEARNER) {
            effectiveStatus = CourseStatus.PUBLISHED;
        }

        List<Course> courses = courseRepository.searchCourses(effectiveStatus, normCat, normSearch);
        if (actor.getRole() == Role.TRAINER) {
            courses = courses.stream()
                    .filter(c -> c.getStatus() == CourseStatus.PUBLISHED || c.getTrainer().getId().equals(actor.getId()))
                    .toList();
        }
        return courses.stream().map(CourseResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CourseResponse getCourse(Long id, CustomUserDetails actor) {
        Course course = findEntityById(id);
        if (course.getStatus() != CourseStatus.PUBLISHED
                && actor.getRole() != Role.ADMIN
                && !course.getTrainer().getId().equals(actor.getId())) {
            throw new ForbiddenOperationException("You do not have access to this unpublished course");
        }
        return CourseResponse.from(course);
    }

    public CourseResponse createCourse(CreateCourseRequest request, CustomUserDetails actor) {
        String code = request.code().trim().toUpperCase();
        if (courseRepository.existsByCode(code)) {
            throw new ConflictException("Course code already exists: " + code);
        }

        Long targetTrainerId = (actor.getRole() == Role.ADMIN && request.trainerId() != null)
                ? request.trainerId()
                : actor.getId();

        User trainer = userRepository.findById(targetTrainerId)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found with id: " + targetTrainerId));
        if (trainer.getRole() == Role.LEARNER) {
            throw new BadRequestException("Learners cannot be assigned as course trainers");
        }

        Course course = new Course();
        course.setCode(code);
        course.setTitle(request.title().trim());
        course.setDescription(request.description().trim());
        course.setCategory(request.category().trim());
        course.setLevel(request.level());
        course.setStatus(request.status() != null ? request.status() : CourseStatus.DRAFT);
        course.setDurationHours(request.durationHours());
        course.setTrainer(trainer);

        Course saved = courseRepository.save(course);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "CREATE_COURSE",
                "COURSE", String.valueOf(saved.getId()), "Created course " + saved.getCode());
        return CourseResponse.from(saved);
    }

    public CourseResponse updateCourse(Long id, UpdateCourseRequest request, CustomUserDetails actor) {
        Course course = findEntityById(id);
        assertCanManageCourse(course, actor);

        if (request.title() != null && !request.title().isBlank()) {
            course.setTitle(request.title().trim());
        }
        if (request.description() != null && !request.description().isBlank()) {
            course.setDescription(request.description().trim());
        }
        if (request.category() != null && !request.category().isBlank()) {
            course.setCategory(request.category().trim());
        }
        if (request.level() != null) {
            course.setLevel(request.level());
        }
        if (request.status() != null) {
            course.setStatus(request.status());
        }
        if (request.durationHours() != null) {
            course.setDurationHours(request.durationHours());
        }
        if (request.trainerId() != null) {
            if (actor.getRole() != Role.ADMIN) {
                throw new ForbiddenOperationException("Only ADMIN can reassign course trainer");
            }
            User trainer = userRepository.findById(request.trainerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Trainer not found with id: " + request.trainerId()));
            if (trainer.getRole() == Role.LEARNER) {
                throw new BadRequestException("Learners cannot be assigned as course trainers");
            }
            course.setTrainer(trainer);
        }

        Course saved = courseRepository.save(course);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "UPDATE_COURSE",
                "COURSE", String.valueOf(saved.getId()), "Updated course " + saved.getCode());
        return CourseResponse.from(saved);
    }

    public CourseResponse updateCourseStatus(Long id, CourseStatus status, CustomUserDetails actor) {
        Course course = findEntityById(id);
        assertCanManageCourse(course, actor);
        course.setStatus(status);
        Course saved = courseRepository.save(course);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "CHANGE_COURSE_STATUS",
                "COURSE", String.valueOf(saved.getId()), "Set status=" + status + " for " + saved.getCode());
        return CourseResponse.from(saved);
    }

    public void deleteCourse(Long id, CustomUserDetails actor) {
        Course course = findEntityById(id);
        assertCanManageCourse(course, actor);
        courseRepository.delete(course);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "DELETE_COURSE",
                "COURSE", String.valueOf(id), "Deleted course " + course.getCode());
    }

    @Transactional(readOnly = true)
    public Course findEntityById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));
    }

    public void assertCanManageCourse(Course course, CustomUserDetails actor) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (actor.getRole() == Role.TRAINER && course.getTrainer().getId().equals(actor.getId())) {
            return;
        }
        throw new ForbiddenOperationException("Only ADMIN or the owning TRAINER can manage this course");
    }
}

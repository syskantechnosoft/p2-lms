package com.lms.enterprise.modules.content.service;

import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.content.dto.*;
import com.lms.enterprise.modules.content.model.CourseModule;
import com.lms.enterprise.modules.content.model.LessonContent;
import com.lms.enterprise.modules.content.repository.CourseModuleRepository;
import com.lms.enterprise.modules.content.repository.LessonContentRepository;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.service.CourseService;
import com.lms.enterprise.modules.learners.repository.LessonProgressRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ContentService {

    private final CourseModuleRepository moduleRepository;
    private final LessonContentRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final CourseService courseService;
    private final AuditLogService auditLogService;

    public ContentService(CourseModuleRepository moduleRepository,
                          LessonContentRepository lessonRepository,
                          LessonProgressRepository lessonProgressRepository,
                          CourseService courseService,
                          AuditLogService auditLogService) {
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.courseService = courseService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<CourseModuleResponse> getCourseSyllabus(Long courseId, CustomUserDetails actor) {
        Course course = courseService.findEntityById(courseId);
        if (course.getStatus() != CourseStatus.PUBLISHED
                && actor.getRole() != Role.ADMIN
                && !course.getTrainer().getId().equals(actor.getId())) {
            throw new ForbiddenOperationException("You do not have access to this course content");
        }
        return moduleRepository.findByCourseIdOrderBySortOrderAscIdAsc(courseId)
                .stream()
                .map(mod -> {
                    List<LessonResponse> lessons = lessonRepository.findByModuleIdOrderBySortOrderAscIdAsc(mod.getId())
                            .stream()
                            .map(LessonResponse::from)
                            .toList();
                    return CourseModuleResponse.from(mod, lessons);
                })
                .toList();
    }

    public CourseModuleResponse createModule(Long courseId, CreateModuleRequest request, CustomUserDetails actor) {
        Course course = courseService.findEntityById(courseId);
        courseService.assertCanManageCourse(course, actor);

        CourseModule module = new CourseModule();
        module.setCourse(course);
        module.setTitle(request.title().trim());
        module.setDescription(request.description());
        module.setSortOrder(request.sortOrder() != null ? request.sortOrder() : 1);

        CourseModule saved = moduleRepository.save(module);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "CREATE_MODULE",
                "MODULE", String.valueOf(saved.getId()), "Added module to course " + course.getCode());
        return CourseModuleResponse.from(saved, List.of());
    }

    public CourseModuleResponse updateModule(Long moduleId, CreateModuleRequest request, CustomUserDetails actor) {
        CourseModule module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module not found with id: " + moduleId));
        courseService.assertCanManageCourse(module.getCourse(), actor);

        module.setTitle(request.title().trim());
        module.setDescription(request.description());
        if (request.sortOrder() != null) {
            module.setSortOrder(request.sortOrder());
        }
        CourseModule saved = moduleRepository.save(module);
        List<LessonResponse> lessons = lessonRepository.findByModuleIdOrderBySortOrderAscIdAsc(saved.getId())
                .stream()
                .map(LessonResponse::from)
                .toList();
        return CourseModuleResponse.from(saved, lessons);
    }

    public void deleteModule(Long moduleId, CustomUserDetails actor) {
        CourseModule module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module not found with id: " + moduleId));
        courseService.assertCanManageCourse(module.getCourse(), actor);
        List<LessonContent> lessons = lessonRepository.findByModuleIdOrderBySortOrderAscIdAsc(moduleId);
        for (LessonContent lesson : lessons) {
            lessonProgressRepository.deleteByLessonId(lesson.getId());
        }
        lessonRepository.deleteAll(lessons);
        moduleRepository.delete(module);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "DELETE_MODULE",
                "MODULE", String.valueOf(moduleId), "Deleted module " + module.getTitle());
    }

    public LessonResponse createLesson(Long moduleId, CreateLessonRequest request, CustomUserDetails actor) {
        CourseModule module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module not found with id: " + moduleId));
        courseService.assertCanManageCourse(module.getCourse(), actor);

        LessonContent lesson = new LessonContent();
        lesson.setModule(module);
        lesson.setTitle(request.title().trim());
        lesson.setContentType(request.contentType());
        lesson.setContentBody(request.contentBody());
        lesson.setResourceUrl(request.resourceUrl());
        lesson.setDurationMinutes(request.durationMinutes() != null ? request.durationMinutes() : 10);
        lesson.setSortOrder(request.sortOrder() != null ? request.sortOrder() : 1);

        LessonContent saved = lessonRepository.save(lesson);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "CREATE_LESSON",
                "LESSON", String.valueOf(saved.getId()), "Added lesson " + saved.getTitle());
        return LessonResponse.from(saved);
    }

    public LessonResponse updateLesson(Long lessonId, CreateLessonRequest request, CustomUserDetails actor) {
        LessonContent lesson = findLessonById(lessonId);
        courseService.assertCanManageCourse(lesson.getModule().getCourse(), actor);

        lesson.setTitle(request.title().trim());
        lesson.setContentType(request.contentType());
        lesson.setContentBody(request.contentBody());
        lesson.setResourceUrl(request.resourceUrl());
        if (request.durationMinutes() != null) {
            lesson.setDurationMinutes(request.durationMinutes());
        }
        if (request.sortOrder() != null) {
            lesson.setSortOrder(request.sortOrder());
        }
        return LessonResponse.from(lessonRepository.save(lesson));
    }

    public void deleteLesson(Long lessonId, CustomUserDetails actor) {
        LessonContent lesson = findLessonById(lessonId);
        courseService.assertCanManageCourse(lesson.getModule().getCourse(), actor);
        lessonProgressRepository.deleteByLessonId(lessonId);
        lessonRepository.delete(lesson);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "DELETE_LESSON",
                "LESSON", String.valueOf(lessonId), "Deleted lesson " + lesson.getTitle());
    }

    @Transactional(readOnly = true)
    public LessonContent findLessonById(Long lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found with id: " + lessonId));
    }
}

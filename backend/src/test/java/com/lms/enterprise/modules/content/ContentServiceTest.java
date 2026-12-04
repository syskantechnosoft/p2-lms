package com.lms.enterprise.modules.content;

import com.lms.enterprise.TestFixtures;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.content.dto.*;
import com.lms.enterprise.modules.content.model.ContentType;
import com.lms.enterprise.modules.content.model.CourseModule;
import com.lms.enterprise.modules.content.model.LessonContent;
import com.lms.enterprise.modules.content.repository.CourseModuleRepository;
import com.lms.enterprise.modules.content.repository.LessonContentRepository;
import com.lms.enterprise.modules.content.service.ContentService;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.service.CourseService;
import com.lms.enterprise.modules.learners.repository.LessonProgressRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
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
class ContentServiceTest {

    @Mock private CourseModuleRepository moduleRepository;
    @Mock private LessonContentRepository lessonRepository;
    @Mock private LessonProgressRepository lessonProgressRepository;
    @Mock private CourseService courseService;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private ContentService contentService;

    @Test
    void syllabusAndModuleLessonCrud() {
        User trainer = TestFixtures.user(2L, "t1", Role.TRAINER);
        User learner = TestFixtures.user(3L, "l1", Role.LEARNER);
        CustomUserDetails trainerDetails = TestFixtures.details(trainer);
        CustomUserDetails learnerDetails = TestFixtures.details(learner);

        Course draft = TestFixtures.course(10L, "C1", CourseStatus.DRAFT, trainer);
        Course published = TestFixtures.course(11L, "C2", CourseStatus.PUBLISHED, trainer);
        CourseModule mod = TestFixtures.module(100L, published, "Mod 1");
        LessonContent lesson = TestFixtures.lesson(200L, mod, "Lesson 1");

        when(courseService.findEntityById(10L)).thenReturn(draft);
        assertThatThrownBy(() -> contentService.getCourseSyllabus(10L, learnerDetails))
                .isInstanceOf(ForbiddenOperationException.class);

        when(courseService.findEntityById(11L)).thenReturn(published);
        when(moduleRepository.findByCourseIdOrderBySortOrderAscIdAsc(11L)).thenReturn(List.of(mod));
        when(lessonRepository.findByModuleIdOrderBySortOrderAscIdAsc(100L)).thenReturn(List.of(lesson));
        List<CourseModuleResponse> syllabus = contentService.getCourseSyllabus(11L, learnerDetails);
        assertThat(syllabus).hasSize(1);
        assertThat(syllabus.get(0).lessons()).hasSize(1);

        when(moduleRepository.save(any(CourseModule.class))).thenAnswer(inv -> {
            CourseModule m = inv.getArgument(0);
            if (m.getId() == null) m.setId(100L);
            return m;
        });
        CourseModuleResponse createdMod = contentService.createModule(11L, new CreateModuleRequest("Mod 1", "Desc", 1), trainerDetails);
        assertThat(createdMod.title()).isEqualTo("Mod 1");

        when(moduleRepository.findById(100L)).thenReturn(Optional.of(mod));
        when(moduleRepository.findById(999L)).thenReturn(Optional.empty());
        assertThat(contentService.updateModule(100L, new CreateModuleRequest("Mod 1B", "D2", 2), trainerDetails).title())
                .isEqualTo("Mod 1B");
        assertThatThrownBy(() -> contentService.deleteModule(999L, trainerDetails))
                .isInstanceOf(ResourceNotFoundException.class);

        when(lessonRepository.save(any(LessonContent.class))).thenAnswer(inv -> {
            LessonContent l = inv.getArgument(0);
            if (l.getId() == null) l.setId(200L);
            return l;
        });
        LessonResponse createdLesson = contentService.createLesson(100L,
                new CreateLessonRequest("Lesson 1", ContentType.VIDEO, "Body", "https://vid", 15, 1), trainerDetails);
        assertThat(createdLesson.contentType()).isEqualTo(ContentType.VIDEO);

        when(lessonRepository.findById(200L)).thenReturn(Optional.of(lesson));
        when(lessonRepository.findById(999L)).thenReturn(Optional.empty());
        assertThat(contentService.updateLesson(200L,
                new CreateLessonRequest("Lesson 1B", ContentType.SLIDES, "B2", "https://s", 25, 2), trainerDetails).title())
                .isEqualTo("Lesson 1B");
        assertThatThrownBy(() -> contentService.findLessonById(999L)).isInstanceOf(ResourceNotFoundException.class);

        contentService.deleteLesson(200L, trainerDetails);
        verify(lessonRepository).delete(lesson);

        contentService.deleteModule(100L, trainerDetails);
        verify(moduleRepository).delete(mod);
    }
}

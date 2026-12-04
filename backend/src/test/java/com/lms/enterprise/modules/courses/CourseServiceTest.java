package com.lms.enterprise.modules.courses;

import com.lms.enterprise.TestFixtures;
import com.lms.enterprise.common.BadRequestException;
import com.lms.enterprise.common.ConflictException;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.courses.dto.CourseResponse;
import com.lms.enterprise.modules.courses.dto.CreateCourseRequest;
import com.lms.enterprise.modules.courses.dto.UpdateCourseRequest;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseLevel;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.repository.CourseRepository;
import com.lms.enterprise.modules.courses.service.CourseService;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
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
class CourseServiceTest {

    @Mock private CourseRepository courseRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private CourseService courseService;

    @Test
    void listAndGetCoursesRespectVisibilityRbac() {
        User admin = TestFixtures.user(1L, "admin", Role.ADMIN);
        User trainer1 = TestFixtures.user(2L, "t1", Role.TRAINER);
        User trainer2 = TestFixtures.user(3L, "t2", Role.TRAINER);
        User learner = TestFixtures.user(4L, "l1", Role.LEARNER);

        Course pub = TestFixtures.course(10L, "PUB-1", CourseStatus.PUBLISHED, trainer1);
        Course draftT2 = TestFixtures.course(11L, "DRF-2", CourseStatus.DRAFT, trainer2);

        when(courseRepository.findByStatus(CourseStatus.PUBLISHED)).thenReturn(List.of(pub));
        assertThat(courseService.listPublicCourses()).hasSize(1);

        when(courseRepository.searchCourses(null, null, null)).thenReturn(List.of(pub, draftT2));
        when(courseRepository.searchCourses(CourseStatus.PUBLISHED, null, null)).thenReturn(List.of(pub));

        assertThat(courseService.listCourses(null, null, null, TestFixtures.details(admin))).hasSize(2);
        assertThat(courseService.listCourses(null, null, null, TestFixtures.details(trainer1))).hasSize(1);
        assertThat(courseService.listCourses(CourseStatus.DRAFT, " ", " ", TestFixtures.details(learner))).hasSize(1);

        when(courseRepository.findById(11L)).thenReturn(Optional.of(draftT2));
        assertThat(courseService.getCourse(11L, TestFixtures.details(admin)).code()).isEqualTo("DRF-2");
        assertThat(courseService.getCourse(11L, TestFixtures.details(trainer2)).code()).isEqualTo("DRF-2");
        assertThatThrownBy(() -> courseService.getCourse(11L, TestFixtures.details(learner)))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void createUpdateStatusAndDeleteCourse() {
        User admin = TestFixtures.user(1L, "admin", Role.ADMIN);
        User trainer = TestFixtures.user(2L, "t1", Role.TRAINER);
        User otherTrainer = TestFixtures.user(3L, "t2", Role.TRAINER);
        User learner = TestFixtures.user(4L, "l1", Role.LEARNER);

        CustomUserDetails adminDetails = TestFixtures.details(admin);
        CustomUserDetails trainerDetails = TestFixtures.details(trainer);

        when(courseRepository.existsByCode("CS-101")).thenReturn(false);
        when(courseRepository.existsByCode("DUP-1")).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(trainer));
        when(userRepository.findById(4L)).thenReturn(Optional.of(learner));
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> {
            Course c = inv.getArgument(0);
            if (c.getId() == null) c.setId(20L);
            return c;
        });

        assertThatThrownBy(() -> courseService.createCourse(
                new CreateCourseRequest("DUP-1", "Dup", "Description 1234", "CS", CourseLevel.BEGINNER, null, 5, null),
                trainerDetails)).isInstanceOf(ConflictException.class);

        assertThatThrownBy(() -> courseService.createCourse(
                new CreateCourseRequest("CS-101", "Bad", "Description 1234", "CS", CourseLevel.BEGINNER, null, 5, 4L),
                adminDetails)).isInstanceOf(BadRequestException.class);

        CourseResponse created = courseService.createCourse(
                new CreateCourseRequest("cs-101", "Spring 4", "Full description here", "Backend", CourseLevel.ADVANCED, CourseStatus.PUBLISHED, 12, 2L),
                adminDetails);
        assertThat(created.code()).isEqualTo("CS-101");

        Course entity = TestFixtures.course(20L, "CS-101", CourseStatus.DRAFT, trainer);
        when(courseRepository.findById(20L)).thenReturn(Optional.of(entity));
        when(courseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.findEntityById(99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> courseService.updateCourse(20L,
                new UpdateCourseRequest("X", null, null, null, null, null, null), TestFixtures.details(otherTrainer)))
                .isInstanceOf(ForbiddenOperationException.class);

        assertThatThrownBy(() -> courseService.updateCourse(20L,
                new UpdateCourseRequest(null, null, null, null, null, null, 1L), trainerDetails))
                .isInstanceOf(ForbiddenOperationException.class);

        assertThatThrownBy(() -> courseService.updateCourse(20L,
                new UpdateCourseRequest(null, null, null, null, null, null, 4L), adminDetails))
                .isInstanceOf(BadRequestException.class);

        CourseResponse updated = courseService.updateCourse(20L,
                new UpdateCourseRequest("Updated", "Updated Description", "Cloud", CourseLevel.INTERMEDIATE, CourseStatus.PUBLISHED, 20, 2L),
                adminDetails);
        assertThat(updated.title()).isEqualTo("Updated");
        assertThat(courseService.updateCourseStatus(20L, CourseStatus.ARCHIVED, trainerDetails).status())
                .isEqualTo(CourseStatus.ARCHIVED);

        courseService.deleteCourse(20L, trainerDetails);
        verify(courseRepository).delete(entity);
    }
}

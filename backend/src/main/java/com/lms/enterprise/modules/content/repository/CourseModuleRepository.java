package com.lms.enterprise.modules.content.repository;

import com.lms.enterprise.modules.content.model.CourseModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {
    List<CourseModule> findByCourseIdOrderBySortOrderAscIdAsc(Long courseId);
}

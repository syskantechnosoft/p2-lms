package com.lms.enterprise.modules.content.repository;

import com.lms.enterprise.modules.content.model.LessonContent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LessonContentRepository extends JpaRepository<LessonContent, Long> {
    List<LessonContent> findByModuleIdOrderBySortOrderAscIdAsc(Long moduleId);
    long countByModuleCourseId(Long courseId);
}

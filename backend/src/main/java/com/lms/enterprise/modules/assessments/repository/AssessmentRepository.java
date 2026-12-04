package com.lms.enterprise.modules.assessments.repository;

import com.lms.enterprise.modules.assessments.model.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {
    List<Assessment> findByCourseIdOrderByIdAsc(Long courseId);
    List<Assessment> findByCourseIdAndPublishedTrueOrderByIdAsc(Long courseId);
    long countByCourseId(Long courseId);
}

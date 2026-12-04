package com.lms.enterprise.modules.assessments.repository;

import com.lms.enterprise.modules.assessments.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByAssessmentIdOrderByIdAsc(Long assessmentId);
}

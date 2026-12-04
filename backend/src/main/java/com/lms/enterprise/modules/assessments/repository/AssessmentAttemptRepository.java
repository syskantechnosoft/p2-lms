package com.lms.enterprise.modules.assessments.repository;

import com.lms.enterprise.modules.assessments.model.AssessmentAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssessmentAttemptRepository extends JpaRepository<AssessmentAttempt, Long> {
    List<AssessmentAttempt> findByAssessmentIdOrderBySubmittedAtDesc(Long assessmentId);
    List<AssessmentAttempt> findByAssessmentIdAndLearnerIdOrderBySubmittedAtDesc(Long assessmentId, Long learnerId);
    List<AssessmentAttempt> findByLearnerIdOrderBySubmittedAtDesc(Long learnerId);
    List<AssessmentAttempt> findByAssessmentCourseId(Long courseId);
}

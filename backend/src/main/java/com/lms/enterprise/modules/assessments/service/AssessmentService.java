package com.lms.enterprise.modules.assessments.service;

import com.lms.enterprise.common.BadRequestException;
import com.lms.enterprise.common.ForbiddenOperationException;
import com.lms.enterprise.common.ResourceNotFoundException;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.assessments.dto.*;
import com.lms.enterprise.modules.assessments.model.Assessment;
import com.lms.enterprise.modules.assessments.model.AssessmentAttempt;
import com.lms.enterprise.modules.assessments.model.Question;
import com.lms.enterprise.modules.assessments.repository.AssessmentAttemptRepository;
import com.lms.enterprise.modules.assessments.repository.AssessmentRepository;
import com.lms.enterprise.modules.assessments.repository.QuestionRepository;
import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.service.CourseService;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;
import com.lms.enterprise.modules.learners.repository.EnrollmentRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.service.UserService;
import com.lms.enterprise.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;
    private final AssessmentAttemptRepository attemptRepository;
    private final CourseService courseService;
    private final EnrollmentRepository enrollmentRepository;
    private final UserService userService;
    private final AuditLogService auditLogService;

    public AssessmentService(AssessmentRepository assessmentRepository,
                             QuestionRepository questionRepository,
                             AssessmentAttemptRepository attemptRepository,
                             CourseService courseService,
                             EnrollmentRepository enrollmentRepository,
                             UserService userService,
                             AuditLogService auditLogService) {
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.courseService = courseService;
        this.enrollmentRepository = enrollmentRepository;
        this.userService = userService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<AssessmentResponse> listByCourse(Long courseId, CustomUserDetails actor) {
        Course course = courseService.findEntityById(courseId);
        boolean canManage = actor.getRole() == Role.ADMIN
                || (actor.getRole() == Role.TRAINER && course.getTrainer().getId().equals(actor.getId()));

        List<Assessment> assessments = canManage
                ? assessmentRepository.findByCourseIdOrderByIdAsc(courseId)
                : assessmentRepository.findByCourseIdAndPublishedTrueOrderByIdAsc(courseId);

        boolean hideAnswers = !canManage;
        return assessments.stream()
                .map(a -> toResponse(a, hideAnswers))
                .toList();
    }

    @Transactional(readOnly = true)
    public AssessmentResponse getAssessment(Long id, CustomUserDetails actor) {
        Assessment assessment = findEntityById(id);
        boolean canManage = actor.getRole() == Role.ADMIN
                || (actor.getRole() == Role.TRAINER && assessment.getCourse().getTrainer().getId().equals(actor.getId()));
        if (!assessment.isPublished() && !canManage) {
            throw new ForbiddenOperationException("Assessment is not published");
        }
        return toResponse(assessment, !canManage);
    }

    public AssessmentResponse createAssessment(CreateAssessmentRequest request, CustomUserDetails actor) {
        Course course = courseService.findEntityById(request.courseId());
        courseService.assertCanManageCourse(course, actor);

        Assessment assessment = new Assessment();
        assessment.setCourse(course);
        assessment.setTitle(request.title().trim());
        assessment.setDescription(request.description());
        assessment.setPassingScore(request.passingScore() != null ? request.passingScore() : 70);
        assessment.setTimeLimitMinutes(request.timeLimitMinutes() != null ? request.timeLimitMinutes() : 30);
        assessment.setPublished(request.published() != null ? request.published() : true);

        Assessment saved = assessmentRepository.save(assessment);
        saveQuestions(saved, request.questions());

        auditLogService.record(actor.getUsername(), actor.getRole().name(), "CREATE_ASSESSMENT",
                "ASSESSMENT", String.valueOf(saved.getId()), "Created assessment " + saved.getTitle());
        return toResponse(saved, false);
    }

    public void deleteAssessment(Long id, CustomUserDetails actor) {
        Assessment assessment = findEntityById(id);
        courseService.assertCanManageCourse(assessment.getCourse(), actor);
        List<AssessmentAttempt> attempts = attemptRepository.findByAssessmentIdOrderBySubmittedAtDesc(id);
        attemptRepository.deleteAll(attempts);
        List<Question> questions = questionRepository.findByAssessmentIdOrderByIdAsc(id);
        questionRepository.deleteAll(questions);
        assessmentRepository.delete(assessment);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "DELETE_ASSESSMENT",
                "ASSESSMENT", String.valueOf(id), "Deleted assessment " + assessment.getTitle());
    }

    public AttemptResponse submitAssessment(Long assessmentId, SubmitAssessmentRequest request, CustomUserDetails actor) {
        Assessment assessment = findEntityById(assessmentId);
        if (!assessment.isPublished()) {
            throw new BadRequestException("Cannot submit an unpublished assessment");
        }

        if (actor.getRole() == Role.LEARNER) {
            var enrollment = enrollmentRepository.findByLearnerIdAndCourseId(actor.getId(), assessment.getCourse().getId())
                    .orElseThrow(() -> new ForbiddenOperationException("You must be enrolled in this course to take its assessment"));
            if (enrollment.getStatus() == EnrollmentStatus.DROPPED) {
                throw new ForbiddenOperationException("Dropped learners cannot submit assessments");
            }
        }

        List<Question> questions = questionRepository.findByAssessmentIdOrderByIdAsc(assessmentId);
        if (questions.isEmpty()) {
            throw new BadRequestException("Assessment has no questions");
        }

        Map<Long, String> answers = request.answers();
        int totalPoints = 0;
        int earnedPoints = 0;
        for (Question q : questions) {
            totalPoints += q.getPoints();
            String given = answers.get(q.getId());
            if (given != null && given.trim().equalsIgnoreCase(q.getCorrectOption())) {
                earnedPoints += q.getPoints();
            }
        }

        int scorePercent = totalPoints > 0 ? (int) Math.round((earnedPoints * 100.0) / totalPoints) : 0;
        boolean passed = scorePercent >= assessment.getPassingScore();

        User learner = userService.findEntityById(actor.getId());
        AssessmentAttempt attempt = new AssessmentAttempt();
        attempt.setAssessment(assessment);
        attempt.setLearner(learner);
        attempt.setEarnedPoints(earnedPoints);
        attempt.setTotalPoints(totalPoints);
        attempt.setScorePercent(scorePercent);
        attempt.setPassed(passed);
        attempt.setAnswersSummary(answers.entrySet().stream()
                .map(e -> e.getKey() + ":" + e.getValue())
                .collect(Collectors.joining(",")));

        AssessmentAttempt saved = attemptRepository.save(attempt);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "SUBMIT_ASSESSMENT",
                "ASSESSMENT_ATTEMPT", String.valueOf(saved.getId()),
                "Submitted " + assessment.getTitle() + " score=" + scorePercent + "%");
        return AttemptResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AttemptResponse> getMyAttempts(Long assessmentId, CustomUserDetails actor) {
        findEntityById(assessmentId);
        return attemptRepository.findByAssessmentIdAndLearnerIdOrderBySubmittedAtDesc(assessmentId, actor.getId())
                .stream()
                .map(AttemptResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttemptResponse> getAllMyAttempts(CustomUserDetails actor) {
        return attemptRepository.findByLearnerIdOrderBySubmittedAtDesc(actor.getId())
                .stream()
                .map(AttemptResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttemptResponse> getAssessmentAttempts(Long assessmentId, CustomUserDetails actor) {
        Assessment assessment = findEntityById(assessmentId);
        courseService.assertCanManageCourse(assessment.getCourse(), actor);
        return attemptRepository.findByAssessmentIdOrderBySubmittedAtDesc(assessmentId)
                .stream()
                .map(AttemptResponse::from)
                .toList();
    }

    private void saveQuestions(Assessment assessment, List<CreateQuestionRequest> questionRequests) {
        for (CreateQuestionRequest qr : questionRequests) {
            Question q = new Question();
            q.setAssessment(assessment);
            q.setPrompt(qr.prompt().trim());
            q.setOptionA(qr.optionA().trim());
            q.setOptionB(qr.optionB().trim());
            q.setOptionC(qr.optionC().trim());
            q.setOptionD(qr.optionD().trim());
            q.setCorrectOption(qr.correctOption().trim().toUpperCase());
            q.setPoints(qr.points() != null ? qr.points() : 10);
            questionRepository.save(q);
        }
    }

    private Assessment findEntityById(Long id) {
        return assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found with id: " + id));
    }

    private AssessmentResponse toResponse(Assessment assessment, boolean hideAnswers) {
        List<QuestionDto> questions = questionRepository.findByAssessmentIdOrderByIdAsc(assessment.getId())
                .stream()
                .map(q -> QuestionDto.from(q, hideAnswers))
                .toList();
        return AssessmentResponse.from(assessment, questions);
    }
}

package com.resumescreening.service;

import com.resumescreening.dto.AttemptSummary;
import com.resumescreening.dto.QuestionRequest;
import com.resumescreening.dto.QuestionView;
import com.resumescreening.dto.RecruiterAttemptView;
import com.resumescreening.dto.StartTestResponse;
import com.resumescreening.dto.TestRequest;
import com.resumescreening.dto.TestResultResponse;
import com.resumescreening.entity.JobPosting;
import com.resumescreening.entity.Question;
import com.resumescreening.entity.SkillMatch;
import com.resumescreening.entity.Test;
import com.resumescreening.entity.TestAttempt;
import com.resumescreening.entity.User;
import com.resumescreening.exception.ResourceNotFoundException;
import com.resumescreening.repository.JobPostingRepository;
import com.resumescreening.repository.QuestionRepository;
import com.resumescreening.repository.SkillMatchRepository;
import com.resumescreening.repository.TestAttemptRepository;
import com.resumescreening.repository.TestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class TestService {

    private final TestRepository testRepository;
    private final QuestionRepository questionRepository;
    private final TestAttemptRepository attemptRepository;
    private final JobPostingRepository jobRepository;
    private final SkillMatchRepository matchRepository;
    private final NotificationService notificationService;

    public TestService(TestRepository testRepository,
                       QuestionRepository questionRepository,
                       TestAttemptRepository attemptRepository,
                       JobPostingRepository jobRepository,
                       SkillMatchRepository matchRepository,
                       NotificationService notificationService) {
        this.testRepository = testRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.jobRepository = jobRepository;
        this.matchRepository = matchRepository;
        this.notificationService = notificationService;
    }

    /** Ensures the test's job was posted by the given recruiter. */
    private void assertJobOwner(User recruiter, Test test) {
        JobPosting job = test.getJob();
        if (job.getCreatedBy() == null || !job.getCreatedBy().getId().equals(recruiter.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This test belongs to another recruiter");
        }
    }

    private void assertJobOwner(User recruiter, JobPosting job) {
        if (job.getCreatedBy() == null || !job.getCreatedBy().getId().equals(recruiter.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This job belongs to another recruiter");
        }
    }

    // ---------- Recruiter: test & question CRUD (own jobs only) ----------

    @Transactional
    public Test createTest(TestRequest req, User recruiter) {
        JobPosting job = jobRepository.findById(req.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("JobPosting", "id", req.jobId()));
        assertJobOwner(recruiter, job);
        Test test = new Test();
        test.setJob(job);
        test.setTitle(req.title());
        test.setDurationMinutes(req.durationMinutes());
        test.setCutoffMarks(req.cutoffMarks());
        test.setTotalMarks(req.totalMarks());
        return testRepository.save(test);
    }

    @Transactional
    public Test updateTest(Long id, TestRequest req, User recruiter) {
        Test test = getTestForRecruiter(id, recruiter);
        JobPosting job = jobRepository.findById(req.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("JobPosting", "id", req.jobId()));
        assertJobOwner(recruiter, job);
        test.setJob(job);
        test.setTitle(req.title());
        test.setDurationMinutes(req.durationMinutes());
        test.setCutoffMarks(req.cutoffMarks());
        test.setTotalMarks(req.totalMarks());
        return testRepository.save(test);
    }

    @Transactional
    public void deleteTest(Long id, User recruiter) {
        Test test = getTestForRecruiter(id, recruiter);
        attemptRepository.findByTestId(id).forEach(attemptRepository::delete);
        questionRepository.findByTestId(id).forEach(questionRepository::delete);
        testRepository.delete(test);
    }

    /** Tests belonging to one recruiter's jobs — never another recruiter's. */
    public List<Test> listTestsForRecruiter(User recruiter) {
        return testRepository.findAll().stream()
                .filter(t -> t.getJob().getCreatedBy() != null
                        && t.getJob().getCreatedBy().getId().equals(recruiter.getId()))
                .toList();
    }

    public Test getTestForRecruiter(Long id, User recruiter) {
        Test test = getTest(id);
        assertJobOwner(recruiter, test);
        return test;
    }

    public Test getTest(Long id) {
        return testRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Test", "id", id));
    }

    // ---------- Recruiter: question CRUD (own tests only) ----------

    @Transactional
    public Question addQuestion(Long testId, QuestionRequest req, User recruiter) {
        Test test = getTestForRecruiter(testId, recruiter);
        Question q = new Question();
        applyQuestionRequest(q, req);
        q.setTest(test);
        return questionRepository.save(q);
    }

    @Transactional
    public Question updateQuestion(Long questionId, QuestionRequest req, User recruiter) {
        Question q = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question", "id", questionId));
        assertJobOwner(recruiter, q.getTest());
        applyQuestionRequest(q, req);
        return questionRepository.save(q);
    }

    @Transactional
    public void deleteQuestion(Long questionId, User recruiter) {
        Question q = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question", "id", questionId));
        assertJobOwner(recruiter, q.getTest());
        questionRepository.delete(q);
    }

    public List<Question> listQuestions(Long testId, User recruiter) {
        Test test = getTestForRecruiter(testId, recruiter);
        return questionRepository.findByTestId(test.getId());
    }

    private void applyQuestionRequest(Question q, QuestionRequest req) {
        q.setText(req.text());
        q.setOptionA(req.optionA());
        q.setOptionB(req.optionB());
        q.setOptionC(req.optionC());
        q.setOptionD(req.optionD());
        q.setCorrectOption(req.correctOption().toUpperCase());
        q.setMarks(req.marks() <= 0 ? 1.0 : req.marks());
    }

    // ---------- Student: take test ----------

    /** Starts an attempt and returns the questions WITHOUT correct answers.
     *  Only students shortlisted for the test's job may start it, and each
     *  student gets exactly ONE attempt per test (starting counts — this blocks
     *  "preview then retake" plagiarism). */
    @Transactional
    public StartTestResponse startAttempt(User student, Long testId) {
        Test test = getTest(testId);
        boolean shortlisted = matchRepository.findByJobAndStudent(test.getJob(), student)
                .map(SkillMatch::isShortlisted)
                .orElse(false);
        if (!shortlisted) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You need to be shortlisted for this job before taking its test");
        }
        if (!attemptRepository.findByStudentIdAndTestId(student.getId(), testId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You have already attempted this test — only one attempt is allowed");
        }
        List<Question> questions = questionRepository.findByTestId(testId);
        if (questions.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This test has no questions yet");
        }
        TestAttempt attempt = new TestAttempt();
        attempt.setTest(test);
        attempt.setStudent(student);
        attempt.setStartedAt(LocalDateTime.now());
        attempt.setSubmitted(false);
        attemptRepository.save(attempt);

        List<QuestionView> views = questions.stream()
                .map(q -> new QuestionView(q.getId(), q.getText(), q.getOptionA(),
                        q.getOptionB(), q.getOptionC(), q.getOptionD(), q.getMarks()))
                .toList();
        return new StartTestResponse(attempt.getId(), test.getTitle(), test.getDurationMinutes(),
                attempt.getStartedAt().plusMinutes(test.getDurationMinutes()), views);
    }

    /** Grades an attempt. Rejects submissions after the test's duration has elapsed. */
    @Transactional
    public TestResultResponse submitAttempt(User student, Long attemptId, Map<Long, String> answers) {
        TestAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("TestAttempt", "id", attemptId));
        if (!attempt.getStudent().getId().equals(student.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This attempt belongs to another student");
        }
        if (attempt.isSubmitted()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This attempt was already submitted");
        }
        Test test = attempt.getTest();
        LocalDateTime deadline = attempt.getStartedAt().plusMinutes(test.getDurationMinutes());
        if (LocalDateTime.now().isAfter(deadline)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Time is up — the attempt exceeded the " + test.getDurationMinutes() + "-minute duration");
        }

        double score = 0.0;
        int answered = 0;
        List<Question> questions = questionRepository.findByTestId(test.getId());
        for (Question q : questions) {
            String given = answers == null ? null : answers.get(q.getId());
            if (given != null && !given.trim().isEmpty()) {
                answered++;
            }
            if (given != null && given.trim().equalsIgnoreCase(q.getCorrectOption())) {
                score += q.getMarks();
            }
        }
        score = Math.round(score * 100.0) / 100.0;

        attempt.setScore(score);
        attempt.setPassed(score >= test.getCutoffMarks());
        attempt.setAnsweredQuestions(answered);
        attempt.setTotalQuestions(questions.size());
        attempt.setSubmitted(true);
        attempt.setSubmittedAt(LocalDateTime.now());
        attemptRepository.save(attempt);

        return new TestResultResponse(attempt.getId(), test.getId(), test.getTitle(),
                answered, questions.size());
    }

    public List<AttemptSummary> myAttempts(User student) {
        return attemptRepository.findByStudentOrderByStartedAtDesc(student).stream()
                .map(a -> new AttemptSummary(a.getId(), a.getTest().getId(), a.getTest().getTitle(),
                        a.getAnsweredQuestions(), a.getTotalQuestions(),
                        a.isSubmitted(), a.getSubmittedAt()))
                .toList();
    }

    // ---------- Recruiter: results (own tests only) ----------

    public List<RecruiterAttemptView> resultsForTest(Long testId, User recruiter) {
        Test test = getTestForRecruiter(testId, recruiter);
        return attemptRepository.findByTestId(testId).stream()
                .filter(TestAttempt::isSubmitted)
                .map(a -> new RecruiterAttemptView(
                        a.getId(), a.getStudent().getId(), a.getStudent().getName(),
                        a.getScore(), test.getTotalMarks(), test.getCutoffMarks(),
                        a.isPassed(), a.isSubmitted(), a.isResultNotified()))
                .toList();
    }

    /**
     * Recruiter-reviewed per-student send: notifies the student of their test
     * result. Idempotent — an already-notified attempt is not re-notified.
     * Returns true if a notification was sent.
     */
    @Transactional
    public boolean notifyResult(User recruiter, Long attemptId) {
        TestAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("TestAttempt", "id", attemptId));
        Test test = attempt.getTest();
        assertJobOwner(recruiter, test);
        if (!attempt.isSubmitted()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This attempt has not been submitted yet");
        }
        if (attempt.isResultNotified()) {
            return false;
        }
        String jobTitle = test.getJob().getTitle();
        String studentName = attempt.getStudent().getName();
        if (attempt.isPassed()) {
            notificationService.notify(
                    attempt.getStudent(),
                    NotificationService.TEST_PASSED,
                    "Test result: you passed! ✅",
                    "Congratulations " + studentName + "! You have successfully passed the '" +
                            test.getTitle() + "' assessment for the '" + jobTitle + "' position with a " +
                            "score of " + attempt.getScore() + " out of " + test.getTotalMarks() + ". " +
                            "Your performance was impressive. Our recruitment team will review your profile " +
                            "and contact you shortly regarding the next steps in the hiring process. " +
                            "We wish you the very best!",
                    "/student");
        } else {
            notificationService.notify(
                    attempt.getStudent(),
                    NotificationService.TEST_FAILED,
                    "Test result",
                    "Hello " + studentName + ", thank you for your time and effort in attempting the '" +
                            test.getTitle() + "' assessment for the '" + jobTitle + "' position. You scored " +
                            attempt.getScore() + " out of " + test.getTotalMarks() +
                            ". Unfortunately you did not clear the cutoff this time. We genuinely appreciate " +
                            "your interest — please keep building your skills and apply to our future openings. " +
                            "We wish you success in your job search!",
                    "/student");
        }
        attempt.setResultNotified(true);
        attemptRepository.save(attempt);
        return true;
    }
}

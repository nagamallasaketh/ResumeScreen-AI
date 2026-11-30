package com.resumescreening.controller;

import com.resumescreening.dto.JobPostingRequest;
import com.resumescreening.dto.JobStats;
import com.resumescreening.dto.QuestionRequest;
import com.resumescreening.dto.RankingEntry;
import com.resumescreening.dto.RecruiterAttemptView;
import com.resumescreening.dto.TestRequest;
import com.resumescreening.entity.JobPosting;
import com.resumescreening.entity.Question;
import com.resumescreening.entity.Test;
import com.resumescreening.entity.User;
import com.resumescreening.exception.ResourceNotFoundException;
import com.resumescreening.repository.UserRepository;
import com.resumescreening.service.JobService;
import com.resumescreening.service.TestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recruiter")
public class RecruiterController {

    private final JobService jobService;
    private final TestService testService;
    private final UserRepository userRepository;

    public RecruiterController(JobService jobService,
                               TestService testService,
                               UserRepository userRepository) {
        this.jobService = jobService;
        this.testService = testService;
        this.userRepository = userRepository;
    }

    private User currentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", auth.getName()));
    }

    // ---------- Job postings (own jobs only) ----------

    @GetMapping("/jobs")
    public ResponseEntity<List<Map<String, Object>>> listJobs(Authentication auth) {
        return ResponseEntity.ok(jobService.listJobsByRecruiter(currentUser(auth)).stream()
                .map(this::jobSummary).toList());
    }

    @GetMapping("/jobs/{id}")
    public ResponseEntity<Map<String, Object>> getJob(Authentication auth, @PathVariable Long id) {
        return ResponseEntity.ok(jobDetail(jobService.getJobForRecruiter(id, currentUser(auth))));
    }

    @PostMapping("/jobs")
    public ResponseEntity<Map<String, Object>> createJob(Authentication auth,
                                                        @Valid @RequestBody JobPostingRequest req) {
        JobPosting job = jobService.createJob(req, currentUser(auth));
        return ResponseEntity.status(HttpStatus.CREATED).body(jobDetail(job));
    }

    @PutMapping("/jobs/{id}")
    public ResponseEntity<Map<String, Object>> updateJob(Authentication auth, @PathVariable Long id,
                                                        @Valid @RequestBody JobPostingRequest req) {
        JobPosting existing = jobService.getJobForRecruiter(id, currentUser(auth));
        return ResponseEntity.ok(jobDetail(jobService.updateJob(existing.getId(), req)));
    }

    @DeleteMapping("/jobs/{id}")
    public ResponseEntity<Void> deleteJob(Authentication auth, @PathVariable Long id) {
        jobService.getJobForRecruiter(id, currentUser(auth));
        jobService.deleteJob(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/jobs/{id}/rankings")
    public ResponseEntity<List<RankingEntry>> rankings(Authentication auth, @PathVariable Long id) {
        jobService.getJobForRecruiter(id, currentUser(auth));
        return ResponseEntity.ok(jobService.getRankings(id));
    }

    /** Recruiter-reviewed bulk send of "you are shortlisted" notifications. */
    @PostMapping("/jobs/{id}/notify-shortlisted")
    public ResponseEntity<Map<String, Object>> notifyShortlisted(Authentication auth, @PathVariable Long id) {
        return ResponseEntity.ok(jobService.notifyShortlisted(id, currentUser(auth)));
    }

    /** Per-job funnel stats: applied → shortlisted → attempted. */
    @GetMapping("/jobs/{id}/stats")
    public ResponseEntity<JobStats> jobStats(Authentication auth, @PathVariable Long id) {
        return ResponseEntity.ok(jobService.jobStats(id, currentUser(auth)));
    }

    // ---------- Tests (own jobs' tests only) ----------

    @GetMapping("/tests")
    public ResponseEntity<List<Map<String, Object>>> listTests(Authentication auth) {
        return ResponseEntity.ok(testService.listTestsForRecruiter(currentUser(auth)).stream()
                .map(this::testSummary).toList());
    }

    @PostMapping("/tests")
    public ResponseEntity<Map<String, Object>> createTest(Authentication auth,
                                                         @Valid @RequestBody TestRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(testSummary(testService.createTest(req, currentUser(auth))));
    }

    @PutMapping("/tests/{id}")
    public ResponseEntity<Map<String, Object>> updateTest(Authentication auth, @PathVariable Long id,
                                                         @Valid @RequestBody TestRequest req) {
        return ResponseEntity.ok(testSummary(testService.updateTest(id, req, currentUser(auth))));
    }

    @DeleteMapping("/tests/{id}")
    public ResponseEntity<Void> deleteTest(Authentication auth, @PathVariable Long id) {
        testService.deleteTest(id, currentUser(auth));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tests/{id}/questions")
    public ResponseEntity<List<Map<String, Object>>> listQuestions(Authentication auth, @PathVariable Long id) {
        return ResponseEntity.ok(testService.listQuestions(id, currentUser(auth)).stream()
                .map(this::questionAdmin).toList());
    }

    @PostMapping("/tests/{id}/questions")
    public ResponseEntity<Map<String, Object>> addQuestion(Authentication auth, @PathVariable Long id,
                                                          @Valid @RequestBody QuestionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(questionAdmin(testService.addQuestion(id, req, currentUser(auth))));
    }

    @PutMapping("/questions/{questionId}")
    public ResponseEntity<Map<String, Object>> updateQuestion(Authentication auth,
                                                             @PathVariable Long questionId,
                                                             @Valid @RequestBody QuestionRequest req) {
        return ResponseEntity.ok(questionAdmin(testService.updateQuestion(questionId, req, currentUser(auth))));
    }

    @DeleteMapping("/questions/{questionId}")
    public ResponseEntity<Void> deleteQuestion(Authentication auth, @PathVariable Long questionId) {
        testService.deleteQuestion(questionId, currentUser(auth));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tests/{id}/results")
    public ResponseEntity<List<RecruiterAttemptView>> testResults(Authentication auth, @PathVariable Long id) {
        return ResponseEntity.ok(testService.resultsForTest(id, currentUser(auth)));
    }

    /** Recruiter-reviewed per-student send of the pass/fail result message. */
    @PostMapping("/attempts/{attemptId}/notify-result")
    public ResponseEntity<Map<String, Object>> notifyResult(Authentication auth, @PathVariable Long attemptId) {
        boolean sent = testService.notifyResult(currentUser(auth), attemptId);
        return ResponseEntity.ok(Map.of("notified", sent));
    }

    // ---------- view helpers ----------

    private Map<String, Object> jobSummary(JobPosting j) {
        return Map.of(
                "id", j.getId(),
                "title", j.getTitle(),
                "companyName", j.getCompanyName() == null ? "" : j.getCompanyName(),
                "requiredSkills", j.getRequiredSkills() == null ? "" : j.getRequiredSkills(),
                "shortlistThreshold", j.getShortlistThreshold(),
                "location", j.getLocation() == null ? "" : j.getLocation(),
                "mapLink", j.getMapLink() == null ? "" : j.getMapLink());
    }

    private Map<String, Object> jobDetail(JobPosting j) {
        return Map.of(
                "id", j.getId(),
                "title", j.getTitle(),
                "companyName", j.getCompanyName() == null ? "" : j.getCompanyName(),
                "description", j.getDescription() == null ? "" : j.getDescription(),
                "requiredSkills", j.getRequiredSkills() == null ? "" : j.getRequiredSkills(),
                "shortlistThreshold", j.getShortlistThreshold(),
                "location", j.getLocation() == null ? "" : j.getLocation(),
                "mapLink", j.getMapLink() == null ? "" : j.getMapLink(),
                "createdBy", j.getCreatedBy() == null ? "" : j.getCreatedBy().getName());
    }

    private Map<String, Object> testSummary(Test t) {
        return Map.of(
                "id", t.getId(),
                "title", t.getTitle(),
                "jobId", t.getJob().getId(),
                "jobTitle", t.getJob().getTitle(),
                "durationMinutes", t.getDurationMinutes(),
                "cutoffMarks", t.getCutoffMarks(),
                "totalMarks", t.getTotalMarks());
    }

    private Map<String, Object> questionAdmin(Question q) {
        return Map.of(
                "id", q.getId(),
                "text", q.getText(),
                "optionA", q.getOptionA(),
                "optionB", q.getOptionB(),
                "optionC", q.getOptionC(),
                "optionD", q.getOptionD(),
                "correctOption", q.getCorrectOption(),
                "marks", q.getMarks());
    }
}

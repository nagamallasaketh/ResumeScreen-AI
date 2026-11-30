package com.resumescreening.controller;

import com.resumescreening.dto.ApplyRequest;
import com.resumescreening.dto.AttemptSummary;
import com.resumescreening.dto.JobMatchResponse;
import com.resumescreening.dto.NotificationDto;
import com.resumescreening.dto.ProfileRequest;
import com.resumescreening.dto.ProfileResponse;
import com.resumescreening.dto.ResumeTextRequest;
import com.resumescreening.dto.StartTestResponse;
import com.resumescreening.dto.SubmitTestRequest;
import com.resumescreening.dto.TestResultResponse;
import com.resumescreening.entity.Test;
import com.resumescreening.entity.User;
import com.resumescreening.exception.ResourceNotFoundException;
import com.resumescreening.repository.UserRepository;
import com.resumescreening.service.NotificationService;
import com.resumescreening.service.ResumeParserService;
import com.resumescreening.service.StudentService;
import com.resumescreening.service.TestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;
    private final ResumeParserService resumeParserService;
    private final TestService testService;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public StudentController(StudentService studentService,
                             ResumeParserService resumeParserService,
                             TestService testService,
                             UserRepository userRepository,
                             NotificationService notificationService) {
        this.studentService = studentService;
        this.resumeParserService = resumeParserService;
        this.testService = testService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    private User currentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", auth.getName()));
    }

    // ---------- Profile ----------

    @GetMapping("/me")
    public ResponseEntity<ProfileResponse> getMyProfile(Authentication auth) {
        return ResponseEntity.ok(studentService.getProfile(currentUser(auth)));
    }

    @PutMapping("/me")
    public ResponseEntity<ProfileResponse> updateMyProfile(Authentication auth,
                                                           @RequestBody ProfileRequest req) {
        return ResponseEntity.ok(studentService.updateProfile(currentUser(auth), req));
    }

    // ---------- Resume ----------

    @PostMapping("/me/resume")
    public ResponseEntity<ProfileResponse> uploadResumeText(Authentication auth,
                                                           @Valid @RequestBody ResumeTextRequest req) {
        return ResponseEntity.ok(studentService.saveResumeText(currentUser(auth), req.resumeText()));
    }

    @PostMapping(value = "/me/resume/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProfileResponse> uploadResumeFile(Authentication auth,
                                                           @RequestParam("file") MultipartFile file) {
        String text = resumeParserService.extractText(file);
        return ResponseEntity.ok(studentService.saveResumeText(currentUser(auth), text));
    }

    // ---------- Matching ----------

    @PostMapping("/me/analyze/{jobId}")
    public ResponseEntity<JobMatchResponse> analyzeForJob(Authentication auth,
                                                         @PathVariable Long jobId) {
        return ResponseEntity.ok(studentService.analyze(currentUser(auth), jobId));
    }

    @GetMapping("/jobs")
    public ResponseEntity<List<JobMatchResponse>> myJobMatches(Authentication auth) {
        return ResponseEntity.ok(studentService.myJobs(currentUser(auth)));
    }

    // ---------- Tests (only for jobs the student is shortlisted for) ----------

    @GetMapping("/tests")
    public ResponseEntity<List<Map<String, Object>>> availableTests(Authentication auth) {
        List<Map<String, Object>> out = studentService.eligibleTests(currentUser(auth)).stream()
                .map(this::testSummary)
                .toList();
        return ResponseEntity.ok(out);
    }

    @PostMapping("/tests/{testId}/start")
    public ResponseEntity<StartTestResponse> startTest(Authentication auth,
                                                      @PathVariable Long testId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(testService.startAttempt(currentUser(auth), testId));
    }

    @PostMapping("/attempts/{attemptId}/submit")
    public ResponseEntity<TestResultResponse> submitAttempt(Authentication auth,
                                                           @PathVariable Long attemptId,
                                                           @RequestBody SubmitTestRequest req) {
        return ResponseEntity.ok(testService.submitAttempt(
                currentUser(auth), attemptId, req == null ? null : req.answers()));
    }

    @GetMapping("/me/attempts")
    public ResponseEntity<List<AttemptSummary>> myAttempts(Authentication auth) {
        return ResponseEntity.ok(testService.myAttempts(currentUser(auth)));
    }

    // ---------- Applications ----------

    @PostMapping("/jobs/{jobId}/apply")
    public ResponseEntity<JobMatchResponse> applyForJob(Authentication auth,
                                                        @PathVariable Long jobId,
                                                        @Valid @RequestBody ApplyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentService.applyForJob(currentUser(auth), jobId, req));
    }

    @GetMapping("/me/applications")
    public ResponseEntity<List<Map<String, Object>>> myApplications(Authentication auth) {
        return ResponseEntity.ok(studentService.myApplications(currentUser(auth)));
    }

    // ---------- Notifications ----------

    @GetMapping("/me/notifications")
    public ResponseEntity<List<NotificationDto>> myNotifications(Authentication auth) {
        return ResponseEntity.ok(notificationService.listFor(currentUser(auth)));
    }

    @GetMapping("/me/notifications/unread-count")
    public ResponseEntity<Map<String, Object>> unreadCount(Authentication auth) {
        return ResponseEntity.ok(Map.of("unread", notificationService.unreadCount(currentUser(auth))));
    }

    @PostMapping("/me/notifications/{id}/read")
    public ResponseEntity<Void> markNotificationRead(Authentication auth, @PathVariable Long id) {
        notificationService.markRead(currentUser(auth), id);
        return ResponseEntity.noContent().build();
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
}

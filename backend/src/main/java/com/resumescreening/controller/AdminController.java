package com.resumescreening.controller;

import com.resumescreening.dto.OverviewStats;
import com.resumescreening.dto.UserSummary;
import com.resumescreening.entity.Role;
import com.resumescreening.entity.StudentProfile;
import com.resumescreening.repository.JobPostingRepository;
import com.resumescreening.repository.SkillMatchRepository;
import com.resumescreening.repository.StudentProfileRepository;
import com.resumescreening.repository.TestAttemptRepository;
import com.resumescreening.repository.TestRepository;
import com.resumescreening.repository.UserRepository;
import com.resumescreening.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final JobPostingRepository jobRepository;
    private final TestRepository testRepository;
    private final TestAttemptRepository attemptRepository;
    private final SkillMatchRepository matchRepository;
    private final StudentProfileRepository profileRepository;

    public AdminController(UserService userService,
                           UserRepository userRepository,
                           JobPostingRepository jobRepository,
                           TestRepository testRepository,
                           TestAttemptRepository attemptRepository,
                           SkillMatchRepository matchRepository,
                           StudentProfileRepository profileRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.testRepository = testRepository;
        this.attemptRepository = attemptRepository;
        this.matchRepository = matchRepository;
        this.profileRepository = profileRepository;
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserSummary>> listUsers() {
        return ResponseEntity.ok(userService.listUsers());
    }

    @GetMapping("/overview")
    public ResponseEntity<OverviewStats> overview() {
        return ResponseEntity.ok(new OverviewStats(
                userRepository.count(),
                userRepository.findByRole(Role.STUDENT).size(),
                userRepository.findByRole(Role.RECRUITER).size(),
                jobRepository.count(),
                testRepository.count(),
                attemptRepository.count(),
                matchRepository.countByAppliedTrue(),
                matchRepository.countByAppliedTrueAndShortlistedTrue(),
                attemptRepository.countBySubmittedTrueAndPassedTrue()));
    }

    /** Every student with profile details and application funnel counts. */
    @GetMapping("/students")
    public ResponseEntity<List<Map<String, Object>>> students() {
        List<Map<String, Object>> out = userRepository.findByRole(Role.STUDENT).stream()
                .map(u -> {
                    StudentProfile p = profileRepository.findByUser(u).orElse(null);
                    long applied = matchRepository.findByStudent(u).stream()
                            .filter(m -> m.isApplied()).count();
                    long shortlisted = matchRepository.findByStudent(u).stream()
                            .filter(m -> m.isApplied() && m.isShortlisted()).count();
                    Map<String, Object> row = new java.util.LinkedHashMap<>();
                    row.put("id", u.getId());
                    row.put("name", u.getName());
                    row.put("email", u.getEmail());
                    row.put("phone", p == null || p.getPhone() == null ? "" : p.getPhone());
                    row.put("college", p == null || p.getCollege() == null ? "" : p.getCollege());
                    row.put("course", p == null || p.getDegree() == null ? "" : p.getDegree());
                    row.put("graduationYear", p == null || p.getGraduationYear() == null ? "" : String.valueOf(p.getGraduationYear()));
                    row.put("cgpa", p == null || p.getCgpa() == null ? "" : String.valueOf(p.getCgpa()));
                    row.put("resumePresent", p != null && p.getResumeText() != null && !p.getResumeText().isBlank());
                    row.put("applied", applied);
                    row.put("shortlisted", shortlisted);
                    return row;
                })
                .toList();
        return ResponseEntity.ok(out);
    }

    /** Every recruiter with their job-posting count. */
    @GetMapping("/recruiters")
    public ResponseEntity<List<Map<String, Object>>> recruiters() {
        List<Map<String, Object>> out = userRepository.findByRole(Role.RECRUITER).stream()
                .map(u -> Map.<String, Object>of(
                        "id", u.getId(),
                        "name", u.getName(),
                        "email", u.getEmail(),
                        "jobsPosted", jobRepository.findByCreatedByOrderByCreatedAtDesc(u).size()))
                .toList();
        return ResponseEntity.ok(out);
    }

    /** Every job with recruiter, location and funnel counts. */
    @GetMapping("/jobs")
    public ResponseEntity<List<Map<String, Object>>> jobs() {
        List<Map<String, Object>> out = jobRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(j -> {
                    long applied = matchRepository.findByJobAndAppliedTrueOrderByMatchScoreDesc(j).size();
                    long shortlisted = matchRepository.findByJobAndAppliedTrueOrderByMatchScoreDesc(j)
                            .stream().filter(m -> m.isShortlisted()).count();
                    return Map.<String, Object>of(
                            "id", j.getId(),
                            "title", j.getTitle(),
                            "recruiter", j.getCreatedBy() == null ? "" : j.getCreatedBy().getName(),
                            "location", j.getLocation() == null ? "" : j.getLocation(),
                            "threshold", j.getShortlistThreshold(),
                            "applied", applied,
                            "shortlisted", shortlisted);
                })
                .toList();
        return ResponseEntity.ok(out);
    }
}

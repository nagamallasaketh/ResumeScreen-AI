package com.resumescreening.service;

import com.resumescreening.dto.ApplyRequest;
import com.resumescreening.dto.JobMatchResponse;
import com.resumescreening.dto.ProfileRequest;
import com.resumescreening.dto.ProfileResponse;
import com.resumescreening.entity.JobPosting;
import com.resumescreening.entity.SkillMatch;
import com.resumescreening.entity.StudentProfile;
import com.resumescreening.entity.User;
import com.resumescreening.exception.ResourceNotFoundException;
import com.resumescreening.repository.JobPostingRepository;
import com.resumescreening.repository.SkillMatchRepository;
import com.resumescreening.repository.StudentProfileRepository;
import com.resumescreening.repository.TestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class StudentService {

    private final StudentProfileRepository profileRepository;
    private final JobPostingRepository jobRepository;
    private final JobService jobService;
    private final SkillExtractorService extractor;
    private final MatchScoringService scoringService;
    private final SkillMatchRepository matchRepository;
    private final TestRepository testRepository;

    public StudentService(StudentProfileRepository profileRepository,
                          JobPostingRepository jobRepository,
                          JobService jobService,
                          SkillExtractorService extractor,
                          MatchScoringService scoringService,
                          SkillMatchRepository matchRepository,
                          TestRepository testRepository) {
        this.profileRepository = profileRepository;
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.extractor = extractor;
        this.scoringService = scoringService;
        this.matchRepository = matchRepository;
        this.testRepository = testRepository;
    }

    public ProfileResponse getProfile(User user) {
        StudentProfile profile = profileRepository.findByUser(user)
                .orElseGet(() -> createEmptyProfile(user));
        String resume = profile.getResumeText();
        List<String> skills = resume == null ? List.of()
                : new ArrayList<>(extractor.extractSkills(resume));
        return new ProfileResponse(
                user.getName(), user.getEmail(), profile.getPhone(),
                profile.getCollege(), profile.getDegree(), profile.getGraduationYear(),
                profile.getCgpa(), resume != null && !resume.isBlank(), skills);
    }

    @Transactional
    public ProfileResponse updateProfile(User user, ProfileRequest req) {
        StudentProfile profile = profileRepository.findByUser(user)
                .orElseGet(() -> createEmptyProfile(user));
        profile.setPhone(req.phone());
        profile.setCollege(req.college());
        profile.setDegree(req.degree());
        profile.setGraduationYear(req.graduationYear());
        profile.setCgpa(req.cgpa());
        profileRepository.save(profile);
        return getProfile(user);
    }

    /** Stores resume text (pasted or parsed from an uploaded file) and re-scores applied jobs. */
    @Transactional
    public ProfileResponse saveResumeText(User user, String resumeText) {
        StudentProfile profile = profileRepository.findByUser(user)
                .orElseGet(() -> createEmptyProfile(user));
        profile.setResumeText(resumeText);
        profileRepository.save(profile);
        jobService.recomputeMatchesForStudent(user);
        return getProfile(user);
    }

    /**
     * Explicit job application. Snapshots the applicant's contact/academic
     * details, runs the AI match for this job, and flags shortlisted when the
     * score clears the job's threshold.
     */
    @Transactional
    public JobMatchResponse applyForJob(User user, Long jobId, ApplyRequest req) {
        JobPosting job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("JobPosting", "id", jobId));

        StudentProfile profile = profileRepository.findByUser(user)
                .orElseGet(() -> createEmptyProfile(user));
        if (req.phone() != null) profile.setPhone(req.phone().trim());
        if (req.course() != null) profile.setDegree(req.course().trim());
        if (req.cgpa() != null) profile.setCgpa(req.cgpa());
        if (req.resumeText() != null && !req.resumeText().isBlank()) {
            profile.setResumeText(req.resumeText());
        }
        profileRepository.save(profile);

        // Resume is mandatory: an application must carry the resume to the company.
        String resume = profile.getResumeText();
        if (resume == null || resume.isBlank()) {
            throw new IllegalArgumentException("Please attach your resume to apply for this job.");
        }

        SkillMatch match = matchRepository.findByJobAndStudent(job, user)
                .orElseGet(SkillMatch::new);
        match.setJob(job);
        match.setStudent(user);
        match.setApplied(true);
        match.setApplicantName(req.name().trim());
        match.setApplicantPhone(req.phone().trim());
        match.setApplicantEmail(req.email().trim().toLowerCase());
        match.setApplicantCgpa(req.cgpa());
        match.setApplicantCourse(req.course() == null ? null : req.course().trim());
        match.setAppliedAt(LocalDateTime.now());

        MatchScoringService.MatchResult result = scoreFor(job, profile.getResumeText());
        match.setMatchScore(result.score());
        match.setMatchedSkills(String.join(", ", result.matchedSkills()));
        match.setShortlisted(result.score() >= job.getShortlistThreshold());
        match.setUpdatedAt(LocalDateTime.now());
        matchRepository.save(match);

        return toJobMatchResponse(job, result, true);
    }

    /** Fresh on-demand analysis of the student's resume against one job. */
    public JobMatchResponse analyze(User user, Long jobId) {
        JobPosting job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("JobPosting", "id", jobId));
        StudentProfile profile = profileRepository.findByUser(user).orElse(null);
        String resume = profile == null ? null : profile.getResumeText();
        MatchScoringService.MatchResult result = scoreFor(job, resume);
        boolean applied = matchRepository.findByJobAndStudent(job, user)
                .map(SkillMatch::isApplied).orElse(false);
        return toJobMatchResponse(job, result, applied);
    }

    /**
     * All jobs. Match details are only computed for jobs the student applied
     * for — merely uploading a resume does not put a student in the race.
     */
    public List<JobMatchResponse> myJobs(User user) {
        List<JobMatchResponse> out = new ArrayList<>();
        for (JobPosting job : jobRepository.findAllByOrderByCreatedAtDesc()) {
            boolean applied = matchRepository.findByJobAndStudent(job, user)
                    .map(SkillMatch::isApplied).orElse(false);
            if (applied) {
                out.add(analyze(user, job.getId()));
            } else {
                out.add(new JobMatchResponse(
                        job.getId(), job.getTitle(),
                        job.getCompanyName() == null ? "" : job.getCompanyName(),
                        job.getDescription(),
                        job.getRequiredSkills(),
                        job.getLocation() == null ? "" : job.getLocation(),
                        job.getMapLink() == null ? "" : job.getMapLink(),
                        false, 0.0, List.of(), List.of(), false));
            }
        }
        return out;
    }

    /** Jobs this student applied for, newest first. */
    public List<Map<String, Object>> myApplications(User user) {
        return matchRepository.findByStudent(user).stream()
                .filter(SkillMatch::isApplied)
                .sorted(Comparator.comparing(SkillMatch::getAppliedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(m -> Map.<String, Object>of(
                        "jobId", m.getJob().getId(),
                        "jobTitle", m.getJob().getTitle(),
                        "appliedAt", m.getAppliedAt() == null ? "" : m.getAppliedAt().toString(),
                        "matchScore", m.getMatchScore(),
                        "shortlisted", m.isShortlisted()))
                .toList();
    }

    private MatchScoringService.MatchResult scoreFor(JobPosting job, String resume) {
        List<String> required = extractor.parseRequiredSkills(job.getRequiredSkills());
        String jobText = (job.getTitle() == null ? "" : job.getTitle()) + " "
                + (job.getDescription() == null ? "" : job.getDescription()) + " "
                + String.join(", ", required);
        if (resume == null || resume.isBlank()) {
            return new MatchScoringService.MatchResult(0.0, List.of(), required);
        }
        return scoringService.computeMatch(required, jobText, resume, jobService.buildCorpus());
    }

    private JobMatchResponse toJobMatchResponse(JobPosting job, MatchScoringService.MatchResult result,
                                               boolean applied) {
        return new JobMatchResponse(
                job.getId(), job.getTitle(),
                job.getCompanyName() == null ? "" : job.getCompanyName(),
                job.getDescription(),
                job.getRequiredSkills(),
                job.getLocation() == null ? "" : job.getLocation(),
                job.getMapLink() == null ? "" : job.getMapLink(),
                applied,
                result.score(), result.matchedSkills(), result.missingSkills(),
                applied && result.score() >= job.getShortlistThreshold());
    }

    /**
     * Tests the student is allowed to see: only tests belonging to jobs they
     * are shortlisted for. Students never learn about other tests.
     */
    public List<com.resumescreening.entity.Test> eligibleTests(User user) {
        Set<Long> shortlistedJobIds = matchRepository.findByStudent(user).stream()
                .filter(m -> m.isShortlisted() && m.getJob() != null)
                .map(m -> m.getJob().getId())
                .collect(Collectors.toSet());
        if (shortlistedJobIds.isEmpty()) {
            return List.of();
        }
        return testRepository.findAll().stream()
                .filter(t -> t.getJob() != null && shortlistedJobIds.contains(t.getJob().getId()))
                .toList();
    }

    private StudentProfile createEmptyProfile(User user) {
        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        return profileRepository.save(profile);
    }
}

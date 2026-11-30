package com.resumescreening.service;

import com.resumescreening.dto.JobPostingRequest;
import com.resumescreening.dto.JobStats;
import com.resumescreening.dto.RankingEntry;
import com.resumescreening.entity.JobPosting;
import com.resumescreening.entity.SkillMatch;
import com.resumescreening.entity.StudentProfile;
import com.resumescreening.entity.Test;
import com.resumescreening.entity.TestAttempt;
import com.resumescreening.entity.User;
import com.resumescreening.exception.ResourceNotFoundException;
import com.resumescreening.repository.JobPostingRepository;
import com.resumescreening.repository.SkillMatchRepository;
import com.resumescreening.repository.StudentProfileRepository;
import com.resumescreening.repository.TestAttemptRepository;
import com.resumescreening.repository.TestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class JobService {

    private final JobPostingRepository jobRepository;
    private final SkillMatchRepository matchRepository;
    private final StudentProfileRepository profileRepository;
    private final SkillExtractorService extractor;
    private final MatchScoringService scoringService;
    private final NotificationService notificationService;
    private final TestRepository testRepository;
    private final TestAttemptRepository attemptRepository;

    public JobService(JobPostingRepository jobRepository,
                      SkillMatchRepository matchRepository,
                      StudentProfileRepository profileRepository,
                      SkillExtractorService extractor,
                      MatchScoringService scoringService,
                      NotificationService notificationService,
                      TestRepository testRepository,
                      TestAttemptRepository attemptRepository) {
        this.jobRepository = jobRepository;
        this.matchRepository = matchRepository;
        this.profileRepository = profileRepository;
        this.extractor = extractor;
        this.scoringService = scoringService;
        this.notificationService = notificationService;
        this.testRepository = testRepository;
        this.attemptRepository = attemptRepository;
    }

    public List<JobPosting> listJobs() {
        return jobRepository.findAllByOrderByCreatedAtDesc();
    }

    /** Jobs posted by one recruiter — a recruiter never sees another recruiter's jobs. */
    public List<JobPosting> listJobsByRecruiter(User recruiter) {
        return jobRepository.findByCreatedByOrderByCreatedAtDesc(recruiter);
    }

    public JobPosting getJob(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JobPosting", "id", id));
    }

    /** Loads a job and ensures it belongs to the given recruiter. */
    public JobPosting getJobForRecruiter(Long id, User recruiter) {
        JobPosting job = getJob(id);
        if (job.getCreatedBy() == null || !job.getCreatedBy().getId().equals(recruiter.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This job belongs to another recruiter");
        }
        return job;
    }

    @Transactional
    public JobPosting createJob(JobPostingRequest req, User recruiter) {
        JobPosting job = new JobPosting();
        job.setTitle(req.title());
        job.setCompanyName(req.companyName());
        job.setDescription(req.description());
        job.setRequiredSkills(canonicalCsv(req.requiredSkills()));
        job.setShortlistThreshold(req.shortlistThreshold());
        job.setLocation(req.location());
        job.setMapLink(req.mapLink());
        job.setCreatedBy(recruiter);
        job.setCreatedAt(LocalDateTime.now());
        jobRepository.save(job);
        recomputeMatches(job);
        return job;
    }

    @Transactional
    public JobPosting updateJob(Long id, JobPostingRequest req) {
        JobPosting job = getJob(id);
        job.setTitle(req.title());
        job.setCompanyName(req.companyName());
        job.setDescription(req.description());
        job.setRequiredSkills(canonicalCsv(req.requiredSkills()));
        job.setShortlistThreshold(req.shortlistThreshold());
        job.setLocation(req.location());
        job.setMapLink(req.mapLink());
        jobRepository.save(job);
        recomputeMatches(job);
        return job;
    }

    @Transactional
    public void deleteJob(Long id) {
        JobPosting job = getJob(id);
        jobRepository.delete(job);
    }

    public List<RankingEntry> getRankings(Long jobId) {
        JobPosting job = getJob(jobId);
        return matchRepository.findByJobAndAppliedTrueOrderByMatchScoreDesc(job).stream()
                .map(m -> {
                    User student = m.getStudent();
                    String college = profileRepository.findByUser(student)
                            .map(StudentProfile::getCollege).orElse(null);
                    return new RankingEntry(
                            student.getId(), student.getName(), college,
                            m.getMatchScore(), m.getMatchedSkills(), m.isShortlisted(),
                            m.isShortlistNotified(),
                            m.getApplicantPhone(), m.getApplicantEmail(),
                            m.getApplicantCgpa(), m.getApplicantCourse(),
                            m.getAppliedAt());
                })
                .toList();
    }

    /** Per-job funnel stats: applied → shortlisted → attempted the exam. */
    public JobStats jobStats(Long jobId, User recruiter) {
        JobPosting job = getJobForRecruiter(jobId, recruiter);
        List<SkillMatch> applied = matchRepository.findByJobAndAppliedTrueOrderByMatchScoreDesc(job);
        long shortlisted = applied.stream().filter(SkillMatch::isShortlisted).count();
        double avg = applied.isEmpty() ? 0.0
                : applied.stream().mapToDouble(SkillMatch::getMatchScore).average().orElse(0.0);
        long attempted = testRepository.findByJobId(job.getId()).stream()
                .mapToLong(t -> attemptRepository.findByTestId(t.getId()).stream()
                        .filter(TestAttempt::isSubmitted).count())
                .sum();
        return new JobStats(applied.size(), shortlisted, attempted, Math.round(avg * 10.0) / 10.0);
    }

    /**
     * Recruiter-reviewed bulk send: notifies every shortlisted applicant of this
     * job who has not been notified yet. The message names the job and links the
     * assessment. Idempotent — already-notified candidates are skipped.
     * Returns the number of notifications sent and whether the job has a test.
     */
    @Transactional
    public Map<String, Object> notifyShortlisted(Long jobId, User recruiter) {
        JobPosting job = getJobForRecruiter(jobId, recruiter);
        List<Test> tests = testRepository.findByJobId(job.getId());
        boolean hasTest = !tests.isEmpty();
        String testLink = tests.stream()
                .findFirst()
                .map(t -> "/student/test/" + t.getId())
                .orElse("/student");
        int sent = 0;
        for (SkillMatch m : matchRepository.findByJobAndAppliedTrueOrderByMatchScoreDesc(job)) {
            if (m.isShortlisted() && !m.isShortlistNotified()) {
                notificationService.notify(
                        m.getStudent(),
                        NotificationService.SHORTLISTED,
                        "You've been shortlisted! 🎉",
                        "You have been shortlisted for '" + job.getTitle() + "'. " +
                                "Next round is the assessment — please attempt it from your dashboard.",
                        testLink);
                m.setShortlistNotified(true);
                matchRepository.save(m);
                sent++;
            }
        }
        return Map.of("notified", sent, "hasTest", hasTest);
    }

    /**
     * Re-scores the applicants of a job (score >= threshold flags shortlisted).
     * Students who never applied are not scored — uploading a resume alone
     * does not put a student in the race.
     */
    @Transactional
    public void recomputeMatches(JobPosting job) {
        List<String> required = extractor.parseRequiredSkills(job.getRequiredSkills());
        List<String> corpus = buildCorpus();
        String jobText = (job.getTitle() == null ? "" : job.getTitle()) + " "
                + (job.getDescription() == null ? "" : job.getDescription()) + " "
                + String.join(", ", required);

        for (SkillMatch match : matchRepository.findByJobAndAppliedTrueOrderByMatchScoreDesc(job)) {
            User student = match.getStudent();
            String resume = profileRepository.findByUser(student)
                    .map(StudentProfile::getResumeText).orElse(null);
            MatchScoringService.MatchResult result;
            if (resume == null || resume.isBlank()) {
                result = new MatchScoringService.MatchResult(0.0, List.of(), required);
            } else {
                result = scoringService.computeMatch(required, jobText, resume, corpus);
            }
            match.setMatchScore(result.score());
            match.setMatchedSkills(String.join(", ", result.matchedSkills()));
            match.setShortlisted(result.score() >= job.getShortlistThreshold());
            match.setUpdatedAt(LocalDateTime.now());
            matchRepository.save(match);
        }
    }

    /** Re-scores the jobs one student applied for (called after a resume upload). */
    @Transactional
    public void recomputeMatchesForStudent(User student) {
        List<String> corpus = buildCorpus();
        StudentProfile profile = profileRepository.findByUser(student).orElse(null);
        String resume = profile == null ? null : profile.getResumeText();

        for (SkillMatch match : matchRepository.findByStudent(student)) {
            if (!match.isApplied() || match.getJob() == null) {
                continue;
            }
            JobPosting job = match.getJob();
            List<String> required = extractor.parseRequiredSkills(job.getRequiredSkills());
            String jobText = (job.getTitle() == null ? "" : job.getTitle()) + " "
                    + (job.getDescription() == null ? "" : job.getDescription()) + " "
                    + String.join(", ", required);
            MatchScoringService.MatchResult result;
            if (resume == null || resume.isBlank()) {
                result = new MatchScoringService.MatchResult(0.0, List.of(), required);
            } else {
                result = scoringService.computeMatch(required, jobText, resume, corpus);
            }
            match.setMatchScore(result.score());
            match.setMatchedSkills(String.join(", ", result.matchedSkills()));
            match.setShortlisted(result.score() >= job.getShortlistThreshold());
            match.setUpdatedAt(LocalDateTime.now());
            matchRepository.save(match);
        }
    }

    public List<String> buildCorpus() {
        List<String> corpus = new ArrayList<>();
        jobRepository.findAll().forEach(j -> corpus.add(
                (j.getTitle() == null ? "" : j.getTitle()) + " "
                        + (j.getDescription() == null ? "" : j.getDescription()) + " "
                        + (j.getRequiredSkills() == null ? "" : j.getRequiredSkills())));
        profileRepository.findAll().forEach(p -> {
            if (p.getResumeText() != null && !p.getResumeText().isBlank()) {
                corpus.add(p.getResumeText());
            }
        });
        return corpus;
    }

    private String canonicalCsv(String csv) {
        return extractor.parseRequiredSkills(csv).stream()
                .collect(Collectors.joining(", "));
    }
}

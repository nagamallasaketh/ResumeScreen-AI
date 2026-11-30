package com.resumescreening.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "skill_matches",
        uniqueConstraints = @UniqueConstraint(columnNames = {"job_id", "student_id"}))
public class SkillMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private JobPosting job;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "match_score")
    private double matchScore;

    @Column(name = "matched_skills", length = 2000)
    private String matchedSkills;

    private boolean shortlisted;

    /** True once the recruiter has sent the "you are shortlisted" notification. */
    @Column(name = "shortlist_notified")
    private boolean shortlistNotified = false;

    /** True once the student explicitly applied for the job (Apply button). */
    @Column(nullable = false)
    private boolean applied = false;

    /** Contact/academic snapshot captured at apply time. */
    @Column(name = "applicant_name")
    private String applicantName;

    @Column(name = "applicant_phone")
    private String applicantPhone;

    @Column(name = "applicant_email")
    private String applicantEmail;

    @Column(name = "applicant_cgpa")
    private Double applicantCgpa;

    @Column(name = "applicant_course")
    private String applicantCourse;

    @Column(name = "applied_at")
    private LocalDateTime appliedAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public SkillMatch() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public JobPosting getJob() {
        return job;
    }

    public void setJob(JobPosting job) {
        this.job = job;
    }

    public User getStudent() {
        return student;
    }

    public void setStudent(User student) {
        this.student = student;
    }

    public double getMatchScore() {
        return matchScore;
    }

    public void setMatchScore(double matchScore) {
        this.matchScore = matchScore;
    }

    public String getMatchedSkills() {
        return matchedSkills;
    }

    public void setMatchedSkills(String matchedSkills) {
        this.matchedSkills = matchedSkills;
    }

    public boolean isShortlisted() {
        return shortlisted;
    }

    public void setShortlisted(boolean shortlisted) {
        this.shortlisted = shortlisted;
    }

    public boolean isShortlistNotified() {
        return shortlistNotified;
    }

    public void setShortlistNotified(boolean shortlistNotified) {
        this.shortlistNotified = shortlistNotified;
    }

    public boolean isApplied() {
        return applied;
    }

    public void setApplied(boolean applied) {
        this.applied = applied;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public String getApplicantPhone() {
        return applicantPhone;
    }

    public void setApplicantPhone(String applicantPhone) {
        this.applicantPhone = applicantPhone;
    }

    public String getApplicantEmail() {
        return applicantEmail;
    }

    public void setApplicantEmail(String applicantEmail) {
        this.applicantEmail = applicantEmail;
    }

    public Double getApplicantCgpa() {
        return applicantCgpa;
    }

    public void setApplicantCgpa(Double applicantCgpa) {
        this.applicantCgpa = applicantCgpa;
    }

    public String getApplicantCourse() {
        return applicantCourse;
    }

    public void setApplicantCourse(String applicantCourse) {
        this.applicantCourse = applicantCourse;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(LocalDateTime appliedAt) {
        this.appliedAt = appliedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

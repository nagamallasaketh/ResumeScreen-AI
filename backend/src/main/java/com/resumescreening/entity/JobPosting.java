package com.resumescreening.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "job_postings")
public class JobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    /** Hiring company / organisation name, e.g. "Tech Solutions Pvt Ltd" */
    @Column(name = "company_name", nullable = false)
    private String companyName;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String description;

    /** Comma-separated canonical skill names, e.g. "Java, Spring Boot, MySQL" */
    @Column(name = "required_skills", length = 2000)
    private String requiredSkills;

    @Column(name = "shortlist_threshold")
    private double shortlistThreshold = 60.0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Human-readable work location, e.g. "Tech Solutions, near ORR, Nanakramguda, Hyderabad" */
    @Column(length = 500)
    private String location;

    /** Exact location as a map link (Google Maps URL) */
    @Column(name = "map_link", length = 1000)
    private String mapLink;

    public JobPosting() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(String requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public double getShortlistThreshold() {
        return shortlistThreshold;
    }

    public void setShortlistThreshold(double shortlistThreshold) {
        this.shortlistThreshold = shortlistThreshold;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getMapLink() {
        return mapLink;
    }

    public void setMapLink(String mapLink) {
        this.mapLink = mapLink;
    }
}

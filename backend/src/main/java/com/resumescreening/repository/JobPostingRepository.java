package com.resumescreening.repository;

import com.resumescreening.entity.JobPosting;
import com.resumescreening.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
    List<JobPosting> findAllByOrderByCreatedAtDesc();
    List<JobPosting> findByCreatedByOrderByCreatedAtDesc(User createdBy);
}

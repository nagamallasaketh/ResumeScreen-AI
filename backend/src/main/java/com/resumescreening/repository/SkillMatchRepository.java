package com.resumescreening.repository;

import com.resumescreening.entity.JobPosting;
import com.resumescreening.entity.SkillMatch;
import com.resumescreening.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillMatchRepository extends JpaRepository<SkillMatch, Long> {
    Optional<SkillMatch> findByJobAndStudent(JobPosting job, User student);
    List<SkillMatch> findByJobOrderByMatchScoreDesc(JobPosting job);
    List<SkillMatch> findByStudent(User student);
    List<SkillMatch> findByJobAndAppliedTrueOrderByMatchScoreDesc(JobPosting job);
    long countByAppliedTrue();
    long countByAppliedTrueAndShortlistedTrue();
}

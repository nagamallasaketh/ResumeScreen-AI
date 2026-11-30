package com.resumescreening.repository;

import com.resumescreening.entity.TestAttempt;
import com.resumescreening.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestAttemptRepository extends JpaRepository<TestAttempt, Long> {
    List<TestAttempt> findByTestId(Long testId);
    List<TestAttempt> findByStudentOrderByStartedAtDesc(User student);
    List<TestAttempt> findByStudentIdAndTestId(Long studentId, Long testId);
    long countBySubmittedTrue();
    long countBySubmittedTrueAndPassedTrue();
}

package com.ak.repository;

import com.ak.model.Submission;
import com.ak.model.Submission.SubmissionStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubmissionRepository extends MongoRepository<Submission, String> {
    
    List<Submission> findBySessionIdOrderByCreatedAtDesc(String sessionId);
    
    List<Submission> findByStatusOrderByCreatedAtDesc(SubmissionStatus status);
    
    List<Submission> findByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);
    
    List<Submission> findByCompiledTrue();
    
    List<Submission> findByExecutedTrue();
    
    @Query("{ 'sessionId': ?0, 'status': ?1 }")
    List<Submission> findBySessionIdAndStatus(String sessionId, SubmissionStatus status);
    
    @Query("{ 'createdAt': { $gte: ?0 }, 'status': ?1 }")
    List<Submission> findRecentSubmissionsByStatus(LocalDateTime since, SubmissionStatus status);
    
    long countBySessionId(String sessionId);
    
    long countByStatus(SubmissionStatus status);
    
    Optional<Submission> findTopBySessionIdOrderByCreatedAtDesc(String sessionId);
    
    @Query("{ 'executionTime': { $gt: ?0 } }")
    List<Submission> findSlowExecutions(long executionTimeThreshold);
    
    void deleteByCreatedAtBefore(LocalDateTime cutoffDate);
}
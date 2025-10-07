package com.ak.repository;

import com.ak.model.EvaluationResult;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ResultRepository extends MongoRepository<EvaluationResult, String> {
    
    Optional<EvaluationResult> findBySubmissionId(String submissionId);
    
    List<EvaluationResult> findByIsOptimalTrue();
    
    List<EvaluationResult> findByIsOptimalFalse();
    
    @Query("{ 'analyzedAt': { $gte: ?0, $lte: ?1 } }")
    List<EvaluationResult> findByAnalyzedAtBetween(LocalDateTime startDate, LocalDateTime endDate);
    
    @Query("{ 'codeIssues.severity': ?0 }")
    List<EvaluationResult> findByIssuesSeverity(String severity);
    
    @Query("{ 'analysisTime': { $gt: ?0 } }")
    List<EvaluationResult> findSlowAnalyses(long analysisTimeThreshold);
    
    @Query("{ 'overallScore': { $regex: ?0, $options: 'i' } }")
    List<EvaluationResult> findByOverallScoreContaining(String scorePattern);
    
    @Query("{ 'codeQualityAnalysis.readabilityScore': { $gte: ?0 } }")
    List<EvaluationResult> findByReadabilityScoreGreaterThanEqual(int minScore);
    
    @Query("{ 'codeQualityAnalysis.maintainabilityScore': { $gte: ?0 } }")
    List<EvaluationResult> findByMaintainabilityScoreGreaterThanEqual(int minScore);
    
    void deleteBySubmissionId(String submissionId);
    
    void deleteByAnalyzedAtBefore(LocalDateTime cutoffDate);
    
    // Aggregate queries for statistics
    @Query(value = "{ $group: { _id: '$performanceAnalysis.performanceRating', count: { $sum: 1 } } }")
    List<Object> getPerformanceRatingStats();
}
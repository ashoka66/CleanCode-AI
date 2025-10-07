package com.ak.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "evaluation_results")
public class EvaluationResult {
    
    @Id
    private String id;
    
    @Indexed
    private String submissionId;
    
    private String overallScore; // e.g., "85/100", "Good", "Needs Improvement"
    
    private String summary; // Brief summary in plain English
    
    private List<Issue> codeIssues;
    
    private List<Suggestion> improvements;
    
    private CompilationAnalysis compilationAnalysis;
    
    private PerformanceAnalysis performanceAnalysis;
    
    private CodeQualityAnalysis codeQualityAnalysis;
    
    private boolean isOptimal;
 // Add getter and setter
    public Boolean getIsOptimal() { return isOptimal; }
    public void setIsOptimal(Boolean isOptimal) { this.isOptimal = isOptimal; }
    
    private String optimizationSuggestions;
    
    private long analysisTime; // Time taken for analysis in ms
    
    @CreatedDate
    private LocalDateTime analyzedAt;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Issue {
        private String type; // COMPILATION, RUNTIME, LOGIC, STYLE
        private String severity; // LOW, MEDIUM, HIGH, CRITICAL
        private String message;
        private int lineNumber;
        private String suggestion;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Suggestion {
        private String category; // PERFORMANCE, READABILITY, BEST_PRACTICES
        private String title;
        private String description;
        private String example; // Optional code example
        private int priority; // 1-5, 5 being highest
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CompilationAnalysis {
        private boolean compiles;
        private List<String> errors;
        private List<String> warnings;
        private String verdict; // "Compiles perfectly", "Has compilation errors"
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PerformanceAnalysis {
        private String timeComplexity;
        private String spaceComplexity;
        private String performanceRating; // EXCELLENT, GOOD, AVERAGE, POOR
        private List<String> optimizationTips;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CodeQualityAnalysis {
        private int readabilityScore; // 1-10
        private int maintainabilityScore; // 1-10
        private List<String> bestPracticesFollowed;
        private List<String> bestPracticesViolated;
        private Map<String, String> metrics; // cyclomatic complexity, etc.
    }
}
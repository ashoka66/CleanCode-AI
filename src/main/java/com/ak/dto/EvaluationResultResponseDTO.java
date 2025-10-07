package com.ak.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluationResultResponseDTO {
    
    private String submissionId;
    
    private String status; // SUCCESS, ERROR, IN_PROGRESS
    
    private String overallScore;
    
    private String summary;
    
    private CompilationResultDTO compilation;
    
    private ExecutionResultDTO execution;
    
    private AIAnalysisDTO aiAnalysis;
    
    private List<IssueDTO> issues;
    
    private List<SuggestionDTO> suggestions;
    
    private PerformanceMetricsDTO performance;
    
    private LocalDateTime analyzedAt;
    
    private long totalAnalysisTime;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CompilationResultDTO {
        private boolean success;
        private String message;
        private List<String> errors;
        private List<String> warnings;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExecutionResultDTO {
        private boolean success;
        private String output;
        private String errorOutput;
        private long executionTime;
        private String message;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AIAnalysisDTO {
        private boolean completed;
        private String verdict; // "Excellent code", "Needs improvement", etc.
        private String explanation;
        private boolean isOptimal;
        private String optimizationSuggestions;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class IssueDTO {
        private String type;
        private String severity;
        private String message;
        private Integer lineNumber;
        private String suggestion;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SuggestionDTO {
        private String category;
        private String title;
        private String description;
        private String example;
        private int priority;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PerformanceMetricsDTO {
        private String timeComplexity;
        private String spaceComplexity;
        private String rating;
        private List<String> optimizationTips;
    }
}
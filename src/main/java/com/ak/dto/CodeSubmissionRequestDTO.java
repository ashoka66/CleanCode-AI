package com.ak.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CodeSubmissionRequestDTO {
    
    @NotBlank(message = "Source code cannot be empty")
    @Size(max = 50000, message = "Source code cannot exceed 50,000 characters")
    private String sourceCode;
    
    private String className;
    
    private String methodName;
    
    private List<String> testCases;
    
    private String sessionId;
    
    private boolean enableRealTimeAnalysis = true;
    
    private boolean enableCompilation = true;
    
    private boolean enableExecution = true;
    
    private boolean enableAIAnalysis = true;
    
    private AnalysisLevel analysisLevel = AnalysisLevel.COMPREHENSIVE;
    
    public enum AnalysisLevel {
        BASIC,          // Only compilation and basic checks
        STANDARD,       // + Code quality analysis
        COMPREHENSIVE   // + AI analysis and optimization suggestions
    }
}
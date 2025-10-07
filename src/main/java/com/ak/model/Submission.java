package com.ak.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "submissions")
public class Submission {
    
    @Id
    private String id;
    
    @Indexed
    private String sessionId;
    
    private String sourceCode;
    
    private String className;
    
    private String methodName;
    
    private List<String> testCases;
    
    private SubmissionStatus status;
    
    private String compilationOutput;
    
    private String executionOutput;
    
    private boolean compiled;
    
    private boolean executed;
    
    private long executionTime; // in milliseconds
    
    private String errorMessage;
    
    @CreatedDate
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
    
    private String clientIp;
    
    private String userAgent;
    
    public enum SubmissionStatus {
        SUBMITTED,
        ANALYZING,
        COMPILING,
        EXECUTING,
        COMPLETED,
        FAILED
    }
}
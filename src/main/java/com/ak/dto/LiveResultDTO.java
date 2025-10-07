package com.ak.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LiveResultDTO {
    
    private String submissionId;
    
    private String sessionId;
    
    private UpdateType updateType;
    
    private String stage; // SUBMITTED, ANALYZING, COMPILING, EXECUTING, COMPLETED
    
    private String message;
    
    private Object data; // Can be any relevant data for the update
    
    private int progressPercentage; // 0-100
    
    private LocalDateTime timestamp;
    
    private boolean isError;
    
    private String errorMessage;
    
    public enum UpdateType {
        STATUS_CHANGE,
        COMPILATION_RESULT,
        EXECUTION_RESULT,
        AI_ANALYSIS_PROGRESS,
        AI_ANALYSIS_RESULT,
        ERROR,
        COMPLETED
    }
    
    // Convenience methods for creating different types of updates
    public static LiveResultDTO statusUpdate(String submissionId, String sessionId, String stage, String message, int progress) {
        return LiveResultDTO.builder()
                .submissionId(submissionId)
                .sessionId(sessionId)
                .updateType(UpdateType.STATUS_CHANGE)
                .stage(stage)
                .message(message)
                .progressPercentage(progress)
                .timestamp(LocalDateTime.now())
                .isError(false)
                .build();
    }
    
    public static LiveResultDTO errorUpdate(String submissionId, String sessionId, String errorMessage) {
        return LiveResultDTO.builder()
                .submissionId(submissionId)
                .sessionId(sessionId)
                .updateType(UpdateType.ERROR)
                .stage("ERROR")
                .message("An error occurred during processing")
                .errorMessage(errorMessage)
                .timestamp(LocalDateTime.now())
                .isError(true)
                .build();
    }
    
    public static LiveResultDTO completedUpdate(String submissionId, String sessionId, Object resultData) {
        return LiveResultDTO.builder()
                .submissionId(submissionId)
                .sessionId(sessionId)
                .updateType(UpdateType.COMPLETED)
                .stage("COMPLETED")
                .message("Analysis completed successfully")
                .data(resultData)
                .progressPercentage(100)
                .timestamp(LocalDateTime.now())
                .isError(false)
                .build();
    }
}
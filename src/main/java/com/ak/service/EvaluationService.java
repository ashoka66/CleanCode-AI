package com.ak.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.springframework.messaging.simp.SimpMessagingTemplate;
//import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ak.dto.CodeSubmissionRequestDTO;
import com.ak.dto.EvaluationResultResponseDTO;
import com.ak.dto.LiveResultDTO;
import com.ak.model.EvaluationResult;
import com.ak.model.Submission;
import com.ak.repository.ResultRepository;
import com.ak.repository.SubmissionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class EvaluationService {
    
    private final SubmissionRepository submissionRepository;
    private final ResultRepository resultRepository;
    private final CodeExecutionService codeExecutionService;
    private final AIAnalysisService aiAnalysisService;
    private final SimpMessagingTemplate messagingTemplate;
    
    @Async
    @Transactional
    public CompletableFuture<EvaluationResultResponseDTO> evaluateCode(CodeSubmissionRequestDTO request, String sessionId, String clientIp, String userAgent) {
        String submissionId = UUID.randomUUID().toString();
        
        try {
            log.info("Starting code evaluation for session: {} submission: {}", sessionId, submissionId);
            
            // Create submission record
            Submission submission = createSubmission(request, submissionId, sessionId, clientIp, userAgent);
            submission = submissionRepository.save(submission);
            
            // Send initial status update
            sendLiveUpdate(submissionId, sessionId, "SUBMITTED", "Code received and queued for processing", 10);
            
            // Phase 1: Compilation
            sendLiveUpdate(submissionId, sessionId, "COMPILING", "Compiling your Java code...", 30);
            CodeExecutionService.CompilationResult compilationResult = compileCode(submission);
            
            // Update submission with compilation results
            submission.setCompiled(compilationResult.isSuccess());
            submission.setCompilationOutput(compilationResult.getOutput());
            if (!compilationResult.isSuccess()) {
                submission.setErrorMessage(compilationResult.getError());
                submission.setStatus(Submission.SubmissionStatus.FAILED);
            }
            submission = submissionRepository.save(submission);
            
            // Send compilation update
            sendCompilationUpdate(submissionId, sessionId, compilationResult);
            
            // Phase 2: Execution (if compilation succeeded and enabled)
            CodeExecutionService.ExecutionResult executionResult = null;
            if (compilationResult.isSuccess() && request.isEnableExecution()) {
                sendLiveUpdate(submissionId, sessionId, "EXECUTING", "Running your code...", 50);
                executionResult = executeCode(compilationResult, request.getTestCases());
                
                // Update submission with execution results
                submission.setExecuted(executionResult.isSuccess());
                submission.setExecutionOutput(executionResult.getOutput());
                submission.setExecutionTime(executionResult.getExecutionTime());
                if (!executionResult.isSuccess() && executionResult.getError() != null) {
                    submission.setErrorMessage(submission.getErrorMessage() + "\nExecution Error: " + executionResult.getError());
                }
                submission = submissionRepository.save(submission);
                
                sendExecutionUpdate(submissionId, sessionId, executionResult);
            }
            
            // Phase 3: AI Analysis
            EvaluationResult aiResult = null;
            if (request.isEnableAIAnalysis()) {
                sendLiveUpdate(submissionId, sessionId, "ANALYZING", "AI is analyzing your code...", 75);
                aiResult = performAIAnalysis(submission);
                aiResult = resultRepository.save(aiResult);
                
                sendAIAnalysisUpdate(submissionId, sessionId, aiResult);
            }
            
            // Phase 4: Finalization
            submission.setStatus(Submission.SubmissionStatus.COMPLETED);
            submission = submissionRepository.save(submission);
            
            // Create final response
            EvaluationResultResponseDTO response = buildResponse(submission, compilationResult, executionResult, aiResult);
            
            // Send completion update
            sendLiveUpdate(submissionId, sessionId, "COMPLETED", "Analysis completed successfully!", 100);
            sendCompletedUpdate(submissionId, sessionId, response);
            
            // Cleanup temporary files
            if (compilationResult.getTempDirectory() != null) {
                codeExecutionService.cleanupTempDirectory(compilationResult.getTempDirectory());
            }
            
            log.info("Code evaluation completed for submission: {}", submissionId);
            return CompletableFuture.completedFuture(response);
            
        } catch (Exception e) {
            log.error("Error during code evaluation for submission: {}", submissionId, e);
            
            // Update submission status to failed
            Submission submission = submissionRepository.findById(submissionId).orElse(null);
            if (submission != null) {
                submission.setStatus(Submission.SubmissionStatus.FAILED);
                submission.setErrorMessage("Evaluation failed: " + e.getMessage());
                submissionRepository.save(submission);
            }
            
            // Send error update
            sendErrorUpdate(submissionId, sessionId, "An error occurred during evaluation: " + e.getMessage());
            
            throw new RuntimeException("Code evaluation failed", e);
        }
    }
    
    private Submission createSubmission(CodeSubmissionRequestDTO request, String submissionId, String sessionId, String clientIp, String userAgent) {
        Submission submission = new Submission();
        submission.setId(submissionId);
        submission.setSessionId(sessionId);
        submission.setSourceCode(request.getSourceCode());
        submission.setClassName(request.getClassName());
        submission.setMethodName(request.getMethodName());
        submission.setTestCases(request.getTestCases());
        submission.setStatus(Submission.SubmissionStatus.SUBMITTED);
        submission.setCompiled(false);
        submission.setExecuted(false);
        submission.setExecutionTime(0);
        submission.setCreatedAt(LocalDateTime.now());
        submission.setClientIp(clientIp);
        submission.setUserAgent(userAgent);
        return submission;
    }
    
    private CodeExecutionService.CompilationResult compileCode(Submission submission) {
        try {
            return codeExecutionService.compileJavaCode(submission.getSourceCode(), submission.getClassName());
        } catch (Exception e) {
            log.error("Compilation failed for submission: {}", submission.getId(), e);
            return CodeExecutionService.CompilationResult.error("Compilation failed: " + e.getMessage());
        }
    }
    
    private CodeExecutionService.ExecutionResult executeCode(CodeExecutionService.CompilationResult compilationResult, List<String> testCases) {
        try {
            return codeExecutionService.executeJavaCode(compilationResult, testCases);
        } catch (Exception e) {
            log.error("Execution failed", e);
            return CodeExecutionService.ExecutionResult.error("Execution failed: " + e.getMessage());
        }
    }
    
    private EvaluationResult performAIAnalysis(Submission submission) {
        try {
            return aiAnalysisService.analyzeCode(submission);
        } catch (Exception e) {
            log.error("AI analysis failed for submission: {}", submission.getId(), e);
            
            // Create fallback result
            EvaluationResult fallback = new EvaluationResult();
            fallback.setSubmissionId(submission.getId());
            fallback.setOverallScore("Analysis Error");
            fallback.setSummary("AI analysis could not be completed due to an error: " + e.getMessage());
            fallback.setIsOptimal(false);
            fallback.setOptimizationSuggestions("Please try submitting your code again.");
            fallback.setAnalyzedAt(LocalDateTime.now());
            return fallback;
        }
    }
    
    private EvaluationResultResponseDTO buildResponse(Submission submission, 
                                                     CodeExecutionService.CompilationResult compilationResult,
                                                     CodeExecutionService.ExecutionResult executionResult,
                                                     EvaluationResult aiResult) {
        
        EvaluationResultResponseDTO.EvaluationResultResponseDTOBuilder builder = EvaluationResultResponseDTO.builder()
                .submissionId(submission.getId())
                .status(submission.getStatus() == Submission.SubmissionStatus.COMPLETED ? "SUCCESS" : "ERROR")
                .analyzedAt(LocalDateTime.now())
                .totalAnalysisTime(System.currentTimeMillis() - submission.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
        
        // Compilation results
        if (compilationResult != null) {
            builder.compilation(EvaluationResultResponseDTO.CompilationResultDTO.builder()
                    .success(compilationResult.isSuccess())
                    .message(compilationResult.isSuccess() ? "Code compiled successfully!" : "Compilation failed")
                    .errors(compilationResult.getError() != null ? List.of(compilationResult.getError()) : List.of())
                    .warnings(List.of()) // TODO: Extract warnings from compilation output
                    .build());
        }
        
        // Execution results
        if (executionResult != null) {
            builder.execution(EvaluationResultResponseDTO.ExecutionResultDTO.builder()
                    .success(executionResult.isSuccess())
                    .output(executionResult.getOutput())
                    .errorOutput(executionResult.getError())
                    .executionTime(executionResult.getExecutionTime())
                    .message(executionResult.isSuccess() ? "Code executed successfully!" : "Execution failed")
                    .build());
        }
        
        // AI Analysis results
        if (aiResult != null) {
            builder.overallScore(aiResult.getOverallScore())
                    .summary(aiResult.getSummary())
                    .aiAnalysis(EvaluationResultResponseDTO.AIAnalysisDTO.builder()
                            .completed(true)
                            .verdict(aiResult.getOverallScore())
                            .explanation(aiResult.getSummary())
                            .isOptimal(aiResult.getIsOptimal())
                            .optimizationSuggestions(aiResult.getOptimizationSuggestions())
                            .build());
            
            // Convert issues
            if (aiResult.getCodeIssues() != null) {
                List<EvaluationResultResponseDTO.IssueDTO> issues = aiResult.getCodeIssues().stream()
                        .map(issue -> EvaluationResultResponseDTO.IssueDTO.builder()
                                .type(issue.getType())
                                .severity(issue.getSeverity())
                                .message(issue.getMessage())
                                .lineNumber(issue.getLineNumber())
                                .suggestion(issue.getSuggestion())
                                .build())
                        .collect(Collectors.toList());
                builder.issues(issues);
            }
            
            // Convert suggestions
            if (aiResult.getImprovements() != null) {
                List<EvaluationResultResponseDTO.SuggestionDTO> suggestions = aiResult.getImprovements().stream()
                        .map(suggestion -> EvaluationResultResponseDTO.SuggestionDTO.builder()
                                .category(suggestion.getCategory())
                                .title(suggestion.getTitle())
                                .description(suggestion.getDescription())
                                .example(suggestion.getExample())
                                .priority(suggestion.getPriority())
                                .build())
                        .collect(Collectors.toList());
                builder.suggestions(suggestions);
            }
            
            // Performance metrics
            if (aiResult.getPerformanceAnalysis() != null) {
                builder.performance(EvaluationResultResponseDTO.PerformanceMetricsDTO.builder()
                        .timeComplexity(aiResult.getPerformanceAnalysis().getTimeComplexity())
                        .spaceComplexity(aiResult.getPerformanceAnalysis().getSpaceComplexity())
                        .rating(aiResult.getPerformanceAnalysis().getPerformanceRating())
                        .optimizationTips(aiResult.getPerformanceAnalysis().getOptimizationTips())
                        .build());
            }
        }
        
        return builder.build();
    }
    
    // WebSocket live update methods
    private void sendLiveUpdate(String submissionId, String sessionId, String stage, String message, int progress) {
        LiveResultDTO update = LiveResultDTO.statusUpdate(submissionId, sessionId, stage, message, progress);
        messagingTemplate.convertAndSend("/topic/submissions/" + sessionId, update);
        log.debug("Sent live update for submission {}: {} - {}%", submissionId, stage, progress);
    }
    
    private void sendCompilationUpdate(String submissionId, String sessionId, CodeExecutionService.CompilationResult result) {
        LiveResultDTO update = LiveResultDTO.builder()
                .submissionId(submissionId)
                .sessionId(sessionId)
                .updateType(LiveResultDTO.UpdateType.COMPILATION_RESULT)
                .stage("COMPILATION_COMPLETED")
                .message(result.isSuccess() ? "Compilation successful!" : "Compilation failed")
                .data(result)
                .progressPercentage(result.isSuccess() ? 40 : 100)
                .timestamp(LocalDateTime.now())
                .isError(!result.isSuccess())
                .build();
        
        messagingTemplate.convertAndSend("/topic/submissions/" + sessionId, update);
    }
    
    private void sendExecutionUpdate(String submissionId, String sessionId, CodeExecutionService.ExecutionResult result) {
        LiveResultDTO update = LiveResultDTO.builder()
                .submissionId(submissionId)
                .sessionId(sessionId)
                .updateType(LiveResultDTO.UpdateType.EXECUTION_RESULT)
                .stage("EXECUTION_COMPLETED")
                .message(result.isSuccess() ? "Execution successful!" : "Execution failed")
                .data(result)
                .progressPercentage(result.isSuccess() ? 60 : 100)
                .timestamp(LocalDateTime.now())
                .isError(!result.isSuccess())
                .build();
        
        messagingTemplate.convertAndSend("/topic/submissions/" + sessionId, update);
    }
    
    private void sendAIAnalysisUpdate(String submissionId, String sessionId, EvaluationResult result) {
        LiveResultDTO update = LiveResultDTO.builder()
                .submissionId(submissionId)
                .sessionId(sessionId)
                .updateType(LiveResultDTO.UpdateType.AI_ANALYSIS_RESULT)
                .stage("AI_ANALYSIS_COMPLETED")
                .message("AI analysis completed!")
                .data(result)
                .progressPercentage(90)
                .timestamp(LocalDateTime.now())
                .isError(false)
                .build();
        
        messagingTemplate.convertAndSend("/topic/submissions/" + sessionId, update);
    }
    
    private void sendCompletedUpdate(String submissionId, String sessionId, EvaluationResultResponseDTO response) {
        LiveResultDTO update = LiveResultDTO.completedUpdate(submissionId, sessionId, response);
        messagingTemplate.convertAndSend("/topic/submissions/" + sessionId, update);
    }
    
    private void sendErrorUpdate(String submissionId, String sessionId, String errorMessage) {
        LiveResultDTO update = LiveResultDTO.errorUpdate(submissionId, sessionId, errorMessage);
        messagingTemplate.convertAndSend("/topic/submissions/" + sessionId, update);
    }
    
    // Utility methods for querying results
    public List<EvaluationResultResponseDTO> getSubmissionHistory(String sessionId) {
        List<Submission> submissions = submissionRepository.findBySessionIdOrderByCreatedAtDesc(sessionId);
        return submissions.stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }
    
    public EvaluationResultResponseDTO getSubmissionResult(String submissionId) {
        Submission submission = submissionRepository.findById(submissionId).orElse(null);
        if (submission == null) {
            return null;
        }
        return convertToResponseDTO(submission);
    }
    
    private EvaluationResultResponseDTO convertToResponseDTO(Submission submission) {
        EvaluationResult aiResult = resultRepository.findBySubmissionId(submission.getId()).orElse(null);
        return buildResponse(submission, null, null, aiResult);
    }
}
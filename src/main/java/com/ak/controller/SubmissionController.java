package com.ak.controller;

import com.ak.dto.CodeSubmissionRequestDTO;
import com.ak.dto.EvaluationResultResponseDTO;
import com.ak.service.EvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
@RestController
@RequestMapping("/submissions")
@RequiredArgsConstructor
@Validated
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
public class SubmissionController {
    
    private final EvaluationService evaluationService;
    
    @PostMapping("/submit")
    public ResponseEntity<?> submitCode(@Valid @RequestBody CodeSubmissionRequestDTO request,
                                       HttpServletRequest httpRequest) {
        try {
            log.info("Received code submission request from session: {}", request.getSessionId());
            
            // Generate session ID if not provided
            String sessionId = request.getSessionId();
            if (sessionId == null || sessionId.isEmpty()) {
                sessionId = UUID.randomUUID().toString();
                log.info("Generated new session ID: {}", sessionId);
            }
            
            // Extract client information
            String clientIp = getClientIpAddress(httpRequest);
            String userAgent = httpRequest.getHeader("User-Agent");
            
            // Validate source code
            if (request.getSourceCode() == null || request.getSourceCode().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(createErrorResponse("Source code cannot be empty", "VALIDATION_ERROR"));
            }
            
            // Start asynchronous evaluation
            CompletableFuture<EvaluationResultResponseDTO> future = 
                evaluationService.evaluateCode(request, sessionId, clientIp, userAgent);
            
            // Return immediate response with submission accepted
            Map<String, Object> response = new HashMap<>();
            response.put("status", "ACCEPTED");
            response.put("message", "Code submission received and queued for processing");
            response.put("sessionId", sessionId);
            response.put("estimatedProcessingTime", "30-60 seconds");
            response.put("websocketTopic", "/topic/submissions/" + sessionId);
            
            log.info("Code submission accepted for session: {}", sessionId);
            return ResponseEntity.accepted().body(response);
            
        } catch (Exception e) {
            log.error("Error processing code submission", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse("Failed to process submission: " + e.getMessage(), "SUBMISSION_ERROR"));
        }
    }
    
    @PostMapping("/submit-sync")
    public ResponseEntity<?> submitCodeSync(@Valid @RequestBody CodeSubmissionRequestDTO request,
                                           HttpServletRequest httpRequest) {
        try {
            log.info("Received synchronous code submission request from session: {}", request.getSessionId());
            
            // Generate session ID if not provided
            String sessionId = request.getSessionId();
            if (sessionId == null || sessionId.isEmpty()) {
                sessionId = UUID.randomUUID().toString();
            }
            
            // Extract client information
            String clientIp = getClientIpAddress(httpRequest);
            String userAgent = httpRequest.getHeader("User-Agent");
            
            // Process synchronously (for testing or simple cases)
            CompletableFuture<EvaluationResultResponseDTO> future = 
                evaluationService.evaluateCode(request, sessionId, clientIp, userAgent);
            
            // Wait for completion (with timeout)
            EvaluationResultResponseDTO result = future.get(java.util.concurrent.TimeUnit.MINUTES.toMillis(2), 
                                                          java.util.concurrent.TimeUnit.MILLISECONDS);
            
            log.info("Synchronous code submission completed for session: {}", sessionId);
            return ResponseEntity.ok(result);
            
        } catch (java.util.concurrent.TimeoutException e) {
            log.error("Synchronous submission timed out", e);
            return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT)
                .body(createErrorResponse("Request timed out. Please use async submission for complex code.", "TIMEOUT_ERROR"));
        } catch (Exception e) {
            log.error("Error processing synchronous code submission", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse("Failed to process submission: " + e.getMessage(), "SUBMISSION_ERROR"));
        }
    }
    
    @GetMapping("/session/{sessionId}/history")
    public ResponseEntity<?> getSubmissionHistory(@PathVariable String sessionId) {
        try {
            log.info("Fetching submission history for session: {}", sessionId);
            
            List<EvaluationResultResponseDTO> history = evaluationService.getSubmissionHistory(sessionId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("sessionId", sessionId);
            response.put("submissions", history);
            response.put("totalSubmissions", history.size());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Error fetching submission history for session: {}", sessionId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse("Failed to fetch history: " + e.getMessage(), "HISTORY_ERROR"));
        }
    }
    
    @GetMapping("/result/{submissionId}")
    public ResponseEntity<?> getSubmissionResult(@PathVariable String submissionId) {
        try {
            log.info("Fetching result for submission: {}", submissionId);
            
            EvaluationResultResponseDTO result = evaluationService.getSubmissionResult(submissionId);
            
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            log.error("Error fetching result for submission: {}", submissionId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse("Failed to fetch result: " + e.getMessage(), "RESULT_ERROR"));
        }
    }
    
    @PostMapping("/validate")
    public ResponseEntity<?> validateCode(@RequestBody Map<String, String> request) {
        try {
            String sourceCode = request.get("sourceCode");
            
            if (sourceCode == null || sourceCode.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(createErrorResponse("Source code cannot be empty", "VALIDATION_ERROR"));
            }
            
            // Basic validation checks
            Map<String, Object> validation = new HashMap<>();
            validation.put("valid", true);
            validation.put("length", sourceCode.length());
            validation.put("hasMainMethod", sourceCode.contains("public static void main"));
            validation.put("hasPublicClass", sourceCode.contains("public class"));
            validation.put("estimatedComplexity", estimateComplexity(sourceCode));
            
            // Basic syntax checks
            List<String> warnings = new java.util.ArrayList<>();
            if (!sourceCode.contains("public class")) {
                warnings.add("No public class found. Consider adding a public class.");
            }
            if (sourceCode.length() > 10000) {
                warnings.add("Code is quite long. Consider breaking it into smaller methods.");
            }
            
            validation.put("warnings", warnings);
            
            return ResponseEntity.ok(validation);
            
        } catch (Exception e) {
            log.error("Error validating code", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse("Validation failed: " + e.getMessage(), "VALIDATION_ERROR"));
        }
    }
    
    @GetMapping("/health")
    public ResponseEntity<?> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("timestamp", java.time.LocalDateTime.now());
        health.put("service", "CleanCode AI - Code Evaluation");
        health.put("version", "1.0.0");
        
        return ResponseEntity.ok(health);
    }
    
    // Utility methods
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIP = request.getHeader("X-Real-IP");
        if (xRealIP != null && !xRealIP.isEmpty()) {
            return xRealIP;
        }
        
        return request.getRemoteAddr();
    }
    
    private Map<String, Object> createErrorResponse(String message, String errorCode) {
        Map<String, Object> error = new HashMap<>();
        error.put("error", true);
        error.put("message", message);
        error.put("errorCode", errorCode);
        error.put("timestamp", java.time.LocalDateTime.now());
        return error;
    }
    
    private String estimateComplexity(String sourceCode) {
        int lines = sourceCode.split("\n").length;
        int methods = sourceCode.split("\\bpublic\\s+\\w+\\s+\\w+\\s*\\(").length - 1;
        int loops = sourceCode.split("\\b(for|while|do)\\b").length - 3;
        int conditions = sourceCode.split("\\bif\\b").length - 1;
        
        int complexity = lines / 10 + methods * 2 + loops * 3 + conditions * 2;
        
        if (complexity < 5) return "SIMPLE";
        else if (complexity < 15) return "MODERATE";
        else if (complexity < 30) return "COMPLEX";
        else return "VERY_COMPLEX";
    }
}
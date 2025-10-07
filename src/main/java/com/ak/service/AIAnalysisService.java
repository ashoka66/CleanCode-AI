package com.ak.service;

import com.ak.model.EvaluationResult;
import com.ak.model.Submission;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class AIAnalysisService {
    
    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;
    
    @Value("${ollama.model}")
    private String ollamaModel;
    
    @Value("${ollama.timeout}")
    private long timeout;
    
    @Value("${ollama.max-tokens}")
    private int maxTokens;
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    
    public AIAnalysisService() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }
    
    public EvaluationResult analyzeCode(Submission submission) {
        try {
            log.info("Starting AI analysis for submission: {}", submission.getId());
            
            String prompt = buildAnalysisPrompt(submission);
            String aiResponse = callOllamaAPI(prompt);
            
            EvaluationResult result = parseAIResponse(aiResponse, submission);
            result.setSubmissionId(submission.getId());
            result.setAnalysisTime(System.currentTimeMillis() - System.currentTimeMillis());
            
            log.info("AI analysis completed for submission: {}", submission.getId());
            return result;
            
        } catch (Exception e) {
            log.error("Error during AI analysis for submission: {}", submission.getId(), e);
            return createErrorResult(submission, e.getMessage());
        }
    }
    
    private String buildAnalysisPrompt(Submission submission) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are an expert Java code reviewer and analysis AI. ");
        prompt.append("Analyze the following Java code and provide a comprehensive evaluation in JSON format.\n\n");
        
        prompt.append("Java Code to Analyze:\n");
        prompt.append("```java\n");
        prompt.append(submission.getSourceCode());
        prompt.append("\n```\n\n");
        
        if (submission.isCompiled()) {
            prompt.append("Compilation Status: SUCCESS\n");
            if (submission.getCompilationOutput() != null) {
                prompt.append("Compilation Output: ").append(submission.getCompilationOutput()).append("\n");
            }
        } else {
            prompt.append("Compilation Status: FAILED\n");
            if (submission.getErrorMessage() != null) {
                prompt.append("Compilation Errors: ").append(submission.getErrorMessage()).append("\n");
            }
        }
        
        if (submission.isExecuted() && submission.getExecutionOutput() != null) {
            prompt.append("Execution Output: ").append(submission.getExecutionOutput()).append("\n");
        }
        
        prompt.append("\nProvide your analysis in the following JSON format:\n");
        prompt.append("{\n");
        prompt.append("  \"overallScore\": \"score out of 100 with brief description\",\n");
        prompt.append("  \"summary\": \"brief summary in plain English what the code does and overall quality\",\n");
        prompt.append("  \"compilationVerdict\": \"compilation status in plain English\",\n");
        prompt.append("  \"codeQuality\": {\n");
        prompt.append("    \"readabilityScore\": 8,\n");
        prompt.append("    \"maintainabilityScore\": 7,\n");
        prompt.append("    \"bestPractices\": [\"list of followed best practices\"],\n");
        prompt.append("    \"violations\": [\"list of violated best practices\"]\n");
        prompt.append("  },\n");
        prompt.append("  \"issues\": [\n");
        prompt.append("    {\n");
        prompt.append("      \"type\": \"COMPILATION/RUNTIME/LOGIC/STYLE\",\n");
        prompt.append("      \"severity\": \"LOW/MEDIUM/HIGH/CRITICAL\",\n");
        prompt.append("      \"message\": \"description in plain English\",\n");
        prompt.append("      \"lineNumber\": 0,\n");
        prompt.append("      \"suggestion\": \"how to fix in plain English\"\n");
        prompt.append("    }\n");
        prompt.append("  ],\n");
        prompt.append("  \"suggestions\": [\n");
        prompt.append("    {\n");
        prompt.append("      \"category\": \"PERFORMANCE/READABILITY/BEST_PRACTICES\",\n");
        prompt.append("      \"title\": \"short title\",\n");
        prompt.append("      \"description\": \"detailed explanation in plain English\",\n");
        prompt.append("      \"priority\": 5\n");
        prompt.append("    }\n");
        prompt.append("  ],\n");
        prompt.append("  \"performance\": {\n");
        prompt.append("    \"timeComplexity\": \"O(n) analysis\",\n");
        prompt.append("    \"spaceComplexity\": \"O(1) analysis\",\n");
        prompt.append("    \"rating\": \"EXCELLENT/GOOD/AVERAGE/POOR\",\n");
        prompt.append("    \"optimizationTips\": [\"list of optimization suggestions\"]\n");
        prompt.append("  },\n");
        prompt.append("  \"isOptimal\": true,\n");
        prompt.append("  \"optimizationSuggestions\": \"detailed optimization advice in plain English\"\n");
        prompt.append("}\n\n");
        prompt.append("Important: Provide feedback in simple, clear English that both students and professionals can understand. Focus on practical advice.");
        
        return prompt.toString();
    }
    
    private String callOllamaAPI(String prompt) {
        try {
            String url = ollamaBaseUrl + "/api/generate";
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", ollamaModel);
            requestBody.put("prompt", prompt);
            requestBody.put("stream", false);
            requestBody.put("options", Map.of(
                "temperature", 0.3,
                "top_p", 0.9,
                "max_tokens", maxTokens
            ));
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            
            String response = restTemplate.postForObject(url, request, String.class);
            
            JsonNode responseJson = objectMapper.readTree(response);
            return responseJson.get("response").asText();
            
        } catch (Exception e) {
            log.error("Error calling Ollama API: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to get AI analysis: " + e.getMessage());
        }
    }
    
    private EvaluationResult parseAIResponse(String aiResponse, Submission submission) {
        try {
            // Extract JSON from AI response
            String jsonResponse = extractJSON(aiResponse);
            
            if (jsonResponse == null) {
                return createFallbackResult(submission, aiResponse);
            }
            
            JsonNode analysisJson = objectMapper.readTree(jsonResponse);
            
            EvaluationResult result = new EvaluationResult();
            result.setOverallScore(analysisJson.path("overallScore").asText("Good"));
            result.setSummary(analysisJson.path("summary").asText("Code analysis completed"));
            
            // Parse compilation analysis
            EvaluationResult.CompilationAnalysis compilation = new EvaluationResult.CompilationAnalysis();
            compilation.setCompiles(submission.isCompiled());
            compilation.setVerdict(analysisJson.path("compilationVerdict").asText(
                submission.isCompiled() ? "Compiles successfully" : "Has compilation errors"
            ));
            compilation.setErrors(submission.isCompiled() ? List.of() : List.of(submission.getErrorMessage()));
            result.setCompilationAnalysis(compilation);
            
            // Parse issues
            List<EvaluationResult.Issue> issues = new ArrayList<>();
            JsonNode issuesNode = analysisJson.path("issues");
            if (issuesNode.isArray()) {
                for (JsonNode issueNode : issuesNode) {
                    EvaluationResult.Issue issue = new EvaluationResult.Issue();
                    issue.setType(issueNode.path("type").asText());
                    issue.setSeverity(issueNode.path("severity").asText());
                    issue.setMessage(issueNode.path("message").asText());
                    issue.setLineNumber(issueNode.path("lineNumber").asInt(0));
                    issue.setSuggestion(issueNode.path("suggestion").asText());
                    issues.add(issue);
                }
            }
            result.setCodeIssues(issues);
            
            // Parse suggestions
            List<EvaluationResult.Suggestion> suggestions = new ArrayList<>();
            JsonNode suggestionsNode = analysisJson.path("suggestions");
            if (suggestionsNode.isArray()) {
                for (JsonNode suggestionNode : suggestionsNode) {
                    EvaluationResult.Suggestion suggestion = new EvaluationResult.Suggestion();
                    suggestion.setCategory(suggestionNode.path("category").asText());
                    suggestion.setTitle(suggestionNode.path("title").asText());
                    suggestion.setDescription(suggestionNode.path("description").asText());
                    suggestion.setPriority(suggestionNode.path("priority").asInt(3));
                    suggestions.add(suggestion);
                }
            }
            result.setImprovements(suggestions);
            
            // Parse performance analysis
            JsonNode perfNode = analysisJson.path("performance");
            EvaluationResult.PerformanceAnalysis performance = new EvaluationResult.PerformanceAnalysis();
            performance.setTimeComplexity(perfNode.path("timeComplexity").asText("Not analyzed"));
            performance.setSpaceComplexity(perfNode.path("spaceComplexity").asText("Not analyzed"));
            performance.setPerformanceRating(perfNode.path("rating").asText("GOOD"));
            
            List<String> optimizationTips = new ArrayList<>();
            JsonNode tipsNode = perfNode.path("optimizationTips");
            if (tipsNode.isArray()) {
                for (JsonNode tip : tipsNode) {
                    optimizationTips.add(tip.asText());
                }
            }
            performance.setOptimizationTips(optimizationTips);
            result.setPerformanceAnalysis(performance);
            
            // Parse code quality
            JsonNode qualityNode = analysisJson.path("codeQuality");
            EvaluationResult.CodeQualityAnalysis quality = new EvaluationResult.CodeQualityAnalysis();
            quality.setReadabilityScore(qualityNode.path("readabilityScore").asInt(7));
            quality.setMaintainabilityScore(qualityNode.path("maintainabilityScore").asInt(7));
            
            List<String> bestPractices = new ArrayList<>();
            JsonNode practicesNode = qualityNode.path("bestPractices");
            if (practicesNode.isArray()) {
                for (JsonNode practice : practicesNode) {
                    bestPractices.add(practice.asText());
                }
            }
            quality.setBestPracticesFollowed(bestPractices);
            
            List<String> violations = new ArrayList<>();
            JsonNode violationsNode = qualityNode.path("violations");
            if (violationsNode.isArray()) {
                for (JsonNode violation : violationsNode) {
                    violations.add(violation.asText());
                }
            }
            quality.setBestPracticesViolated(violations);
            result.setCodeQualityAnalysis(quality);
            
            result.setIsOptimal(analysisJson.path("isOptimal").asBoolean(false));
            result.setOptimizationSuggestions(analysisJson.path("optimizationSuggestions").asText(""));
            
            return result;
            
        } catch (Exception e) {
            log.error("Error parsing AI response: {}", e.getMessage(), e);
            return createFallbackResult(submission, aiResponse);
        }
    }
    
    private String extractJSON(String text) {
        // Try to find JSON in the response
        Pattern jsonPattern = Pattern.compile("\\{.*\\}", Pattern.DOTALL);
        Matcher matcher = jsonPattern.matcher(text);
        
        if (matcher.find()) {
            return matcher.group();
        }
        
        return null;
    }
    
    private EvaluationResult createFallbackResult(Submission submission, String aiResponse) {
        EvaluationResult result = new EvaluationResult();
        result.setOverallScore(submission.isCompiled() ? "Good - Compiles Successfully" : "Needs Work - Compilation Issues");
        result.setSummary("AI provided analysis: " + (aiResponse.length() > 200 ? aiResponse.substring(0, 200) + "..." : aiResponse));
        
        // Basic compilation analysis
        EvaluationResult.CompilationAnalysis compilation = new EvaluationResult.CompilationAnalysis();
        compilation.setCompiles(submission.isCompiled());
        compilation.setVerdict(submission.isCompiled() ? "Code compiles successfully" : "Code has compilation errors");
        compilation.setErrors(submission.isCompiled() ? List.of() : List.of(submission.getErrorMessage()));
        result.setCompilationAnalysis(compilation);
        
        result.setCodeIssues(new ArrayList<>());
        result.setImprovements(new ArrayList<>());
        result.setIsOptimal(submission.isCompiled());
        result.setOptimizationSuggestions("AI analysis completed with basic feedback.");
        
        return result;
    }
    
    private EvaluationResult createErrorResult(Submission submission, String errorMessage) {
        EvaluationResult result = new EvaluationResult();
        result.setOverallScore("Error during analysis");
        result.setSummary("An error occurred during AI analysis: " + errorMessage);
        
        EvaluationResult.CompilationAnalysis compilation = new EvaluationResult.CompilationAnalysis();
        compilation.setCompiles(submission.isCompiled());
        compilation.setVerdict("Analysis interrupted by error");
        result.setCompilationAnalysis(compilation);
        
        result.setCodeIssues(new ArrayList<>());
        result.setImprovements(new ArrayList<>());
        result.setIsOptimal(false);
        result.setOptimizationSuggestions("Please try again or check your code for basic syntax errors.");
        
        return result;
    }
}
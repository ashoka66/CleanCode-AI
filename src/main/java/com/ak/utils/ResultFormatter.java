package com.ak.utils;

import com.ak.dto.EvaluationResultResponseDTO;
import com.ak.model.EvaluationResult;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class ResultFormatter {
    
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss");
    
    /**
     * Formats evaluation result for display in plain English
     */
    public String formatForDisplay(EvaluationResultResponseDTO result) {
        StringBuilder formatted = new StringBuilder();
        
        // Header
        formatted.append("🔍 CleanCode AI Analysis Report\n");
        formatted.append("═══════════════════════════════════\n\n");
        
        // Overall Score
        if (result.getOverallScore() != null) {
            formatted.append("📊 Overall Score: ").append(result.getOverallScore()).append("\n");
        }
        
        // Summary
        if (result.getSummary() != null) {
            formatted.append("📝 Summary: ").append(result.getSummary()).append("\n\n");
        }
        
        // Compilation Results
        if (result.getCompilation() != null) {
            formatted.append("🔨 Compilation Results:\n");
            formatted.append("   Status: ").append(result.getCompilation().isSuccess() ? "✅ SUCCESS" : "❌ FAILED").append("\n");
            formatted.append("   Message: ").append(result.getCompilation().getMessage()).append("\n");
            
            if (!result.getCompilation().getErrors().isEmpty()) {
                formatted.append("   Errors:\n");
                for (String error : result.getCompilation().getErrors()) {
                    formatted.append("   • ").append(error).append("\n");
                }
            }
            formatted.append("\n");
        }
        
        // Execution Results
        if (result.getExecution() != null) {
            formatted.append("⚡ Execution Results:\n");
            formatted.append("   Status: ").append(result.getExecution().isSuccess() ? "✅ SUCCESS" : "❌ FAILED").append("\n");
            formatted.append("   Execution Time: ").append(result.getExecution().getExecutionTime()).append("ms\n");
            
            if (result.getExecution().getOutput() != null && !result.getExecution().getOutput().trim().isEmpty()) {
                formatted.append("   Output:\n");
                formatted.append("   ").append(result.getExecution().getOutput().replace("\n", "\n   ")).append("\n");
            }
            formatted.append("\n");
        }
        
        // AI Analysis
        if (result.getAiAnalysis() != null) {
            formatted.append("🤖 AI Analysis:\n");
            formatted.append("   Verdict: ").append(result.getAiAnalysis().getVerdict()).append("\n");
            if (result.getAiAnalysis().getExplanation() != null) {
                formatted.append("   Analysis: ").append(result.getAiAnalysis().getExplanation()).append("\n");
            }
            formatted.append("   Optimal Code: ").append(result.getAiAnalysis().isOptimal() ? "✅ YES" : "❌ NO").append("\n");
            if (result.getAiAnalysis().getOptimizationSuggestions() != null) {
                formatted.append("   Optimization Tips: ").append(result.getAiAnalysis().getOptimizationSuggestions()).append("\n");
            }
            formatted.append("\n");
        }
        
        // Issues Found
        if (result.getIssues() != null && !result.getIssues().isEmpty()) {
            formatted.append("⚠️ Issues Found:\n");
            for (int i = 0; i < result.getIssues().size(); i++) {
                EvaluationResultResponseDTO.IssueDTO issue = result.getIssues().get(i);
                formatted.append("   ").append(i + 1).append(". ").append(getSeverityIcon(issue.getSeverity()))
                         .append(" ").append(issue.getMessage());
                if (issue.getLineNumber() != null && issue.getLineNumber() > 0) {
                    formatted.append(" (Line ").append(issue.getLineNumber()).append(")");
                }
                formatted.append("\n");
                if (issue.getSuggestion() != null) {
                    formatted.append("      💡 Fix: ").append(issue.getSuggestion()).append("\n");
                }
            }
            formatted.append("\n");
        }
        
        // Suggestions
        if (result.getSuggestions() != null && !result.getSuggestions().isEmpty()) {
            formatted.append("💡 Improvement Suggestions:\n");
            List<EvaluationResultResponseDTO.SuggestionDTO> sortedSuggestions = 
                result.getSuggestions().stream()
                      .sorted((a, b) -> Integer.compare(b.getPriority(), a.getPriority()))
                      .collect(Collectors.toList());
            
            for (int i = 0; i < Math.min(sortedSuggestions.size(), 5); i++) {
                EvaluationResultResponseDTO.SuggestionDTO suggestion = sortedSuggestions.get(i);
                formatted.append("   ").append(i + 1).append(". ").append(suggestion.getTitle()).append("\n");
                formatted.append("      ").append(suggestion.getDescription()).append("\n");
                if (suggestion.getExample() != null) {
                    formatted.append("      Example: ").append(suggestion.getExample()).append("\n");
                }
            }
            formatted.append("\n");
        }
        
        // Performance Metrics
        if (result.getPerformance() != null) {
            formatted.append("🚀 Performance Analysis:\n");
            formatted.append("   Time Complexity: ").append(result.getPerformance().getTimeComplexity()).append("\n");
            formatted.append("   Space Complexity: ").append(result.getPerformance().getSpaceComplexity()).append("\n");
            formatted.append("   Rating: ").append(getPerformanceIcon(result.getPerformance().getRating()))
                     .append(" ").append(result.getPerformance().getRating()).append("\n");
            
            if (result.getPerformance().getOptimizationTips() != null && !result.getPerformance().getOptimizationTips().isEmpty()) {
                formatted.append("   Optimization Tips:\n");
                for (String tip : result.getPerformance().getOptimizationTips()) {
                    formatted.append("   • ").append(tip).append("\n");
                }
            }
            formatted.append("\n");
        }
        
        // Footer
        formatted.append("═══════════════════════════════════\n");
        if (result.getAnalyzedAt() != null) {
            formatted.append("📅 Analyzed on: ").append(result.getAnalyzedAt().format(DISPLAY_FORMATTER)).append("\n");
        }
        if (result.getTotalAnalysisTime() > 0) {
            formatted.append("⏱️ Analysis Time: ").append(formatDuration(result.getTotalAnalysisTime())).append("\n");
        }
        
        return formatted.toString();
    }
    
    /**
     * Creates a concise summary for quick display
     */
    public String createQuickSummary(EvaluationResultResponseDTO result) {
        StringBuilder summary = new StringBuilder();
        
        // Status indicators
        if (result.getCompilation() != null) {
            summary.append(result.getCompilation().isSuccess() ? "✅" : "❌").append(" Compile ");
        }
        
        if (result.getExecution() != null) {
            summary.append(result.getExecution().isSuccess() ? "✅" : "❌").append(" Run ");
        }
        
        if (result.getAiAnalysis() != null) {
            summary.append("🤖 Analyzed ");
        }
        
        // Overall score
        if (result.getOverallScore() != null) {
            summary.append("| Score: ").append(result.getOverallScore());
        }
        
        // Issue count
        if (result.getIssues() != null && !result.getIssues().isEmpty()) {
            long criticalCount = result.getIssues().stream()
                .filter(issue -> "CRITICAL".equals(issue.getSeverity()))
                .count();
            long highCount = result.getIssues().stream()
                .filter(issue -> "HIGH".equals(issue.getSeverity()))
                .count();
            
            if (criticalCount > 0 || highCount > 0) {
                summary.append(" | Issues: ");
                if (criticalCount > 0) summary.append(criticalCount).append(" Critical ");
                if (highCount > 0) summary.append(highCount).append(" High");
            }
        }
        
        return summary.toString();
    }
    
    /**
     * Formats result for JSON response with enhanced readability
     */
    public EvaluationResultResponseDTO enhanceForDisplay(EvaluationResultResponseDTO result) {
        // Add user-friendly messages
        if (result.getCompilation() != null && result.getCompilation().isSuccess()) {
            result.getCompilation().setMessage("🎉 Great! Your code compiles without any errors.");
        }
        
        if (result.getExecution() != null && result.getExecution().isSuccess()) {
            String executionTime = result.getExecution().getExecutionTime() + "ms";
            result.getExecution().setMessage("✅ Code executed successfully in " + executionTime + ".");
        }
        
        // Enhance AI analysis messages
        if (result.getAiAnalysis() != null) {
            if (result.getAiAnalysis().isOptimal()) {
                result.getAiAnalysis().setExplanation("🌟 Excellent work! " + result.getAiAnalysis().getExplanation());
            } else if (result.getIssues() != null && result.getIssues().size() <= 2) {
                result.getAiAnalysis().setExplanation("👍 Good job! Just a few minor improvements suggested. " + 
                                                    result.getAiAnalysis().getExplanation());
            }
        }
        
        return result;
    }
    
    /**
     * Creates a student-friendly explanation
     */
    public String createStudentExplanation(EvaluationResultResponseDTO result) {
        StringBuilder explanation = new StringBuilder();
        
        explanation.append("Hi there! 👋 Here's what I found about your Java code:\n\n");
        
        // Compilation feedback
        if (result.getCompilation() != null) {
            if (result.getCompilation().isSuccess()) {
                explanation.append("✅ **Compilation**: Perfect! Your code has no syntax errors and compiles successfully. This means Java can understand your code structure.\n\n");
            } else {
                explanation.append("❌ **Compilation**: Oops! There are some syntax errors that prevent your code from compiling. Don't worry, this happens to everyone! Here's what needs fixing:\n");
                for (String error : result.getCompilation().getErrors()) {
                    explanation.append("   • ").append(simplifyCompilationError(error)).append("\n");
                }
                explanation.append("\n");
            }
        }
        
        // Execution feedback
        if (result.getExecution() != null) {
            if (result.getExecution().isSuccess()) {
                explanation.append("🚀 **Execution**: Awesome! Your code ran successfully");
                if (result.getExecution().getExecutionTime() > 0) {
                    explanation.append(" in just ").append(result.getExecution().getExecutionTime()).append(" milliseconds");
                }
                explanation.append(".\n\n");
                
                if (result.getExecution().getOutput() != null && !result.getExecution().getOutput().trim().isEmpty()) {
                    explanation.append("📝 **Your Program's Output**:\n");
                    explanation.append("```\n").append(result.getExecution().getOutput()).append("\n```\n\n");
                }
            } else {
                explanation.append("⚠️ **Execution**: Your code compiled but encountered an error while running. This usually means there's a logic issue. Here's what happened:\n");
                if (result.getExecution().getErrorOutput() != null) {
                    explanation.append("```\n").append(simplifyRuntimeError(result.getExecution().getErrorOutput())).append("\n```\n\n");
                }
            }
        }
        
        // Learning points
        if (result.getIssues() != null && !result.getIssues().isEmpty()) {
            explanation.append("📚 **Learning Opportunities**:\n");
            for (EvaluationResultResponseDTO.IssueDTO issue : result.getIssues()) {
                if (!"LOW".equals(issue.getSeverity())) {
                    explanation.append("• **").append(issue.getType().replace("_", " ")).append("**: ")
                              .append(issue.getMessage()).append("\n");
                    if (issue.getSuggestion() != null) {
                        explanation.append("  💡 *Try this*: ").append(issue.getSuggestion()).append("\n");
                    }
                }
            }
            explanation.append("\n");
        }
        
        // Encouragement
        if (result.getAiAnalysis() != null && result.getAiAnalysis().isOptimal()) {
            explanation.append("🌟 **Outstanding!** Your code follows excellent practices. Keep up the great work!\n");
        } else if (result.getCompilation() != null && result.getCompilation().isSuccess()) {
            explanation.append("👍 **Nice work!** Your code works correctly. The suggestions above will help make it even better!\n");
        } else {
            explanation.append("💪 **Keep going!** Programming is about learning from mistakes. Each error teaches you something new!\n");
        }
        
        return explanation.toString();
    }
    
    /**
     * Creates a detailed technical report for professional developers
     */
    public String createTechnicalReport(EvaluationResultResponseDTO result) {
        StringBuilder report = new StringBuilder();
        
        report.append("# Technical Code Analysis Report\n\n");
        
        // Executive Summary
        report.append("## Executive Summary\n");
        if (result.getOverallScore() != null) {
            report.append("**Overall Assessment:** ").append(result.getOverallScore()).append("\n\n");
        }
        if (result.getSummary() != null) {
            report.append(result.getSummary()).append("\n\n");
        }
        
        // Compilation Analysis
        if (result.getCompilation() != null) {
            report.append("## Compilation Analysis\n");
            report.append("- **Status:** ").append(result.getCompilation().isSuccess() ? "PASSED" : "FAILED").append("\n");
            report.append("- **Message:** ").append(result.getCompilation().getMessage()).append("\n");
            
            if (!result.getCompilation().getErrors().isEmpty()) {
                report.append("\n### Compilation Errors:\n");
                for (int i = 0; i < result.getCompilation().getErrors().size(); i++) {
                    report.append(i + 1).append(". `").append(result.getCompilation().getErrors().get(i)).append("`\n");
                }
            }
            
            if (!result.getCompilation().getWarnings().isEmpty()) {
                report.append("\n### Compilation Warnings:\n");
                for (int i = 0; i < result.getCompilation().getWarnings().size(); i++) {
                    report.append(i + 1).append(". `").append(result.getCompilation().getWarnings().get(i)).append("`\n");
                }
            }
            report.append("\n");
        }
        
        // Runtime Analysis
        if (result.getExecution() != null) {
            report.append("## Runtime Analysis\n");
            report.append("- **Execution Status:** ").append(result.getExecution().isSuccess() ? "SUCCESS" : "FAILURE").append("\n");
            report.append("- **Execution Time:** ").append(result.getExecution().getExecutionTime()).append(" ms\n");
            
            if (result.getExecution().getOutput() != null && !result.getExecution().getOutput().trim().isEmpty()) {
                report.append("\n### Program Output:\n");
                report.append("```\n").append(result.getExecution().getOutput()).append("\n```\n");
            }
            
            if (result.getExecution().getErrorOutput() != null) {
                report.append("\n### Runtime Errors:\n");
                report.append("```\n").append(result.getExecution().getErrorOutput()).append("\n```\n");
            }
            report.append("\n");
        }
        
        // Code Quality Metrics
        if (result.getPerformance() != null) {
            report.append("## Performance Metrics\n");
            report.append("- **Time Complexity:** ").append(result.getPerformance().getTimeComplexity()).append("\n");
            report.append("- **Space Complexity:** ").append(result.getPerformance().getSpaceComplexity()).append("\n");
            report.append("- **Performance Rating:** ").append(result.getPerformance().getRating()).append("\n\n");
            
            if (result.getPerformance().getOptimizationTips() != null && !result.getPerformance().getOptimizationTips().isEmpty()) {
                report.append("### Performance Optimization Recommendations:\n");
                for (int i = 0; i < result.getPerformance().getOptimizationTips().size(); i++) {
                    report.append(i + 1).append(". ").append(result.getPerformance().getOptimizationTips().get(i)).append("\n");
                }
                report.append("\n");
            }
        }
        
        // Detailed Issues Analysis
        if (result.getIssues() != null && !result.getIssues().isEmpty()) {
            report.append("## Issues Identified\n\n");
            
            // Group issues by severity
            List<EvaluationResultResponseDTO.IssueDTO> criticalIssues = result.getIssues().stream()
                .filter(issue -> "CRITICAL".equals(issue.getSeverity())).collect(Collectors.toList());
            List<EvaluationResultResponseDTO.IssueDTO> highIssues = result.getIssues().stream()
                .filter(issue -> "HIGH".equals(issue.getSeverity())).collect(Collectors.toList());
            List<EvaluationResultResponseDTO.IssueDTO> mediumIssues = result.getIssues().stream()
                .filter(issue -> "MEDIUM".equals(issue.getSeverity())).collect(Collectors.toList());
            List<EvaluationResultResponseDTO.IssueDTO> lowIssues = result.getIssues().stream()
                .filter(issue -> "LOW".equals(issue.getSeverity())).collect(Collectors.toList());
            
            if (!criticalIssues.isEmpty()) {
                report.append("### 🔴 Critical Issues (").append(criticalIssues.size()).append(")\n");
                for (EvaluationResultResponseDTO.IssueDTO issue : criticalIssues) {
                    appendIssueDetail(report, issue);
                }
                report.append("\n");
            }
            
            if (!highIssues.isEmpty()) {
                report.append("### 🟠 High Priority Issues (").append(highIssues.size()).append(")\n");
                for (EvaluationResultResponseDTO.IssueDTO issue : highIssues) {
                    appendIssueDetail(report, issue);
                }
                report.append("\n");
            }
            
            if (!mediumIssues.isEmpty()) {
                report.append("### 🟡 Medium Priority Issues (").append(mediumIssues.size()).append(")\n");
                for (EvaluationResultResponseDTO.IssueDTO issue : mediumIssues) {
                    appendIssueDetail(report, issue);
                }
                report.append("\n");
            }
            
            if (!lowIssues.isEmpty()) {
                report.append("### 🔵 Low Priority Issues (").append(lowIssues.size()).append(")\n");
                for (EvaluationResultResponseDTO.IssueDTO issue : lowIssues) {
                    appendIssueDetail(report, issue);
                }
                report.append("\n");
            }
        }
        
        // Improvement Recommendations
        if (result.getSuggestions() != null && !result.getSuggestions().isEmpty()) {
            report.append("## Improvement Recommendations\n\n");
            
            // Group suggestions by category
            result.getSuggestions().stream()
                .collect(Collectors.groupingBy(EvaluationResultResponseDTO.SuggestionDTO::getCategory))
                .forEach((category, suggestions) -> {
                    report.append("### ").append(formatCategory(category)).append(" (").append(suggestions.size()).append(")\n");
                    suggestions.stream()
                        .sorted((a, b) -> Integer.compare(b.getPriority(), a.getPriority()))
                        .forEach(suggestion -> {
                            report.append("**").append(suggestion.getTitle()).append("**\n");
                            report.append(suggestion.getDescription()).append("\n");
                            if (suggestion.getExample() != null) {
                                report.append("```java\n").append(suggestion.getExample()).append("\n```\n");
                            }
                            report.append("\n");
                        });
                });
        }
        
        // AI Analysis Summary
        if (result.getAiAnalysis() != null) {
            report.append("## AI Analysis Summary\n");
            report.append("- **Optimization Status:** ").append(result.getAiAnalysis().isOptimal() ? "✅ OPTIMAL" : "❌ CAN BE IMPROVED").append("\n");
            if (result.getAiAnalysis().getVerdict() != null) {
                report.append("- **AI Verdict:** ").append(result.getAiAnalysis().getVerdict()).append("\n");
            }
            if (result.getAiAnalysis().getOptimizationSuggestions() != null) {
                report.append("\n### AI Optimization Suggestions:\n");
                report.append(result.getAiAnalysis().getOptimizationSuggestions()).append("\n");
            }
            report.append("\n");
        }
        
        // Footer
        report.append("---\n");
        report.append("**Report Generated:** ").append(LocalDateTime.now().format(DISPLAY_FORMATTER)).append("\n");
        report.append("**Analysis Engine:** CleanCode AI v1.0\n");
        if (result.getTotalAnalysisTime() > 0) {
            report.append("**Total Analysis Time:** ").append(formatDuration(result.getTotalAnalysisTime())).append("\n");
        }
        
        return report.toString();
    }
    
    /**
     * Creates a compact status message for real-time updates
     */
    public String createStatusMessage(String stage, boolean success, String details) {
        String icon = switch (stage.toUpperCase()) {
            case "COMPILING" -> "🔨";
            case "EXECUTING" -> "⚡";
            case "ANALYZING" -> "🤖";
            case "COMPLETED" -> "✅";
            case "FAILED" -> "❌";
            default -> "🔄";
        };
        
        StringBuilder status = new StringBuilder();
        status.append(icon).append(" ").append(stage.toUpperCase());
        
        if (!success && !"COMPILING".equals(stage.toUpperCase()) && !"EXECUTING".equals(stage.toUpperCase())) {
            status.append(" - FAILED");
        } else if (success && "COMPLETED".equals(stage.toUpperCase())) {
            status.append(" - SUCCESS");
        }
        
        if (details != null && !details.trim().isEmpty()) {
            status.append(": ").append(details);
        }
        
        return status.toString();
    }
    
    /**
     * Creates JSON-formatted result for API responses
     */
    public String createJsonSummary(EvaluationResultResponseDTO result) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            mapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
            
            // Create a simplified view for JSON
            java.util.Map<String, Object> summary = new java.util.HashMap<>();
            summary.put("submissionId", result.getSubmissionId());
            summary.put("status", result.getStatus());
            summary.put("overallScore", result.getOverallScore());
            summary.put("quickSummary", createQuickSummary(result));
            
            if (result.getCompilation() != null) {
                summary.put("compilationSuccess", result.getCompilation().isSuccess());
            }
            
            if (result.getExecution() != null) {
                summary.put("executionSuccess", result.getExecution().isSuccess());
                summary.put("executionTime", result.getExecution().getExecutionTime() + "ms");
            }
            
            if (result.getIssues() != null) {
                summary.put("issueCount", result.getIssues().size());
                summary.put("criticalIssues", result.getIssues().stream()
                    .filter(issue -> "CRITICAL".equals(issue.getSeverity()))
                    .count());
            }
            
            if (result.getAiAnalysis() != null) {
                summary.put("isOptimal", result.getAiAnalysis().isOptimal());
            }
            
            summary.put("analyzedAt", result.getAnalyzedAt());
            
            return mapper.writeValueAsString(summary);
            
        } catch (Exception e) {
            return "{\"error\":\"Failed to create JSON summary\"}";
        }
    }
    
    /**
     * Creates an HTML formatted report for web display
     */
    public String createHtmlReport(EvaluationResultResponseDTO result) {
        StringBuilder html = new StringBuilder();
        
        html.append("<!DOCTYPE html>\n");
        html.append("<html>\n<head>\n");
        html.append("<title>CleanCode AI Analysis Report</title>\n");
        html.append("<style>\n");
        html.append("body { font-family: 'Segoe UI', Arial, sans-serif; margin: 20px; }\n");
        html.append(".header { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 20px; border-radius: 10px; }\n");
        html.append(".section { margin: 20px 0; padding: 15px; border-left: 4px solid #667eea; background: #f8f9fa; }\n");
        html.append(".success { color: #28a745; }\n");
        html.append(".error { color: #dc3545; }\n");
        html.append(".warning { color: #ffc107; }\n");
        html.append(".code { background: #f1f3f4; padding: 10px; border-radius: 5px; font-family: monospace; }\n");
        html.append(".issue { margin: 10px 0; padding: 10px; border-radius: 5px; }\n");
        html.append(".critical { background: #ffebee; border-left: 4px solid #f44336; }\n");
        html.append(".high { background: #fff3e0; border-left: 4px solid #ff9800; }\n");
        html.append(".medium { background: #fffde7; border-left: 4px solid #ffeb3b; }\n");
        html.append(".low { background: #e3f2fd; border-left: 4px solid #2196f3; }\n");
        html.append("</style>\n");
        html.append("</head>\n<body>\n");
        
        // Header
        html.append("<div class='header'>\n");
        html.append("<h1>🔍 CleanCode AI Analysis Report</h1>\n");
        if (result.getOverallScore() != null) {
            html.append("<h2>Overall Score: ").append(result.getOverallScore()).append("</h2>\n");
        }
        html.append("<p>Generated on ").append(LocalDateTime.now().format(DISPLAY_FORMATTER)).append("</p>\n");
        html.append("</div>\n");
        
        // Compilation Section
        if (result.getCompilation() != null) {
            html.append("<div class='section'>\n");
            html.append("<h3>🔨 Compilation Results</h3>\n");
            html.append("<p class='").append(result.getCompilation().isSuccess() ? "success" : "error").append("'>");
            html.append(result.getCompilation().isSuccess() ? "✅ SUCCESS" : "❌ FAILED");
            html.append("</p>\n");
            if (!result.getCompilation().getErrors().isEmpty()) {
                html.append("<h4>Errors:</h4>\n<ul>\n");
                for (String error : result.getCompilation().getErrors()) {
                    html.append("<li class='code'>").append(escapeHtml(error)).append("</li>\n");
                }
                html.append("</ul>\n");
            }
            html.append("</div>\n");
        }
        
        // Execution Section
        if (result.getExecution() != null) {
            html.append("<div class='section'>\n");
            html.append("<h3>⚡ Execution Results</h3>\n");
            html.append("<p class='").append(result.getExecution().isSuccess() ? "success" : "error").append("'>");
            html.append(result.getExecution().isSuccess() ? "✅ SUCCESS" : "❌ FAILED");
            html.append(" (").append(result.getExecution().getExecutionTime()).append("ms)</p>\n");
            
            if (result.getExecution().getOutput() != null && !result.getExecution().getOutput().trim().isEmpty()) {
                html.append("<h4>Output:</h4>\n");
                html.append("<div class='code'>").append(escapeHtml(result.getExecution().getOutput())).append("</div>\n");
            }
            html.append("</div>\n");
        }
        
        // Issues Section
        if (result.getIssues() != null && !result.getIssues().isEmpty()) {
            html.append("<div class='section'>\n");
            html.append("<h3>⚠️ Issues Found (").append(result.getIssues().size()).append(")</h3>\n");
            
            for (EvaluationResultResponseDTO.IssueDTO issue : result.getIssues()) {
                String cssClass = switch (issue.getSeverity()) {
                    case "CRITICAL" -> "critical";
                    case "HIGH" -> "high";
                    case "MEDIUM" -> "medium";
                    default -> "low";
                };
                
                html.append("<div class='issue ").append(cssClass).append("'>\n");
                html.append("<strong>").append(getSeverityIcon(issue.getSeverity())).append(" ")
                    .append(issue.getType().replace("_", " ")).append("</strong>");
                if (issue.getLineNumber() != null && issue.getLineNumber() > 0) {
                    html.append(" (Line ").append(issue.getLineNumber()).append(")");
                }
                html.append("<br>\n");
                html.append(escapeHtml(issue.getMessage()));
                if (issue.getSuggestion() != null) {
                    html.append("<br><em>💡 Suggestion: ").append(escapeHtml(issue.getSuggestion())).append("</em>");
                }
                html.append("</div>\n");
            }
            html.append("</div>\n");
        }
        
        // AI Analysis
        if (result.getAiAnalysis() != null) {
            html.append("<div class='section'>\n");
            html.append("<h3>🤖 AI Analysis</h3>\n");
            html.append("<p><strong>Status:</strong> ").append(result.getAiAnalysis().isOptimal() ? "✅ Optimal" : "❌ Can be improved").append("</p>\n");
            if (result.getAiAnalysis().getExplanation() != null) {
                html.append("<p>").append(escapeHtml(result.getAiAnalysis().getExplanation())).append("</p>\n");
            }
            html.append("</div>\n");
        }
        
        html.append("</body>\n</html>");
        
        return html.toString();
    }
    
    // Helper methods
    private String getSeverityIcon(String severity) {
        return switch (severity) {
            case "CRITICAL" -> "🔴";
            case "HIGH" -> "🟠";
            case "MEDIUM" -> "🟡";
            case "LOW" -> "🔵";
            default -> "ℹ️";
        };
    }
    
    private String getPerformanceIcon(String rating) {
        return switch (rating) {
            case "EXCELLENT" -> "🌟";
            case "GOOD" -> "👍";
            case "AVERAGE" -> "👌";
            case "POOR" -> "⚠️";
            default -> "📊";
        };
    }
    
    private String formatDuration(long milliseconds) {
        if (milliseconds < 1000) {
            return milliseconds + "ms";
        } else if (milliseconds < 60000) {
            return String.format("%.1fs", milliseconds / 1000.0);
        } else {
            long minutes = milliseconds / 60000;
            long seconds = (milliseconds % 60000) / 1000;
            return minutes + "m " + seconds + "s";
        }
    }
    
    private String simplifyCompilationError(String error) {
        // Simplify common Java compilation errors for students
        if (error.contains("cannot find symbol")) {
            return "Variable or method name not recognized. Check spelling and make sure it's declared.";
        }
        if (error.contains("';' expected")) {
            return "Missing semicolon (;) at the end of a statement.";
        }
        if (error.contains("')' expected")) {
            return "Missing closing parenthesis ')' somewhere in your code.";
        }
        if (error.contains("'}' expected")) {
            return "Missing closing brace '}' - check that all opening braces '{' have matching closing ones.";
        }
        return error;
    }
    
    private String simplifyRuntimeError(String error) {
        // Simplify common Java runtime errors
        if (error.contains("NullPointerException")) {
            return "NullPointerException: You're trying to use a variable that doesn't point to anything (null). Make sure to initialize your variables!";
        }
        if (error.contains("ArrayIndexOutOfBoundsException")) {
            return "ArrayIndexOutOfBoundsException: You're trying to access an array position that doesn't exist. Check your array indices!";
        }
        if (error.contains("NumberFormatException")) {
            return "NumberFormatException: You're trying to convert text to a number, but the text isn't a valid number format.";
        }
        return error;
    }
    
    private void appendIssueDetail(StringBuilder report, EvaluationResultResponseDTO.IssueDTO issue) {
        report.append("**").append(issue.getType().replace("_", " ")).append("**");
        if (issue.getLineNumber() != null && issue.getLineNumber() > 0) {
            report.append(" (Line ").append(issue.getLineNumber()).append(")");
        }
        report.append("\n");
        report.append("- *Problem:* ").append(issue.getMessage()).append("\n");
        if (issue.getSuggestion() != null) {
            report.append("- *Solution:* ").append(issue.getSuggestion()).append("\n");
        }
        report.append("\n");
    }
    
    private String formatCategory(String category) {
        return switch (category) {
            case "PERFORMANCE" -> "🚀 Performance Optimizations";
            case "READABILITY" -> "📖 Code Readability";
            case "BEST_PRACTICES" -> "✨ Best Practices";
            case "SECURITY" -> "🔒 Security Improvements";
            case "MAINTAINABILITY" -> "🔧 Maintainability";
            default -> category.replace("_", " ");
        };
    }
    
    private String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;")
                   .replace("\n", "<br>");
    }
}
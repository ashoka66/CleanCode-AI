package com.ak.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class CodeExecutor {
    
    private static final String JAVA_CLASS_TEMPLATE = 
        "import java.util.*;\n" +
        "import java.io.*;\n" +
        "import java.math.*;\n" +
        "%s\n";
    
    private final ExecutorService executorService = Executors.newCachedThreadPool();
    
    /**
     * Analyzes Java code and provides metadata
     */
    public CodeAnalysis analyzeCode(String sourceCode) {
        CodeAnalysis analysis = new CodeAnalysis();
        
        // Extract class name
        analysis.setClassName(extractClassName(sourceCode));
        
        // Extract method names
        analysis.setMethodNames(extractMethodNames(sourceCode));
        
        // Check for main method
        analysis.setHasMainMethod(sourceCode.contains("public static void main"));
        
        // Estimate complexity
        analysis.setComplexityScore(calculateComplexity(sourceCode));
        
        // Check for common patterns
        analysis.setHasLoops(containsLoops(sourceCode));
        analysis.setHasRecursion(containsRecursion(sourceCode));
        analysis.setHasFileOperations(containsFileOperations(sourceCode));
        
        // Count lines
        analysis.setLineCount(sourceCode.split("\n").length);
        
        // Extract imports
        analysis.setImports(extractImports(sourceCode));
        
        return analysis;
    }
    
    /**
     * Wraps code in a class if it's just a method or code snippet
     */
    public String wrapCodeIfNeeded(String sourceCode) {
        // Check if code already has a class definition
        if (sourceCode.contains("class ") && sourceCode.contains("{")) {
            return sourceCode;
        }
        
        // Check if it's just a main method
        if (sourceCode.contains("public static void main")) {
            String className = "Main";
            return String.format(
                "public class %s {\n%s\n}",
                className,
                sourceCode
            );
        }
        
        // If it's just a method or code snippet, wrap it in a main method
        String className = "Main";
        return String.format(
            "public class %s {\n" +
            "    public static void main(String[] args) {\n" +
            "        %s\n" +
            "    }\n" +
            "}",
            className,
            indentCode(sourceCode, 2)
        );
    }
    
    /**
     * Validates Java syntax using basic patterns
     */
    public ValidationResult validateSyntax(String sourceCode) {
        ValidationResult result = new ValidationResult();
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        
        // Check for balanced braces
        if (!areBalanced(sourceCode, '{', '}')) {
            errors.add("Unbalanced curly braces { }");
        }
        
        // Check for balanced parentheses
        if (!areBalanced(sourceCode, '(', ')')) {
            errors.add("Unbalanced parentheses ( )");
        }
        
        // Check for balanced brackets
        if (!areBalanced(sourceCode, '[', ']')) {
            errors.add("Unbalanced square brackets [ ]");
        }
        
        // Check for unclosed strings
        if (hasUnclosedStrings(sourceCode)) {
            errors.add("Unclosed string literals");
        }
        
        // Common warnings
        if (!sourceCode.contains("public class")) {
            warnings.add("No public class found");
        }
        
        if (sourceCode.contains("System.out.print") && !sourceCode.contains("\\n")) {
            warnings.add("Consider adding line breaks to output for better readability");
        }
        
        result.setValid(errors.isEmpty());
        result.setErrors(errors);
        result.setWarnings(warnings);
        
        return result;
    }
    
    /**
     * Creates secure execution environment
     */
    public Path createSecureExecutionEnvironment() throws IOException {
        Path tempDir = Files.createTempDirectory("secure_java_exec_");
        
        // Set directory permissions (Unix-like systems)
        try {
            Set<PosixFilePermission> permissions = EnumSet.of(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.OWNER_EXECUTE
            );
            Files.setPosixFilePermissions(tempDir, permissions);
        } catch (UnsupportedOperationException e) {
            // Windows doesn't support POSIX permissions
            log.debug("POSIX permissions not supported on this system");
        }
        
        return tempDir;
    }
    
    /**
     * Monitors execution resources
     */
    public ExecutionMonitor createExecutionMonitor(long maxMemoryMB, long timeoutMs) {
        return new ExecutionMonitor(maxMemoryMB, timeoutMs);
    }
    
    // Private helper methods
    
    private String extractClassName(String sourceCode) {
        Pattern pattern = Pattern.compile("public\\s+class\\s+(\\w+)");
        Matcher matcher = pattern.matcher(sourceCode);
        
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        // Check for non-public class
        pattern = Pattern.compile("class\\s+(\\w+)");
        matcher = pattern.matcher(sourceCode);
        
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        return "Main";
    }
    
    private List<String> extractMethodNames(String sourceCode) {
        List<String> methods = new ArrayList<>();
        Pattern pattern = Pattern.compile("(?:public|private|protected)?\\s*(?:static)?\\s*\\w+\\s+(\\w+)\\s*\\([^)]*\\)\\s*\\{");
        Matcher matcher = pattern.matcher(sourceCode);
        
        while (matcher.find()) {
            methods.add(matcher.group(1));
        }
        
        return methods;
    }
    
    private int calculateComplexity(String sourceCode) {
        int complexity = 1; // Base complexity
        
        // Add complexity for control structures
        complexity += countOccurrences(sourceCode, "\\bif\\b");
        complexity += countOccurrences(sourceCode, "\\belse\\b");
        complexity += countOccurrences(sourceCode, "\\bfor\\b");
        complexity += countOccurrences(sourceCode, "\\bwhile\\b");
        complexity += countOccurrences(sourceCode, "\\bswitch\\b");
        complexity += countOccurrences(sourceCode, "\\bcatch\\b");
        complexity += countOccurrences(sourceCode, "\\b&&\\b");
        complexity += countOccurrences(sourceCode, "\\b\\|\\|\\b");
        
        return complexity;
    }
    
    private boolean containsLoops(String sourceCode) {
        return sourceCode.matches(".*\\b(for|while|do)\\b.*");
    }
    
    private boolean containsRecursion(String sourceCode) {
        // Simple heuristic: look for method calls that might be recursive
        List<String> methodNames = extractMethodNames(sourceCode);
        for (String methodName : methodNames) {
            if (sourceCode.contains(methodName + "(") && 
                countOccurrences(sourceCode, "\\b" + methodName + "\\s*\\(") > 1) {
                return true;
            }
        }
        return false;
    }
    
    private boolean containsFileOperations(String sourceCode) {
        return sourceCode.contains("FileReader") || 
               sourceCode.contains("FileWriter") ||
               sourceCode.contains("BufferedReader") ||
               sourceCode.contains("BufferedWriter") ||
               sourceCode.contains("File(") ||
               sourceCode.contains("Files.");
    }
    
    private List<String> extractImports(String sourceCode) {
        List<String> imports = new ArrayList<>();
        Pattern pattern = Pattern.compile("import\\s+([^;]+);");
        Matcher matcher = pattern.matcher(sourceCode);
        
        while (matcher.find()) {
            imports.add(matcher.group(1));
        }
        
        return imports;
    }
    
    private String indentCode(String code, int spaces) {
        String indent = " ".repeat(spaces * 4);
        return Arrays.stream(code.split("\n"))
                .map(line -> indent + line)
                .collect(java.util.stream.Collectors.joining("\n"));
    }
    
    private boolean areBalanced(String str, char open, char close) {
        int count = 0;
        boolean inString = false;
        boolean inChar = false;
        
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            
            // Handle string literals
            if (c == '"' && (i == 0 || str.charAt(i - 1) != '\\')) {
                inString = !inString;
            }
            
            // Handle character literals
            if (c == '\'' && (i == 0 || str.charAt(i - 1) != '\\')) {
                inChar = !inChar;
            }
            
            // Skip if inside string or character literal
            if (inString || inChar) {
                continue;
            }
            
            if (c == open) {
                count++;
            } else if (c == close) {
                count--;
                if (count < 0) {
                    return false;
                }
            }
        }
        
        return count == 0;
    }
    
    private boolean hasUnclosedStrings(String sourceCode) {
        boolean inString = false;
        
        for (int i = 0; i < sourceCode.length(); i++) {
            char c = sourceCode.charAt(i);
            
            if (c == '"' && (i == 0 || sourceCode.charAt(i - 1) != '\\')) {
                inString = !inString;
            }
        }
        
        return inString;
    }
    
    private int countOccurrences(String text, String pattern) {
        Pattern p = Pattern.compile(pattern);
        Matcher m = p.matcher(text);
        int count = 0;
        while (m.find()) {
            count++;
        }
        return count;
    }
    
    // Inner classes
    
    public static class CodeAnalysis {
        private String className;
        private List<String> methodNames;
        private boolean hasMainMethod;
        private int complexityScore;
        private boolean hasLoops;
        private boolean hasRecursion;
        private boolean hasFileOperations;
        private int lineCount;
        private List<String> imports;
        
        // Getters and setters
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        public List<String> getMethodNames() { return methodNames; }
        public void setMethodNames(List<String> methodNames) { this.methodNames = methodNames; }
        public boolean isHasMainMethod() { return hasMainMethod; }
        public void setHasMainMethod(boolean hasMainMethod) { this.hasMainMethod = hasMainMethod; }
        public int getComplexityScore() { return complexityScore; }
        public void setComplexityScore(int complexityScore) { this.complexityScore = complexityScore; }
        public boolean isHasLoops() { return hasLoops; }
        public void setHasLoops(boolean hasLoops) { this.hasLoops = hasLoops; }
        public boolean isHasRecursion() { return hasRecursion; }
        public void setHasRecursion(boolean hasRecursion) { this.hasRecursion = hasRecursion; }
        public boolean isHasFileOperations() { return hasFileOperations; }
        public void setHasFileOperations(boolean hasFileOperations) { this.hasFileOperations = hasFileOperations; }
        public int getLineCount() { return lineCount; }
        public void setLineCount(int lineCount) { this.lineCount = lineCount; }
        public List<String> getImports() { return imports; }
        public void setImports(List<String> imports) { this.imports = imports; }
    }
    
    public static class ValidationResult {
        private boolean valid;
        private List<String> errors;
        private List<String> warnings;
        
        // Getters and setters
        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
        public List<String> getErrors() { return errors; }
        public void setErrors(List<String> errors) { this.errors = errors; }
        public List<String> getWarnings() { return warnings; }
        public void setWarnings(List<String> warnings) { this.warnings = warnings; }
    }
    
    public static class ExecutionMonitor {
        private final long maxMemoryMB;
        private final long timeoutMs;
        private long startTime;
        
        public ExecutionMonitor(long maxMemoryMB, long timeoutMs) {
            this.maxMemoryMB = maxMemoryMB;
            this.timeoutMs = timeoutMs;
            this.startTime = System.currentTimeMillis();
        }
        
        public boolean isTimeoutExceeded() {
            return (System.currentTimeMillis() - startTime) > timeoutMs;
        }
        
        public boolean isMemoryExceeded() {
            Runtime runtime = Runtime.getRuntime();
            long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
            return usedMemory > maxMemoryMB;
        }
        
        public long getElapsedTime() {
            return System.currentTimeMillis() - startTime;
        }
    }
}
package com.ak.service;

import com.ak.model.Submission;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.tools.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class CodeExecutionService {
    
    @Value("${code.execution.timeout}")
    private long executionTimeout;
    
    @Value("${code.temp-directory}")
    private String tempDirectory;
    
    private final ExecutorService executorService = Executors.newCachedThreadPool();
    
    public CompilationResult compileJavaCode(String sourceCode, String className) {
        try {
            log.info("Starting compilation for class: {}", className);
            
            // Create temporary directory for compilation
            Path tempDir = createTempDirectory();
            
            // Extract class name from code if not provided
            if (className == null || className.isEmpty()) {
                className = extractClassName(sourceCode);
            }
            
            // Write source code to file
            Path sourceFile = tempDir.resolve(className + ".java");
            Files.write(sourceFile, sourceCode.getBytes());
            
            // Compile the code
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) {
                return CompilationResult.error("Java compiler not available. Please ensure JDK is installed.");
            }
            
            // Capture compilation output
            StringWriter compilationOutput = new StringWriter();
            StandardJavaFileManager fileManager = compiler.getStandardFileManager(null, null, null);
            
            Iterable<? extends JavaFileObject> compilationUnits = 
                fileManager.getJavaFileObjectsFromFiles(Arrays.asList(sourceFile.toFile()));
            
            List<String> options = Arrays.asList(
                "-d", tempDir.toString(),
                "-classpath", System.getProperty("java.class.path")
            );
            
            JavaCompiler.CompilationTask task = compiler.getTask(
                compilationOutput, 
                fileManager, 
                null, 
                options, 
                null, 
                compilationUnits
            );
            
            boolean success = task.call();
            fileManager.close();
            
            CompilationResult result = new CompilationResult();
            result.setSuccess(success);
            result.setOutput(compilationOutput.toString());
            result.setCompiledClassPath(success ? tempDir.resolve(className + ".class").toString() : null);
            result.setTempDirectory(tempDir.toString());
            result.setClassName(className);
            
            log.info("Compilation completed for class: {} - Success: {}", className, success);
            return result;
            
        } catch (Exception e) {
            log.error("Compilation error: {}", e.getMessage(), e);
            return CompilationResult.error("Compilation failed: " + e.getMessage());
        }
    }
    
    public ExecutionResult executeJavaCode(CompilationResult compilationResult, List<String> testInputs) {
        if (!compilationResult.isSuccess()) {
            return ExecutionResult.error("Cannot execute: compilation failed");
        }
        
        try {
            log.info("Starting execution for class: {}", compilationResult.getClassName());
            
            ExecutionResult result = new ExecutionResult();
            List<String> outputs = new ArrayList<>();
            List<String> errors = new ArrayList<>();
            
            // If no test inputs provided, run without input
            if (testInputs == null || testInputs.isEmpty()) {
                testInputs = Arrays.asList("");
            }
            
            long totalExecutionTime = 0;
            
            for (String input : testInputs) {
                ExecutionResult singleResult = executeSingleRun(compilationResult, input);
                outputs.add(singleResult.getOutput());
                if (singleResult.getError() != null) {
                    errors.add(singleResult.getError());
                }
                totalExecutionTime += singleResult.getExecutionTime();
                
                if (!singleResult.isSuccess()) {
                    result.setSuccess(false);
                    break;
                }
            }
            
            result.setSuccess(errors.isEmpty());
            result.setOutput(String.join("\n---\n", outputs));
            result.setError(errors.isEmpty() ? null : String.join("\n", errors));
            result.setExecutionTime(totalExecutionTime);
            
            log.info("Execution completed for class: {} - Success: {}", compilationResult.getClassName(), result.isSuccess());
            return result;
            
        } catch (Exception e) {
            log.error("Execution error: {}", e.getMessage(), e);
            return ExecutionResult.error("Execution failed: " + e.getMessage());
        }
    }
    
    private ExecutionResult executeSingleRun(CompilationResult compilationResult, String input) {
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(
                "java",
                "-cp", compilationResult.getTempDirectory(),
                compilationResult.getClassName()
            );
            
            processBuilder.directory(new File(compilationResult.getTempDirectory()));
            Process process = processBuilder.start();
            
            // Provide input to the process
            if (input != null && !input.isEmpty()) {
                try (PrintWriter writer = new PrintWriter(process.getOutputStream())) {
                    writer.println(input);
                    writer.flush();
                }
            }
            
            // Capture output and errors with timeout
            Future<String> outputFuture = executorService.submit(() -> readStream(process.getInputStream()));
            Future<String> errorFuture = executorService.submit(() -> readStream(process.getErrorStream()));
            
            long startTime = System.currentTimeMillis();
            boolean finished = process.waitFor(executionTimeout, TimeUnit.MILLISECONDS);
            long executionTime = System.currentTimeMillis() - startTime;
            
            if (!finished) {
                process.destroyForcibly();
                return ExecutionResult.timeout("Execution timed out after " + executionTimeout + "ms");
            }
            
            String output = outputFuture.get(1, TimeUnit.SECONDS);
            String error = errorFuture.get(1, TimeUnit.SECONDS);
            
            ExecutionResult result = new ExecutionResult();
            result.setSuccess(process.exitValue() == 0);
            result.setOutput(output);
            result.setError(error.isEmpty() ? null : error);
            result.setExecutionTime(executionTime);
            result.setExitCode(process.exitValue());
            
            return result;
            
        } catch (TimeoutException e) {
            return ExecutionResult.timeout("Execution timed out");
        } catch (Exception e) {
            return ExecutionResult.error("Execution error: " + e.getMessage());
        }
    }
    
    private String readStream(InputStream inputStream) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            return output.toString().trim();
        } catch (IOException e) {
            return "Error reading stream: " + e.getMessage();
        }
    }
    
    private Path createTempDirectory() throws IOException {
        Path baseDir = Paths.get(tempDirectory);
        if (!Files.exists(baseDir)) {
            Files.createDirectories(baseDir);
        }
        return Files.createTempDirectory(baseDir, "code_execution_");
    }
    
    private String extractClassName(String sourceCode) {
        Pattern pattern = Pattern.compile("public\\s+class\\s+(\\w+)");
        Matcher matcher = pattern.matcher(sourceCode);
        
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        // Fallback to looking for any class declaration
        pattern = Pattern.compile("class\\s+(\\w+)");
        matcher = pattern.matcher(sourceCode);
        
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        // Default class name
        return "Main";
    }
    
    public void cleanupTempDirectory(String tempDirPath) {
        try {
            Path tempDir = Paths.get(tempDirPath);
            if (Files.exists(tempDir)) {
                Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
            }
        } catch (Exception e) {
            log.warn("Failed to cleanup temp directory: {}", tempDirPath, e);
        }
    }
    
    // Inner classes for results
    public static class CompilationResult {
        private boolean success;
        private String output;
        private String error;
        private String compiledClassPath;
        private String tempDirectory;
        private String className;
        
        public static CompilationResult error(String message) {
            CompilationResult result = new CompilationResult();
            result.success = false;
            result.error = message;
            return result;
        }
        
        // Getters and setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getOutput() { return output; }
        public void setOutput(String output) { this.output = output; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
        public String getCompiledClassPath() { return compiledClassPath; }
        public void setCompiledClassPath(String compiledClassPath) { this.compiledClassPath = compiledClassPath; }
        public String getTempDirectory() { return tempDirectory; }
        public void setTempDirectory(String tempDirectory) { this.tempDirectory = tempDirectory; }
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
    }
    
    public static class ExecutionResult {
        private boolean success;
        private String output;
        private String error;
        private long executionTime;
        private int exitCode;
        
        public static ExecutionResult error(String message) {
            ExecutionResult result = new ExecutionResult();
            result.success = false;
            result.error = message;
            return result;
        }
        
        public static ExecutionResult timeout(String message) {
            ExecutionResult result = new ExecutionResult();
            result.success = false;
            result.error = message;
            result.executionTime = -1; // Indicates timeout
            return result;
        }
        
        // Getters and setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getOutput() { return output; }
        public void setOutput(String output) { this.output = output; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
        public long getExecutionTime() { return executionTime; }
        public void setExecutionTime(long executionTime) { this.executionTime = executionTime; }
        public int getExitCode() { return exitCode; }
        public void setExitCode(int exitCode) { this.exitCode = exitCode; }
    }
}
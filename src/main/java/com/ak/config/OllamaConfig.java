package com.ak.config;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
public class OllamaConfig {
    
    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;
    
    @Value("${ollama.model}")
    private String ollamaModel;
    
    @Value("${ollama.timeout}")
    private long timeout;
    
    @Bean("ollamaRestTemplate")
    public RestTemplate ollamaRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) timeout);
        factory.setReadTimeout((int) timeout);
        
        return new RestTemplate(factory);
    }
    
    @PostConstruct
    public void validateOllamaConnection() {
        try {
            log.info("Validating Ollama connection at: {}", ollamaBaseUrl);
            
            URL url = new URL(ollamaBaseUrl + "/api/tags");
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            
            int responseCode = connection.getResponseCode();
            if (responseCode == 200) {
                log.info("✅ Ollama connection successful!");
                log.info("🤖 Configured model: {}", ollamaModel);
                validateModel();
            } else {
                log.warn("⚠️ Ollama connection returned status code: {}. Please ensure Ollama is running.", responseCode);
                log.warn("🔧 To start Ollama, run: ollama serve");
            }
            
        } catch (IOException e) {
            log.error("❌ Failed to connect to Ollama at {}", ollamaBaseUrl);
            log.error("🔧 Please ensure:");
            log.error("   1. Ollama is installed and running (ollama serve)");
            log.error("   2. Ollama is accessible at {}", ollamaBaseUrl);
            log.error("   3. Your model '{}' is pulled (ollama pull {})", ollamaModel, ollamaModel);
        }
    }
    
    private void validateModel() {
        try {
            // Check if the specified model is available
            RestTemplate restTemplate = ollamaRestTemplate();
            String response = restTemplate.getForObject(ollamaBaseUrl + "/api/tags", String.class);
            
            if (response != null && response.contains(ollamaModel)) {
                log.info("✅ Model '{}' is available and ready!", ollamaModel);
            } else {
                log.warn("⚠️ Model '{}' not found in Ollama.", ollamaModel);
                log.warn("🔧 To install the model, run: ollama pull {}", ollamaModel);
                log.warn("📋 Available alternatives: codellama:7b, codellama:13b, deepseek-coder:6.7b");
            }
            
        } catch (Exception e) {
            log.warn("⚠️ Could not validate model availability: {}", e.getMessage());
            log.info("🔧 To install {}, run: ollama pull {}", ollamaModel, ollamaModel);
        }
    }
    
    @Bean
    public OllamaProperties ollamaProperties() {
        OllamaProperties properties = new OllamaProperties();
        properties.setBaseUrl(ollamaBaseUrl);
        properties.setModel(ollamaModel);
        properties.setTimeout(timeout);
        return properties;
    }
    
    public static class OllamaProperties {
        private String baseUrl;
        private String model;
        private long timeout;
        
        // Getters and setters
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public long getTimeout() { return timeout; }
        public void setTimeout(long timeout) { this.timeout = timeout; }
    }
}
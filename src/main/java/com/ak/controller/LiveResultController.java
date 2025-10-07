package com.ak.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;

import com.ak.dto.LiveResultDTO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
public class LiveResultController {
    
    private final SimpMessagingTemplate messagingTemplate;
    
    @MessageMapping("/connect/{sessionId}")
    @SendTo("/topic/submissions/{sessionId}")
    public LiveResultDTO handleConnection(@DestinationVariable String sessionId, Map<String, Object> message) {
        log.info("WebSocket connection established for session: {}", sessionId);
        
        return LiveResultDTO.builder()
                .sessionId(sessionId)
                .updateType(LiveResultDTO.UpdateType.STATUS_CHANGE)
                .stage("CONNECTED")
                .message("Connected to CleanCode AI - Ready to analyze your code!")
                .timestamp(LocalDateTime.now())
                .progressPercentage(0)
                .isError(false)
                .build();
    }
    
    @MessageMapping("/ping/{sessionId}")
    @SendTo("/topic/submissions/{sessionId}")
    public Map<String, Object> handlePing(@DestinationVariable String sessionId, Map<String, Object> message) {
        log.debug("Ping received for session: {}", sessionId);
        
        Map<String, Object> pong = new HashMap<>();
        pong.put("type", "PONG");
        pong.put("sessionId", sessionId);
        pong.put("timestamp", LocalDateTime.now());
        pong.put("message", "Connection is active");
        
        return pong;
    }
    
    @MessageMapping("/disconnect/{sessionId}")
    public void handleDisconnection(@DestinationVariable String sessionId, Map<String, Object> message) {
        log.info("WebSocket disconnection for session: {}", sessionId);
        
        LiveResultDTO disconnectionUpdate = LiveResultDTO.builder()
                .sessionId(sessionId)
                .updateType(LiveResultDTO.UpdateType.STATUS_CHANGE)
                .stage("DISCONNECTED")
                .message("Session disconnected")
                .timestamp(LocalDateTime.now())
                .isError(false)
                .build();
        
        messagingTemplate.convertAndSend("/topic/submissions/" + sessionId, disconnectionUpdate);
    }
    
    // Method to send custom updates (can be called by services)
    public void sendCustomUpdate(String sessionId, String stage, String message, Object data) {
        LiveResultDTO update = LiveResultDTO.builder()
                .sessionId(sessionId)
                .updateType(LiveResultDTO.UpdateType.STATUS_CHANGE)
                .stage(stage)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .isError(false)
                .build();
        
        messagingTemplate.convertAndSend("/topic/submissions/" + sessionId, update);
        log.debug("Sent custom update to session {}: {}", sessionId, message);
    }
}
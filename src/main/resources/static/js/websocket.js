// WebSocket Service for real-time updates
const WebSocketService = {
    ws: null,
    url: 'ws://localhost:8081/api/ws',
    currentSessionId: null,
    messageHandlers: {},

    /**
     * Connect to WebSocket
     */
    connect: (sessionId) => {
        return new Promise((resolve, reject) => {
            try {
                WebSocketService.currentSessionId = sessionId;
                const wsUrl = `${WebSocketService.url}?sessionId=${sessionId}`;
                
                WebSocketService.ws = new WebSocket(wsUrl);

                WebSocketService.ws.onopen = () => {
                    console.log('WebSocket connected');
                    WebSocketService.sendMessage('connect', { sessionId });
                    resolve();
                };

                WebSocketService.ws.onmessage = (event) => {
                    try {
                        const data = JSON.parse(event.data);
                        console.log('WebSocket message received:', data);
                        
                        // Call handlers
                        if (WebSocketService.messageHandlers.onMessage) {
                            WebSocketService.messageHandlers.onMessage(data);
                        }

                        // Handle specific update types
                        if (data.updateType === 'STATUS_CHANGE') {
                            if (WebSocketService.messageHandlers.onStatusChange) {
                                WebSocketService.messageHandlers.onStatusChange(data);
                            }
                        } else if (data.updateType === 'COMPILATION_RESULT') {
                            if (WebSocketService.messageHandlers.onCompilationResult) {
                                WebSocketService.messageHandlers.onCompilationResult(data);
                            }
                        } else if (data.updateType === 'EXECUTION_RESULT') {
                            if (WebSocketService.messageHandlers.onExecutionResult) {
                                WebSocketService.messageHandlers.onExecutionResult(data);
                            }
                        } else if (data.updateType === 'AI_ANALYSIS_RESULT') {
                            if (WebSocketService.messageHandlers.onAIAnalysisResult) {
                                WebSocketService.messageHandlers.onAIAnalysisResult(data);
                            }
                        } else if (data.updateType === 'COMPLETED') {
                            if (WebSocketService.messageHandlers.onCompleted) {
                                WebSocketService.messageHandlers.onCompleted(data);
                            }
                        } else if (data.updateType === 'ERROR') {
                            if (WebSocketService.messageHandlers.onError) {
                                WebSocketService.messageHandlers.onError(data);
                            }
                        }
                    } catch (error) {
                        console.error('Error parsing WebSocket message:', error);
                    }
                };

                WebSocketService.ws.onerror = (error) => {
                    console.error('WebSocket error:', error);
                    if (WebSocketService.messageHandlers.onError) {
                        WebSocketService.messageHandlers.onError({
                            error: true,
                            message: 'WebSocket connection error'
                        });
                    }
                    reject(error);
                };

                WebSocketService.ws.onclose = () => {
                    console.log('WebSocket disconnected');
                };

            } catch (error) {
                console.error('Error connecting to WebSocket:', error);
                reject(error);
            }
        });
    },

    /**
     * Send message through WebSocket
     */
    sendMessage: (type, data) => {
        if (WebSocketService.ws && WebSocketService.ws.readyState === WebSocket.OPEN) {
            const message = {
                type,
                ...data
            };
            WebSocketService.ws.send(JSON.stringify(message));
        } else {
            console.warn('WebSocket not connected');
        }
    },

    /**
     * Register message handler
     */
    on: (eventType, handler) => {
        WebSocketService.messageHandlers[eventType] = handler;
    },

    /**
     * Disconnect WebSocket
     */
    disconnect: () => {
        if (WebSocketService.ws) {
            WebSocketService.ws.close();
        }
    }
};
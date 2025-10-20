// Global state
let appState = {
    sessionId: null,
    submissionId: null,
    currentResult: null,
    isAnalyzing: false
};

// Initialize application
document.addEventListener('DOMContentLoaded', () => {
    console.log('DOM loaded, initializing app...');
    initializeApp();
    setupEventListeners();
});

/**
 * Initialize the application
 */
function initializeApp() {
    // Generate or retrieve session ID
    appState.sessionId = generateSessionId();
    document.getElementById('sessionId').textContent = appState.sessionId.substring(0, 8);
    
    console.log('Session ID:', appState.sessionId);
    
    // Check backend health
    checkBackendHealth();
    
    // Setup character counter
    setupCharacterCounter();
}

/**
 * Generate or retrieve session ID
 */
function generateSessionId() {
    let sessionId = localStorage.getItem('sessionId');
    if (!sessionId) {
        sessionId = 'session_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
        localStorage.setItem('sessionId', sessionId);
    }
    return sessionId;
}

/**
 * Check backend health
 */
function checkBackendHealth() {
    console.log('Checking backend health...');
    fetch('/api/submissions/health')
        .then(response => response.json())
        .then(data => {
            console.log('Backend is healthy:', data);
        })
        .catch(error => {
            console.warn('Backend health check failed:', error);
            // Don't show error - continue anyway
        });
}

/**
 * Setup event listeners
 */
function setupEventListeners() {
    // Form submission
    const form = document.getElementById('codeForm');
    if (form) {
        form.addEventListener('submit', handleFormSubmit);
        console.log('Form listener attached');
    }
    
    // Tab switching
    document.querySelectorAll('.tab-btn').forEach(btn => {
        btn.addEventListener('click', switchTab);
    });
    
    // Character counter
    const sourceCode = document.getElementById('sourceCode');
    if (sourceCode) {
        sourceCode.addEventListener('input', updateCharacterCount);
        console.log('Character counter attached');
    }
}

/**
 * Setup character counter
 */
function setupCharacterCounter() {
    const sourceCode = document.getElementById('sourceCode');
    if (sourceCode) {
        sourceCode.addEventListener('input', updateCharacterCount);
    }
}

/**
 * Update character count
 */
function updateCharacterCount() {
    const sourceCode = document.getElementById('sourceCode');
    const count = sourceCode.value.length;
    document.getElementById('charCount').textContent = count;
    
    if (count > 50000) {
        showError('Source code exceeds maximum length of 50,000 characters');
        sourceCode.value = sourceCode.value.substring(0, 50000);
    }
}

/**
 * Handle form submission
 */
async function handleFormSubmit(e) {
    e.preventDefault();
    console.log('Form submitted');
    
    if (appState.isAnalyzing) {
        console.log('Already analyzing, ignoring submission');
        return;
    }
    
    // Get form data
    const sourceCode = document.getElementById('sourceCode').value.trim();
    const className = document.getElementById('className').value.trim();
    const methodName = document.getElementById('methodName').value.trim();
    const enableCompilation = document.querySelector('input[name="enableCompilation"]').checked;
    const enableExecution = document.querySelector('input[name="enableExecution"]').checked;
    const enableAIAnalysis = document.querySelector('input[name="enableAIAnalysis"]').checked;
    const analysisLevel = document.getElementById('analysisLevel').value;
    
    console.log('Form data:', {
        sourceCodeLength: sourceCode.length,
        className,
        methodName,
        enableCompilation,
        enableExecution,
        enableAIAnalysis,
        analysisLevel
    });
    
    // Validate
    if (!sourceCode) {
        showError('❌ Please paste your Java code');
        return;
    }
    
    // Prepare data
    const codeData = {
        sourceCode,
        className: className || null,
        methodName: methodName || null,
        sessionId: appState.sessionId,
        enableCompilation,
        enableExecution,
        enableAIAnalysis,
        analysisLevel,
        testCases: []
    };
    
    // Show loading state
    setAnalyzingState(true);
    showStatusSection();
    hideEmptyState();
    hideErrorSection();
    
    try {
        console.log('Submitting code...');
        
        // Submit code
        const response = await APIService.submitCode(codeData);
        console.log('Submission response:', response);
        
        appState.submissionId = response.submissionId;
        
        // Try to connect to WebSocket for live updates
        try {
            await connectToWebSocket();
            console.log('WebSocket connected');
        } catch (wsError) {
            console.warn('WebSocket connection failed, but continuing:', wsError);
            // Continue anyway, we can still fetch results
        }
        
        // Scroll to results
        setTimeout(() => {
            const panel = document.querySelector('.output-panel');
            if (panel) {
                panel.scrollIntoView({ behavior: 'smooth' });
            }
        }, 500);
        
    } catch (error) {
        console.error('Error during submission:', error);
        setAnalyzingState(false);
        hideStatusSection();
        showError('❌ Error submitting code: ' + error.message);
    }
}

/**
 * Connect to WebSocket
 */
async function connectToWebSocket() {
    try {
        await WebSocketService.connect(appState.sessionId);
        
        // Register handlers
        WebSocketService.on('onStatusChange', handleStatusChange);
        WebSocketService.on('onCompilationResult', handleCompilationResult);
        WebSocketService.on('onExecutionResult', handleExecutionResult);
        WebSocketService.on('onAIAnalysisResult', handleAIAnalysisResult);
        WebSocketService.on('onCompleted', handleAnalysisCompleted);
        WebSocketService.on('onError', handleWebSocketError);
        
    } catch (error) {
        console.error('WebSocket connection failed:', error);
        throw error;
    }
}

/**
 * Handle status change
 */
function handleStatusChange(data) {
    console.log('Status update:', data);
    updateProgress(data.progressPercentage, data.message);
    updateStatusMessage(data);
}

/**
 * Handle compilation result
 */
function handleCompilationResult(data) {
    console.log('Compilation result:', data);
    updateProgress(data.progressPercentage, 'Compilation completed');
}

/**
 * Handle execution result
 */
function handleExecutionResult(data) {
    console.log('Execution result:', data);
    updateProgress(data.progressPercentage, 'Execution completed');
}

/**
 * Handle AI analysis result
 */
function handleAIAnalysisResult(data) {
    console.log('AI analysis result:', data);
    updateProgress(data.progressPercentage, 'AI analysis completed');
}

/**
 * Handle analysis completed
 */
function handleAnalysisCompleted(data) {
    console.log('Analysis completed:', data);
    updateProgress(100, 'Analysis completed successfully!');
    
    // Fetch and display results
    setTimeout(() => {
        displayResults(data.data);
        setAnalyzingState(false);
        hideStatusSection();
    }, 500);
}

/**
 * Handle WebSocket error
 */
function handleWebSocketError(data) {
    console.error('WebSocket error:', data);
    setAnalyzingState(false);
    hideStatusSection();
    showError('⚠️ Error during analysis: ' + (data.errorMessage || data.message));
}

/**
 * Update progress bar
 */
function updateProgress(percentage, message) {
    const progressFill = document.getElementById('progressFill');
    const progressPercent = document.getElementById('progressPercent');
    
    progressFill.style.width = percentage + '%';
    progressPercent.textContent = Math.round(percentage);
    
    if (message) {
        updateStatusMessage({ message });
    }
}

/**
 * Update status message
 */
function updateStatusMessage(data) {
    const statusMessage = document.getElementById('statusMessage');
    const icon = getStageIcon(data.stage);
    statusMessage.innerHTML = `${icon} <strong>${data.stage}:</strong> ${data.message}`;
}

/**
 * Get stage icon
 */
function getStageIcon(stage) {
    const icons = {
        'SUBMITTED': '📤',
        'COMPILING': '🔨',
        'EXECUTING': '⚡',
        'ANALYZING': '🤖',
        'COMPLETED': '✅',
        'CONNECTED': '🔗'
    };
    return icons[stage] || '🔄';
}

/**
 * Display results
 */
function displayResults(result) {
    console.log('Displaying results:', result);
    appState.currentResult = result;
    
    // Show results section
    hideEmptyState();
    showResultsSection();
    
    // Update overall score
    if (result.overallScore) {
        document.getElementById('overallScore').textContent = result.overallScore;
    }
    
    // Update summary
    if (result.summary) {
        document.getElementById('summaryText').textContent = result.summary;
    }
    
    // Display compilation results
    if (result.compilation) {
        displayCompilationResults(result.compilation);
    }
    
    // Display execution results
    if (result.execution) {
        displayExecutionResults(result.execution);
    }
    
    // Display issues
    if (result.issues && result.issues.length > 0) {
        displayIssues(result.issues);
    } else {
        document.getElementById('issuesContent').innerHTML = '<p class="empty-message">✅ No issues found! Great job!</p>';
    }
    
    // Display AI analysis
    if (result.aiAnalysis) {
        displayAIAnalysis(result.aiAnalysis);
    }
    
    // Display suggestions
    if (result.suggestions && result.suggestions.length > 0) {
        displaySuggestions(result.suggestions);
    }
    
    // Display performance
    if (result.performance) {
        displayPerformance(result.performance);
    }
}

/**
 * Display compilation results
 */
function displayCompilationResults(compilation) {
    let html = '';
    
    const statusIcon = compilation.success ? '✅' : '❌';
    html += `<div class="status-card">
        <p><strong>${statusIcon} ${compilation.success ? 'Compilation Successful' : 'Compilation Failed'}</strong></p>
        <p>${compilation.message}</p>
    </div>`;
    
    if (compilation.errors && compilation.errors.length > 0) {
        html += '<h4>Errors:</h4>';
        compilation.errors.forEach(error => {
            html += `<div class="error-item"><code>${escapeHtml(error)}</code></div>`;
        });
    }
    
    if (compilation.warnings && compilation.warnings.length > 0) {
        html += '<h4>Warnings:</h4>';
        compilation.warnings.forEach(warning => {
            html += `<div class="warning-item"><code>${escapeHtml(warning)}</code></div>`;
        });
    }
    
    document.getElementById('compilationContent').innerHTML = html;
}

/**
 * Display execution results
 */
function displayExecutionResults(execution) {
    let html = '';
    
    const statusIcon = execution.success ? '✅' : '❌';
    html += `<div class="status-card">
        <p><strong>${statusIcon} ${execution.success ? 'Execution Successful' : 'Execution Failed'}</strong></p>
        <p>Execution Time: <strong>${execution.executionTime}ms</strong></p>
        <p>${execution.message}</p>
    </div>`;
    
    if (execution.output) {
        html += `<h4>Output:</h4>
        <pre class="code-output">${escapeHtml(execution.output)}</pre>`;
    }
    
    if (execution.errorOutput) {
        html += `<h4>Error Output:</h4>
        <pre class="code-error">${escapeHtml(execution.errorOutput)}</pre>`;
    }
    
    document.getElementById('executionContent').innerHTML = html;
}

/**
 * Display issues
 */
function displayIssues(issues) {
    let html = '';
    
    if (!issues || issues.length === 0) {
        html = '<p class="empty-message">✅ No issues found!</p>';
    } else {
        issues.forEach(issue => {
            const severity = issue.severity.toLowerCase();
            html += `
            <div class="issue-item ${severity}">
                <div class="issue-header">
                    <span class="issue-title">${escapeHtml(issue.type)}</span>
                    <span class="issue-severity ${severity}">${issue.severity}</span>
                </div>
                <p class="issue-message">${escapeHtml(issue.message)}</p>
                ${issue.lineNumber ? `<p class="issue-line">Line ${issue.lineNumber}</p>` : ''}
                ${issue.suggestion ? `<div class="issue-suggestion">${escapeHtml(issue.suggestion)}</div>` : ''}
            </div>
            `;
        });
    }
    
    document.getElementById('issuesContent').innerHTML = html;
}

/**
 * Display AI analysis
 */
function displayAIAnalysis(analysis) {
    let html = '';
    
    html += `
    <div class="ai-verdict">
        <div class="ai-verdict-title">AI Verdict</div>
        <div class="ai-verdict-text">${escapeHtml(analysis.verdict)}</div>
    </div>
    `;
    
    if (analysis.explanation) {
        html += `
        <div class="ai-verdict">
            <div class="ai-verdict-title">Analysis</div>
            <div class="ai-verdict-text">${escapeHtml(analysis.explanation)}</div>
        </div>
        `;
    }
    
    const optimalIcon = analysis.isOptimal ? '✅' : '❌';
    html += `
    <div class="ai-verdict">
        <div class="ai-verdict-title">Optimization Status</div>
        <div class="ai-verdict-text">${optimalIcon} ${analysis.isOptimal ? 'Code is Optimal' : 'Code can be Optimized'}</div>
    </div>
    `;
    
    if (analysis.optimizationSuggestions) {
        html += `
        <div class="optimization-suggestions">
            <strong>Optimization Suggestions:</strong>
            <p>${escapeHtml(analysis.optimizationSuggestions)}</p>
        </div>
        `;
    }
    
    document.getElementById('aiAnalysisContent').innerHTML = html;
}

/**
 * Display suggestions
 */
function displaySuggestions(suggestions) {
    let html = '';
    
    suggestions.forEach(suggestion => {
        const priorityClass = suggestion.priority >= 4 ? 'priority-high' : '';
        html += `
        <div class="suggestion-item">
            <div class="suggestion-category">${suggestion.category.replace(/_/g, ' ')}</div>
            <div class="suggestion-title">${escapeHtml(suggestion.title)}</div>
            <div class="suggestion-description">${escapeHtml(suggestion.description)}</div>
            ${suggestion.example ? `<pre class="suggestion-example">${escapeHtml(suggestion.example)}</pre>` : ''}
            <div class="suggestion-priority">
                Priority: <span class="priority-badge ${priorityClass}">${'★'.repeat(suggestion.priority)}${'☆'.repeat(5 - suggestion.priority)}</span>
            </div>
        </div>
        `;
    });
    
    document.getElementById('issuesContent').innerHTML += html;
}

/**
 * Display performance metrics
 */
function displayPerformance(performance) {
    let html = `
    <div class="performance-metrics">
        <div class="metric-card">
            <div class="metric-label">Time Complexity</div>
            <div class="metric-value">${escapeHtml(performance.timeComplexity)}</div>
        </div>
        <div class="metric-card">
            <div class="metric-label">Space Complexity</div>
            <div class="metric-value">${escapeHtml(performance.spaceComplexity)}</div>
        </div>
    </div>
    `;
    
    if (performance.optimizationTips && performance.optimizationTips.length > 0) {
        html += `
        <div class="optimization-tips">
            <h4>Optimization Tips</h4>
            <ul>
                ${performance.optimizationTips.map(tip => `<li>${escapeHtml(tip)}</li>`).join('')}
            </ul>
        </div>
        `;
    }
    
    document.getElementById('performanceContent').innerHTML = html;
}

/**
 * Switch tabs
 */
function switchTab(e) {
    const tabName = e.target.dataset.tab;
    
    // Remove active class from all buttons and panes
    document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
    document.querySelectorAll('.tab-pane').forEach(pane => pane.classList.remove('active'));
    
    // Add active class to clicked button and corresponding pane
    e.target.classList.add('active');
    document.getElementById(tabName).classList.add('active');
}

/**
 * Set analyzing state
 */
function setAnalyzingState(isAnalyzing) {
    appState.isAnalyzing = isAnalyzing;
    const submitBtn = document.getElementById('submitBtn');
    
    if (isAnalyzing) {
        submitBtn.disabled = true;
        submitBtn.classList.add('loading');
        submitBtn.textContent = 'Analyzing...';
    } else {
        submitBtn.disabled = false;
        submitBtn.classList.remove('loading');
        submitBtn.innerHTML = '<span class="btn-text">Analyze Code</span><span class="btn-icon">→</span>';
    }
}

/**
 * Show/hide sections
 */
function showStatusSection() {
    document.getElementById('statusSection').classList.remove('hidden');
}

function hideStatusSection() {
    document.getElementById('statusSection').classList.add('hidden');
}

function showResultsSection() {
    document.getElementById('resultsSection').classList.remove('hidden');
    document.getElementById('emptyState').classList.add('hidden');
}

function hideEmptyState() {
    const emptyState = document.getElementById('emptyState');
    if (emptyState) {
        emptyState.classList.add('hidden');
    }
}

function showEmptyState() {
    document.getElementById('emptyState').classList.remove('hidden');
}

function showErrorSection() {
    document.getElementById('errorSection').classList.remove('hidden');
}

function hideErrorSection() {
    document.getElementById('errorSection').classList.add('hidden');
}

/**
 * Show error
 */
function showError(message) {
    console.error('Error:', message);
    document.getElementById('errorMessage').textContent = message;
    showErrorSection();
}

/**
 * Clear error
 */
function clearError() {
    hideErrorSection();
}

/**
 * Clear results
 */
function clearResults() {
    document.getElementById('sourceCode').value = '';
    updateCharacterCount();
    showEmptyState();
    hideStatusSection();
    hideErrorSection();
    appState.currentResult = null;
    appState.submissionId = null;
}

/**
 * Escape HTML
 */
function escapeHtml(text) {
    if (!text) return '';
    const map = {
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#039;'
    };
    return text.replace(/[&<>"']/g, m => map[m]);
}
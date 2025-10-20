// API Configuration
const API_BASE_URL = 'http://localhost:8081';

// API Service
const APIService = {
    
    /**
     * Submit code for analysis
     */
    submitCode: async (codeData) => {
        try {
            const response = await fetch(`${API_BASE_URL}/submissions/submit`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify(codeData)
            });

            if (!response.ok) {
                const errorData = await response.json();
                throw new Error(errorData.message || `Error: ${response.status}`);
            }

            const data = await response.json();
            return data;
        } catch (error) {
            console.error('Error submitting code:', error);
            throw error;
        }
    },

    /**
     * Get submission result
     */
    getSubmissionResult: async (submissionId) => {
        try {
            const response = await fetch(`${API_BASE_URL}/submissions/result/${submissionId}`, {
                method: 'GET',
                headers: {
                    'Accept': 'application/json'
                }
            });

            if (!response.ok) {
                throw new Error(`Error: ${response.status}`);
            }

            const data = await response.json();
            return data;
        } catch (error) {
            console.error('Error getting result:', error);
            throw error;
        }
    },

    /**
     * Get submission history
     */
    getSubmissionHistory: async (sessionId) => {
        try {
            const response = await fetch(`${API_BASE_URL}/submissions/session/${sessionId}/history`, {
                method: 'GET',
                headers: {
                    'Accept': 'application/json'
                }
            });

            if (!response.ok) {
                throw new Error(`Error: ${response.status}`);
            }

            const data = await response.json();
            return data;
        } catch (error) {
            console.error('Error getting history:', error);
            throw error;
        }
    },

    /**
     * Validate code before submission
     */
    validateCode: async (sourceCode) => {
        try {
            const response = await fetch(`${API_BASE_URL}/submissions/validate`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify({ sourceCode })
            });

            if (!response.ok) {
                throw new Error(`Error: ${response.status}`);
            }

            const data = await response.json();
            return data;
        } catch (error) {
            console.error('Error validating code:', error);
            throw error;
        }
    },

    /**
     * Health check
     */
    healthCheck: async () => {
        try {
            const response = await fetch(`${API_BASE_URL}/submissions/health`, {
                method: 'GET',
                headers: {
                    'Accept': 'application/json'
                }
            });

            if (!response.ok) {
                throw new Error(`Error: ${response.status}`);
            }

            const data = await response.json();
            return data;
        } catch (error) {
            console.error('Error checking health:', error);
            throw error;
        }
    }
};
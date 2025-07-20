// Global Connection Manager
// This module manages Snowflake connections across all dashboard tabs

// Global connection state
window.globalConnectionManager = {
    connection: null,
    isConnected: false,
    connectionConfig: null,
    listeners: [],
    
    // Initialize the connection manager
    init() {
        this.loadSavedConnection();
        this.setupEventListeners();
    },
    
    // Load saved connection from localStorage
    loadSavedConnection() {
        try {
            const savedConfig = localStorage.getItem('globalSnowflakeConnection');
            const savedState = localStorage.getItem('globalConnectionState');
            
            if (savedConfig) {
                this.connectionConfig = JSON.parse(savedConfig);
            }
            
            if (savedState) {
                const state = JSON.parse(savedState);
                this.isConnected = state.isConnected || false;
            }
            
            // Notify all listeners about loaded connection
            this.notifyListeners('connection-loaded', {
                config: this.connectionConfig,
                isConnected: this.isConnected
            });
        } catch (error) {
            console.error('Error loading saved connection:', error);
        }
    },
    
    // Save connection to localStorage
    saveConnection(config, isConnected = false) {
        try {
            this.connectionConfig = config;
            this.isConnected = isConnected;
            
            localStorage.setItem('globalSnowflakeConnection', JSON.stringify(config));
            localStorage.setItem('globalConnectionState', JSON.stringify({
                isConnected: isConnected,
                lastConnected: new Date().toISOString()
            }));
            
            // Notify all listeners
            this.notifyListeners('connection-saved', {
                config: config,
                isConnected: isConnected
            });
        } catch (error) {
            console.error('Error saving connection:', error);
        }
    },
    
    // Test connection to Snowflake
    async testConnection(config) {
        try {
            const response = await fetch('/api/snowflake/test-connection', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(config)
            });
            
            const result = await response.json();
            
            if (response.ok && result.success) {
                this.saveConnection(config, true);
                this.notifyListeners('connection-success', {
                    config: config,
                    connectionInfo: result.connectionInfo
                });
                return { success: true, data: result };
            } else {
                this.saveConnection(config, false);
                this.notifyListeners('connection-failed', {
                    config: config,
                    error: result.message || 'Connection failed'
                });
                return { success: false, error: result.message || 'Connection failed' };
            }
        } catch (error) {
            console.error('Connection test error:', error);
            this.saveConnection(config, false);
            this.notifyListeners('connection-error', {
                config: config,
                error: 'Unable to reach server'
            });
            return { success: false, error: 'Unable to reach server' };
        }
    },
    
    // Trigger job using current connection
    async triggerJob(jobType, additionalParams = {}) {
        if (!this.isConnected || !this.connectionConfig) {
            throw new Error('No active connection available');
        }
        
        const jobConfig = {
            ...this.connectionConfig,
            jobType: jobType,
            ...additionalParams
        };
        
        try {
            const response = await fetch('/api/snowflake/trigger-job', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(jobConfig)
            });
            
            const result = await response.json();
            
            if (response.ok && result.success) {
                this.notifyListeners('job-triggered', {
                    jobType: jobType,
                    jobId: result.jobId,
                    config: jobConfig
                });
                return { success: true, data: result };
            } else {
                this.notifyListeners('job-failed', {
                    jobType: jobType,
                    error: result.message || 'Job trigger failed'
                });
                return { success: false, error: result.message || 'Job trigger failed' };
            }
        } catch (error) {
            console.error('Job trigger error:', error);
            this.notifyListeners('job-error', {
                jobType: jobType,
                error: 'Unable to reach server'
            });
            return { success: false, error: 'Unable to reach server' };
        }
    },
    
    // Monitor job progress
    async monitorJob(jobId) {
        try {
            const response = await fetch(`/api/snowflake/job-status/${jobId}`);
            const result = await response.json();
            
            if (response.ok && result.success) {
                this.notifyListeners('job-progress', {
                    jobId: jobId,
                    status: result.jobStatus,
                    tasks: result.tasks,
                    lastUpdated: result.lastUpdated
                });
                return { success: true, data: result };
            } else {
                return { success: false, error: result.message || 'Failed to get job status' };
            }
        } catch (error) {
            console.error('Job monitoring error:', error);
            return { success: false, error: 'Unable to reach server' };
        }
    },
    
    // Get current connection status
    getConnectionStatus() {
        return {
            isConnected: this.isConnected,
            config: this.connectionConfig,
            lastConnected: this.getLastConnectedTime()
        };
    },
    
    // Get last connected time
    getLastConnectedTime() {
        try {
            const state = JSON.parse(localStorage.getItem('globalConnectionState') || '{}');
            return state.lastConnected || null;
        } catch (error) {
            return null;
        }
    },
    
    // Disconnect
    disconnect() {
        this.isConnected = false;
        localStorage.setItem('globalConnectionState', JSON.stringify({
            isConnected: false,
            lastDisconnected: new Date().toISOString()
        }));
        
        this.notifyListeners('connection-disconnected', {
            config: this.connectionConfig
        });
    },
    
    // Add event listener
    addEventListener(callback) {
        this.listeners.push(callback);
    },
    
    // Remove event listener
    removeEventListener(callback) {
        const index = this.listeners.indexOf(callback);
        if (index > -1) {
            this.listeners.splice(index, 1);
        }
    },
    
    // Notify all listeners
    notifyListeners(eventType, data) {
        this.listeners.forEach(callback => {
            try {
                callback(eventType, data);
            } catch (error) {
                console.error('Error in connection listener:', error);
            }
        });
    },
    
    // Setup event listeners for cross-tab communication
    setupEventListeners() {
        // Listen for storage changes to sync across tabs
        window.addEventListener('storage', (event) => {
            if (event.key === 'globalSnowflakeConnection' || event.key === 'globalConnectionState') {
                this.loadSavedConnection();
            }
        });
    },
    
    // Get region-specific server URL
    getServerUrl(region) {
        const regionServerMap = {
            'DEV': 'https://variananalytics_eng.switzerland-north.azure.snowflakecomputing.com',
            'QA': 'https://shs-varian_qa_azure_eastus.snowflakecomputing.com',
            'STG': 'https://shs-varian_stg_azure_eastus.snowflakecomputing.com'
        };
        return regionServerMap[region] || '';
    },
    
    // Validate connection configuration
    validateConfig(config) {
        const required = ['region', 'serverName', 'userName', 'warehouse', 'database', 'schema'];
        return required.every(field => config[field] && config[field].trim() !== '');
    },
    
    // Create default configuration
    createDefaultConfig() {
        return {
            region: '',
            serverName: '',
            userName: '',
            warehouse: 'ETL_WH',
            database: '',
            schema: 'CNFG'
        };
    }
};

// Initialize the global connection manager when the script loads
document.addEventListener('DOMContentLoaded', function() {
    if (window.globalConnectionManager) {
        window.globalConnectionManager.init();
    }
});

// Utility functions for easy access
window.getGlobalConnection = () => window.globalConnectionManager.getConnectionStatus();
window.testGlobalConnection = (config) => window.globalConnectionManager.testConnection(config);
window.triggerGlobalJob = (jobType, params) => window.globalConnectionManager.triggerJob(jobType, params);
window.monitorGlobalJob = (jobId) => window.globalConnectionManager.monitorJob(jobId);
window.disconnectGlobal = () => window.globalConnectionManager.disconnect();

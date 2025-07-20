// Frontend Connection Helper
// This module handles UI interactions and communicates with the backend for connections

class FrontendConnectionHelper {
    constructor() {
        this.connectionStatus = {
            isConnected: false,
            connectionId: null,
            config: null
        };
        this.listeners = [];
        this.regionServerMap = {}; // Will be loaded dynamically from backend
        // Backend API base URL
        this.backendUrl = 'http://localhost:8080';
    }

    // Initialize the helper
    async init() {
        await this.loadServerUrls(); // Load server URLs from backend
        this.loadSavedConnection();
        this.setupEventListeners();
    }

    // Load server URLs from backend
    async loadServerUrls() {
        try {
            const response = await fetch(`${this.backendUrl}/api/connection/server-urls`);
            const result = await response.json();
            
            if (result.success && result.data) {
                // Convert from https:// format to just hostname for backward compatibility
                this.regionServerMap = {};
                for (const [env, url] of Object.entries(result.data)) {
                    this.regionServerMap[env] = url.replace('https://', '');
                }
                console.log('Server URLs loaded from backend:', this.regionServerMap);
            } else {
                console.warn('Failed to load server URLs from backend, using fallback');
                this.loadFallbackServerUrls();
            }
        } catch (error) {
            console.warn('Error loading server URLs from backend, using fallback:', error);
            this.loadFallbackServerUrls();
        }
    }

    // Fallback server URLs in case backend is unavailable
    loadFallbackServerUrls() {
        this.regionServerMap = {
            'DEV': 'variananalytics_eng.switzerland-north.azure.snowflakecomputing.com',
            'QA': 'shs-varian_qa_azure_eastus.snowflakecomputing.com',
            'STG': 'shs-varian_stg_azure_eastus.snowflakecomputing.com'
        };
    }

    // Load saved connection from localStorage (UI state only)
    loadSavedConnection() {
        try {
            const savedConfig = localStorage.getItem('uiConnectionConfig');
            if (savedConfig) {
                this.connectionStatus.config = JSON.parse(savedConfig);
                this.notifyListeners('config-loaded', this.connectionStatus.config);
            }
        } catch (error) {
            console.error('Error loading saved connection config:', error);
        }
    }

    // Save connection config to localStorage (UI state only)
    saveConnectionConfig(config) {
        try {
            this.connectionStatus.config = config;
            localStorage.setItem('uiConnectionConfig', JSON.stringify(config));
            this.notifyListeners('config-saved', config);
        } catch (error) {
            console.error('Error saving connection config:', error);
        }
    }

    // Test connection via backend API
    async testConnection(config) {
        try {
            this.notifyListeners('connection-testing', config);
            
            const response = await fetch(`${this.backendUrl}/api/connection/test`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(config)
            });

            const result = await response.json();

            if (response.ok && result.success) {
                this.connectionStatus.isConnected = true;
                this.connectionStatus.connectionId = result.connectionId;
                this.connectionStatus.config = config;
                this.saveConnectionConfig(config);
                
                this.notifyListeners('connection-success', {
                    config: config,
                    connectionId: result.connectionId,
                    connectionInfo: result.connectionInfo
                });
                
                return { success: true, data: result };
            } else {
                this.connectionStatus.isConnected = false;
                this.connectionStatus.connectionId = null;
                
                this.notifyListeners('connection-failed', {
                    config: config,
                    error: result.error || 'Connection failed'
                });
                
                return { success: false, error: result.error || 'Connection failed' };
            }
        } catch (error) {
            console.error('Connection test error:', error);
            this.connectionStatus.isConnected = false;
            this.connectionStatus.connectionId = null;
            
            this.notifyListeners('connection-error', {
                config: config,
                error: 'Unable to reach server'
            });
            
            return { success: false, error: 'Unable to reach server' };
        }
    }

    // Execute query via backend API
    async executeQuery(category, queryName, parameters = []) {
        if (!this.connectionStatus.isConnected || !this.connectionStatus.connectionId) {
            throw new Error('No active connection available');
        }

        try {
            const response = await fetch(`${this.backendUrl}/api/query/execute`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({
                    connectionId: this.connectionStatus.connectionId,
                    category: category,
                    queryName: queryName,
                    parameters: parameters
                })
            });

            const result = await response.json();

            if (response.ok && result.success) {
                this.notifyListeners('query-success', {
                    category: category,
                    queryName: queryName,
                    data: result.data
                });
                return { success: true, data: result.data };
            } else {
                this.notifyListeners('query-failed', {
                    category: category,
                    queryName: queryName,
                    error: result.error || 'Query execution failed'
                });
                return { success: false, error: result.error || 'Query execution failed' };
            }
        } catch (error) {
            console.error('Query execution error:', error);
            this.notifyListeners('query-error', {
                category: category,
                queryName: queryName,
                error: 'Unable to reach server'
            });
            return { success: false, error: 'Unable to reach server' };
        }
    }

    // Trigger job via backend API
    async triggerJob(jobType, jobConfig = {}) {
        if (!this.connectionStatus.isConnected || !this.connectionStatus.connectionId) {
            throw new Error('No active connection available');
        }

        try {
            const response = await fetch(`${this.backendUrl}/api/job/trigger`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({
                    connectionId: this.connectionStatus.connectionId,
                    jobType: jobType,
                    jobConfig: jobConfig
                })
            });

            const result = await response.json();

            if (response.ok && result.success) {
                this.notifyListeners('job-triggered', {
                    jobType: jobType,
                    jobId: result.jobId,
                    data: result.data
                });
                return { success: true, data: result };
            } else {
                this.notifyListeners('job-failed', {
                    jobType: jobType,
                    error: result.error || 'Job trigger failed'
                });
                return { success: false, error: result.error || 'Job trigger failed' };
            }
        } catch (error) {
            console.error('Job trigger error:', error);
            this.notifyListeners('job-error', {
                jobType: jobType,
                error: 'Unable to reach server'
            });
            return { success: false, error: 'Unable to reach server' };
        }
    }

    // Get connection status
    getConnectionStatus() {
        return {
            isConnected: this.connectionStatus.isConnected,
            connectionId: this.connectionStatus.connectionId,
            config: this.connectionStatus.config
        };
    }

    // Get databases list for a specific region
    async getDatabasesList(region, forceRefresh = false) {
        try {
            console.log(`[Connection Helper] Fetching databases for region: ${region}, forceRefresh: ${forceRefresh}`);
            const refreshParam = forceRefresh ? '?refresh=true' : '';
            const url = `${this.backendUrl}/api/databases/${region}${refreshParam}`;
            console.log(`[Connection Helper] Making request to: ${url}`);
            
            const response = await fetch(url, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                }
            });

            console.log(`[Connection Helper] Response status: ${response.status} ${response.statusText}`);
            const result = await response.json();
            console.log(`[Connection Helper] Response data:`, result);

            if (response.ok && result.success) {
                console.log(`[Connection Helper] Successfully loaded ${result.data?.length || 0} databases for ${region}`);
                this.notifyListeners('databases-loaded', {
                    region: region,
                    databases: result.data,
                    source: result.source
                });
                
                return { 
                    success: true, 
                    data: result.data,
                    region: result.region,
                    source: result.source
                };
            } else {
                console.error(`[Connection Helper] Failed to load databases:`, result);
                this.notifyListeners('databases-failed', {
                    region: region,
                    error: result.error || 'Failed to get databases list'
                });
                
                return { 
                    success: false, 
                    error: result.error || 'Failed to get databases list',
                    region: region
                };
            }
        } catch (error) {
            console.error(`[Connection Helper] Get databases error for ${region}:`, error);
            this.notifyListeners('databases-error', {
                region: region,
                error: 'Unable to reach server'
            });
            
            return { 
                success: false, 
                error: 'Unable to reach server',
                region: region
            };
        }
    }

    // Get cached databases for a specific region
    async getCachedDatabases(region) {
        try {
            const response = await fetch(`${this.backendUrl}/api/databases/${region}/cached`, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                }
            });

            const result = await response.json();

            if (response.ok && result.success) {
                return { 
                    success: true, 
                    data: result.data,
                    region: result.region,
                    timestamp: result.timestamp
                };
            } else {
                return { 
                    success: false, 
                    error: result.error || 'No cached data available',
                    region: region
                };
            }
        } catch (error) {
            console.error('Get cached databases error:', error);
            return { 
                success: false, 
                error: 'Unable to reach server',
                region: region
            };
        }
    }

    // Clear databases cache
    async clearDatabasesCache(region = null) {
        try {
            const url = region ? `/api/databases/cache/${region}` : '/api/databases/cache';
            const response = await fetch(url, {
                method: 'DELETE',
                headers: {
                    'Content-Type': 'application/json',
                }
            });

            const result = await response.json();

            if (response.ok && result.success) {
                this.notifyListeners('cache-cleared', {
                    region: region,
                    message: result.message
                });
                
                return { success: true, message: result.message };
            } else {
                return { success: false, error: result.error || 'Failed to clear cache' };
            }
        } catch (error) {
            console.error('Clear cache error:', error);
            return { success: false, error: 'Unable to reach server' };
        }
    }

    // Disconnect
    async disconnect() {
        if (this.connectionStatus.connectionId) {
            try {
                await fetch(`${this.backendUrl}/api/connection/disconnect`, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                    },
                    body: JSON.stringify({
                        connectionId: this.connectionStatus.connectionId
                    })
                });
            } catch (error) {
                console.error('Error disconnecting:', error);
            }
        }

        this.connectionStatus.isConnected = false;
        this.connectionStatus.connectionId = null;
        this.notifyListeners('connection-disconnected', this.connectionStatus.config);
    }

    // Get server URL by region
    getServerUrl(region) {
        return this.regionServerMap[region] || '';
    }

    // Validate connection configuration
    validateConfig(config) {
        const required = ['region', 'userName', 'warehouse', 'database', 'schema'];
        return required.every(field => config[field] && config[field].trim() !== '');
    }

    // Create default configuration
    createDefaultConfig() {
        return {
            region: '',
            userName: '',
            warehouse: 'ETL_WH',
            database: '',
            schema: 'CNFG'
        };
    }

    // Add event listener
    addEventListener(callback) {
        this.listeners.push(callback);
    }

    // Remove event listener
    removeEventListener(callback) {
        const index = this.listeners.indexOf(callback);
        if (index > -1) {
            this.listeners.splice(index, 1);
        }
    }

    // Notify all listeners
    notifyListeners(eventType, data) {
        this.listeners.forEach(callback => {
            try {
                callback(eventType, data);
            } catch (error) {
                console.error('Error in connection listener:', error);
            }
        });
    }

    // Setup event listeners for cross-tab communication
    setupEventListeners() {
        window.addEventListener('storage', (event) => {
            if (event.key === 'uiConnectionConfig') {
                this.loadSavedConnection();
            }
        });
    }
}

// Create global instance
window.connectionHelper = new FrontendConnectionHelper();

// Initialize when DOM is loaded
document.addEventListener('DOMContentLoaded', async function() {
    if (window.connectionHelper) {
        try {
            await window.connectionHelper.init();
            console.log('Connection helper initialized successfully');
        } catch (error) {
            console.error('Failed to initialize connection helper:', error);
        }
    }
});

// Utility functions for easy access
window.testConnection = (config) => window.connectionHelper.testConnection(config);
window.executeQuery = (category, queryName, params) => window.connectionHelper.executeQuery(category, queryName, params);
window.triggerJob = (jobType, config) => window.connectionHelper.triggerJob(jobType, config);
window.getConnectionStatus = () => window.connectionHelper.getConnectionStatus();
window.disconnectConnection = () => window.connectionHelper.disconnect();
window.getDatabasesList = (region, forceRefresh) => window.connectionHelper.getDatabasesList(region, forceRefresh);
window.getCachedDatabases = (region) => window.connectionHelper.getCachedDatabases(region);
window.clearDatabasesCache = (region) => window.connectionHelper.clearDatabasesCache(region);
window.getDatabasesList = (region, forceRefresh) => window.connectionHelper.getDatabasesList(region, forceRefresh);
window.getCachedDatabases = (region) => window.connectionHelper.getCachedDatabases(region);
window.clearDatabasesCache = (region) => window.connectionHelper.clearDatabasesCache(region);

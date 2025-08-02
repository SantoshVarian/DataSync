// Global Variables
let currentUser = {
    firstName: '',
    lastName: '',
    email: '',
    mobile: ''
};

let snowflakeConfig = {};
let currentTab = 'connection';
let regionConfigurations = {}; // Store configurations for each region

let tasks = [
    {
        id: 'task_1',
        name: 'Data Extraction',
        description: 'Extract data from source systems',
        status: 'completed',
        progress: 100,
        startTime: '2025-07-14T14:30:00',
        duration: '2m 15s'
    },
    {
        id: 'task_2',
        name: 'Data Transformation',
        description: 'Transform and clean data',
        status: 'running',
        progress: 65,
        startTime: '2025-07-14T14:32:00',
        duration: '3m 45s'
    },
    {
        id: 'task_3',
        name: 'Data Validation',
        description: 'Validate data quality and integrity',
        status: 'pending',
        progress: 0,
        startTime: null,
        duration: '--'
    },
    {
        id: 'task_4',
        name: 'Hub Tables Load',
        description: 'Load data into hub tables',
        status: 'suspended',
        progress: 25,
        startTime: '2025-07-14T14:28:00',
        duration: '1m 30s'
    },
    {
        id: 'task_5',
        name: 'Link Tables Load',
        description: 'Load data into link tables',
        status: 'pending',
        progress: 0,
        startTime: null,
        duration: '--'
    },
    {
        id: 'task_6',
        name: 'Satellite Tables Load',
        description: 'Load data into satellite tables',
        status: 'pending',
        progress: 0,
        startTime: null,
        duration: '--'
    }
];

// Configuration Management Functions
async function loadRegionConfiguration(region) {
    try {
        console.log('📋 DV-ETL: Loading configuration for region:', region);
        
        const response = await fetch(`http://localhost:8080/api/adf/pipeline/config/${region.toLowerCase()}`);
        
        if (!response.ok) {
            throw new Error(`Failed to load configuration: ${response.status} ${response.statusText}`);
        }
        
        const result = await response.json();
        if (!result.success) {
            throw new Error(`Configuration error: ${result.message}`);
        }
        
        console.log('✅ DV-ETL: Configuration loaded for region:', region, result.data);
        regionConfigurations[region] = result.data;
        return result.data;
        
    } catch (error) {
        console.error('❌ DV-ETL: Failed to load configuration for region:', region, error);
        return null;
    }
}

async function loadAllRegionConfigurations() {
    try {
        console.log('📋 DV-ETL: Loading configurations for all regions...');
        
        const response = await fetch('http://localhost:8080/api/adf/pipeline/regions');
        
        if (!response.ok) {
            throw new Error(`Failed to load regions: ${response.status} ${response.statusText}`);
        }
        
        const result = await response.json();
        if (!result.success) {
            throw new Error(`Regions error: ${result.message}`);
        }
        
        console.log('✅ DV-ETL: Available regions loaded:', result.data);
        
        // Load configuration for each region
        for (const region of result.data) {
            await loadRegionConfiguration(region);
        }
        
        console.log('✅ DV-ETL: All region configurations loaded');
        return result.data;
        
    } catch (error) {
        console.error('❌ DV-ETL: Failed to load region configurations:', error);
        // Return default regions as fallback
        return ['dev', 'stg', 'qa'];
    }
}

function getRegionConfiguration(region) {
    return regionConfigurations[region.toLowerCase()] || null;
}

// Initialize page when loaded
document.addEventListener('DOMContentLoaded', function() {
    console.log('🚀 DOMContentLoaded fired - initializing DV-ETL page');
    loadUserData();
    initializeEventListeners();
    updateTasksTable();
    setupGlobalConnectionListener();
    
    // Load region configurations
    loadAllRegionConfigurations().then(() => {
        console.log('📋 DV-ETL: Region configurations loaded during initialization');
    });
    
    console.log('✅ DV-ETL page initialization complete');
});

// Setup connection helper listener
function setupGlobalConnectionListener() {
    if (window.connectionHelper) {
        window.connectionHelper.addEventListener((eventType, data) => {
            switch (eventType) {
                case 'config-loaded':
                    if (data) {
                        populateConnectionForm(data);
                    }
                    break;
                case 'connection-success':
                    displayConnectionStatus('Connected', `Successfully connected to ${data.config.region} environment`);
                    showNotification('Connection successful!', 'success');
                    break;
                case 'connection-failed':
                    displayConnectionStatus('Failed', data.error);
                    showNotification(`Connection failed: ${data.error}`, 'error');
                    break;
                case 'connection-error':
                    displayConnectionStatus('Error', data.error);
                    showNotification(`Connection error: ${data.error}`, 'error');
                    break;
                case 'job-triggered':
                    showNotification('Job triggered successfully!', 'success');
                    break;
                case 'job-failed':
                    showNotification(`Job failed: ${data.error}`, 'error');
                    break;
                case 'databases-loaded':
                    console.log(`Databases loaded for ${data.region}:`, data.databases?.length || 0, 'databases');
                    break;
                case 'databases-failed':
                    console.error(`Failed to load databases for ${data.region}:`, data.error);
                    break;
                case 'databases-error':
                    console.error(`Database loading error for ${data.region}:`, data.error);
                    break;
                case 'cache-cleared':
                    console.log('Database cache cleared:', data.message);
                    break;
            }
        });
    }
}

// Populate connection form with saved data
function populateConnectionForm(config) {
    if (document.getElementById('region')) {
        document.getElementById('region').value = config.region || '';
        // If region is set, fetch databases for that region
        if (config.region) {
            const databaseField = document.getElementById('database');
            if (databaseField) {
                fetchDatabasesForRegion(config.region, databaseField).then(() => {
                    // After databases are loaded, set the saved database value
                    if (config.database) {
                        databaseField.value = config.database;
                    }
                });
            }
        }
    }
    if (document.getElementById('serverName')) document.getElementById('serverName').value = config.serverName || '';
    if (document.getElementById('userName')) document.getElementById('userName').value = config.userName || '';
    if (document.getElementById('warehouse')) document.getElementById('warehouse').value = config.warehouse || 'ETL_WH';
    if (document.getElementById('schema')) document.getElementById('schema').value = config.schema || 'CNFG';
}

// Load user data from localStorage
function loadUserData() {
    const userData = localStorage.getItem('currentUser');
    if (userData) {
        currentUser = JSON.parse(userData);
        updateUserDisplay();
    } else {
        window.location.href = '../components/LoginPage.HTML';
    }
}

// Update user information in the header
function updateUserDisplay() {
    const userInitials = document.getElementById('userInitials');
    const userName = document.getElementById('headerUserName');
    const userEmail = document.getElementById('userEmail');
    
    const initials = (currentUser.firstName.charAt(0) + currentUser.lastName.charAt(0)).toUpperCase();
    
    userInitials.textContent = initials;
    userName.textContent = `${currentUser.firstName} ${currentUser.lastName}`;
    userEmail.textContent = currentUser.email;
}

// Initialize event listeners
function initializeEventListeners() {
    // Form validation
    const requiredFields = document.querySelectorAll('[required]');
    requiredFields.forEach(field => {
        field.addEventListener('blur', validateField);
    });
    
    // Region change handler
    const regionSelect = document.getElementById('region');
    if (regionSelect) {
        regionSelect.addEventListener('change', handleRegionChange);
    }
    
    // Database change handler for automatic username population
    const databaseSelect = document.getElementById('database');
    if (databaseSelect && !window.databaseChangeHandlerAttached) {
        console.log('✅ Database select found, adding event listener');
        databaseSelect.addEventListener('change', handleDatabaseChange);
        window.databaseChangeHandlerAttached = true;
    } else if (window.databaseChangeHandlerAttached) {
        console.log('ℹ️ Database change handler already attached, skipping');
    } else {
        console.log('❌ Database select not found!');
    }
    
    // Start auto-refresh for tasks
    setInterval(updateRunningTasks, 5000); // Update every 5 seconds
}

// Handle region selection change
async function handleRegionChange(event) {
    const selectedRegion = event.target.value;
    const serverNameField = document.getElementById('serverName');
    const databaseField = document.getElementById('database');
    
    if (selectedRegion) {
        try {
            // Show loading state for server field
            serverNameField.value = 'Loading server URL...';
            serverNameField.disabled = true;
            
            // Try to fetch server URL from backend first
            const response = await fetch(`http://127.0.0.1:8080/api/connection/server-url/${selectedRegion}`);
            const result = await response.json();
            
            if (result.success && result.data) {
                serverNameField.value = result.data;
                console.log(`Server URL loaded from backend for ${selectedRegion}:`, result.data);
                
                // Fetch databases for the selected region
                fetchDatabasesForRegion(selectedRegion, databaseField);
            } else {
                throw new Error(`Backend returned: ${result.message}`);
            }
        } catch (error) {
            console.warn('Backend failed, using fallback URLs:', error.message);
            
            // Fallback to hardcoded URLs if backend fails
            const fallbackUrls = {
                'DEV': 'https://variananalytics_eng.switzerland-north.azure.snowflakecomputing.com',
                'QA': 'https://shs-varian_qa_azure_eastus.snowflakecomputing.com',
                'STG': 'https://shs-varian_stg_azure_eastus.snowflakecomputing.com'
            };
            
            if (fallbackUrls[selectedRegion]) {
                serverNameField.value = fallbackUrls[selectedRegion];
                showNotification(`Using fallback server URL for ${selectedRegion} (backend unavailable)`, 'warning');
                console.log(`Fallback server URL used for ${selectedRegion}:`, fallbackUrls[selectedRegion]);
                
                // Fetch databases for the selected region
                fetchDatabasesForRegion(selectedRegion, databaseField);
            } else {
                serverNameField.value = '';
                showNotification(`Unknown region: ${selectedRegion}`, 'error');
            }
        } finally {
            serverNameField.disabled = false;
        }
    } else {
        serverNameField.value = '';
        // Clear database options
        if (databaseField) {
            databaseField.innerHTML = '<option value="">Select Database</option>';
        }
    }
}

// Handle database selection change - Auto-populate username based on VMS tenant naming convention
function handleDatabaseChange(event) {
    console.log('🔍 Database change detected:', event.target.value);
    
    const selectedDatabase = event.target.value;
    const userNameField = document.querySelector('input[name="userName"]');
    
    console.log('🔍 Selected database:', selectedDatabase);
    console.log('🔍 Username field found:', !!userNameField);
    console.log('🔍 Username field type:', userNameField?.tagName);
    
    if (!selectedDatabase || !userNameField) {
        console.log('⚠️ Early return - missing database or username field');
        return;
    }
    
    // Check if database follows VMS_<TENANTID>_DB naming convention
    const vmsPattern = /^VMS_(.+?)_DB$/i;
    const match = selectedDatabase.match(vmsPattern);
    
    console.log('🔍 VMS pattern match:', match);
    
    if (match && match[1]) {
        // Extract TENANTID and construct username: VMS_<TENANTID>_ETL_USER
        const tenantId = match[1];
        const constructedUsername = `VMS_${tenantId}_ETL_USER`;
        
        console.log('✅ Auto-populating username:', constructedUsername);
        
        // Populate the username field
        userNameField.value = constructedUsername;
        
        // Add visual feedback to show auto-population
        userNameField.style.backgroundColor = '#e8f5e8';
        userNameField.style.border = '2px solid #28a745';
        
        // Show notification
        showNotification(`Username auto-populated for tenant: ${tenantId}`, 'success');
        
        // Remove visual feedback after 2 seconds
        setTimeout(() => {
            userNameField.style.backgroundColor = '';
            userNameField.style.border = '';
        }, 2000);
        
        console.log(`Auto-populated username: ${constructedUsername} for database: ${selectedDatabase}`);
        
        // Note: ETL connection will be created on-demand when user clicks "Test Connection" or "Trigger ETL Job"
    } else {
        // Database doesn't follow VMS convention, clear any auto-populated username
        // Only clear if the current value follows the VMS pattern (to avoid clearing manually entered usernames)
        const currentUsername = userNameField.value;
        const usernamePattern = /^VMS_.+?_ETL_USER$/i;
        
        if (currentUsername && usernamePattern.test(currentUsername)) {
            userNameField.value = '';
            showNotification('Database doesn\'t follow VMS naming convention. Please enter username manually.', 'info');
        }
    }
}

// Helper function to get currently selected region
function getSelectedRegion() {
    const regionSelect = document.getElementById('region');
    return regionSelect ? regionSelect.value : '';
}

// DEPRECATED: This function is no longer used for automatic connection creation
// ETL connections are now created on-demand only when user clicks "Test Connection" or "Trigger ETL Job"
// Use createDynamicETLConnectionOnDemand() in dv-etl-page.html instead
/*
async function createDynamicETLConnection(region, database, username) {
    console.log('🔗 Creating dynamic ETL connection:', { region, database, username });
    
    if (!region || !database || !username) {
        console.log('⚠️ Missing required parameters for dynamic connection creation');
        return;
    }
    
    try {
        showNotification('Creating dynamic ETL connection...', 'info');
        
        const connectionRequest = {
            region: region,
            database: database,
            username: username,
            warehouse: 'ETL_WH',
            schema: 'CNFG'
        };
        
        console.log('🔗 Sending connection request:', connectionRequest);
        
        const response = await fetch('http://127.0.0.1:8080/api/etl/connection', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(connectionRequest)
        });
        
        if (!response.ok) {
            throw new Error(`HTTP ${response.status}: ${response.statusText}`);
        }
        
        const result = await response.json();
        console.log('✅ Dynamic connection created:', result);
        
        if (result.success) {
            console.log(`ETL connection established for ${database} in ${region}`);
            
            // Extract connectionId from the response data
            const connectionId = result.data.connectionId;
            
            // Store connection info globally for ETL operations
            window.currentETLConnection = {
                connectionId: connectionId,
                region: result.data.region,
                database: result.data.database,
                warehouse: result.data.warehouse,
                schema: result.data.schema,
                isActive: result.data.isActive,
                createdAt: result.data.createdAt
            };
            
            console.log('🔗 ETL connection stored globally:', window.currentETLConnection);
            
            // Update UI to show connection status (without showing notification)
            updateETLConnectionStatus(true, result.data);
        } else {
            throw new Error(result.message || 'Unknown error creating connection');
        }
        
    } catch (error) {
        console.error('❌ Error creating dynamic ETL connection:', error);
        showNotification(`Failed to create ETL connection: ${error.message}`, 'error');
        updateETLConnectionStatus(false, null);
    }
}
*/

// Update ETL connection status in the UI
function updateETLConnectionStatus(isConnected, connectionData) {
    const statusContainer = document.querySelector('.etl-connection-status') || createETLConnectionStatusContainer();
    
    if (isConnected && connectionData) {
        statusContainer.innerHTML = `
            <div class="connection-status success">
                <span class="status-indicator"></span>
                <div class="status-text">
                    <strong>ETL Connection Active</strong>
                    <small>Database: ${connectionData.database} | Region: ${connectionData.region}</small>
                </div>
            </div>
        `;
        statusContainer.className = 'etl-connection-status connected';
    } else {
        statusContainer.innerHTML = `
            <div class="connection-status error">
                <span class="status-indicator"></span>
                <div class="status-text">
                    <strong>ETL Connection Failed</strong>
                    <small>Please check your selections and try again</small>
                </div>
            </div>
        `;
        statusContainer.className = 'etl-connection-status disconnected';
    }
}

// Create ETL connection status container if it doesn't exist
function createETLConnectionStatusContainer() {
    const container = document.createElement('div');
    container.className = 'etl-connection-status';
    
    // Insert after the database field
    const databaseField = document.querySelector('select[name="database"]');
    if (databaseField && databaseField.parentElement) {
        databaseField.parentElement.appendChild(container);
    } else {
        // Fallback: append to the connection tab
        const connectionTab = document.getElementById('connection-content');
        if (connectionTab) {
            connectionTab.appendChild(container);
        }
    }
    
    return container;
}

// Fetch databases for the selected region
async function fetchDatabasesForRegion(region, databaseField, forceRefresh = false) {
    if (!databaseField) return;
    
    try {
        // Show loading state
        databaseField.innerHTML = '<option value="">Loading databases...</option>';
        databaseField.disabled = true;
        
        // Add loading visual feedback
        databaseField.style.background = 'linear-gradient(90deg, #f8f9fa 0%, #e9ecef 50%, #f8f9fa 100%)';
        databaseField.style.backgroundSize = '200% 100%';
        databaseField.style.animation = 'loading 1.5s ease-in-out infinite';
        
        let result;
        
        if (forceRefresh) {
            // Force fresh data fetch
            showNotification(`Refreshing databases from ${region} environment...`, 'info');
            result = await window.connectionHelper.getDatabasesList(region, true);
        } else {
            // First try to get cached databases
            const cachedResult = await window.connectionHelper.getCachedDatabases(region);
            
            if (cachedResult.success) {
                result = cachedResult;
                console.log(`Using cached databases for ${region}:`, cachedResult.data?.length || 0, 'databases');
            } else {
                // If no cache, fetch fresh data
                showNotification(`Fetching databases from ${region} environment...`, 'info');
                result = await window.connectionHelper.getDatabasesList(region);
            }
        }
        
        if (result.success && result.data) {
            // Populate database dropdown
            populateDatabaseDropdown(databaseField, result.data);
            
            if (result.source === 'fresh' || forceRefresh) {
                showNotification(`Found ${result.data.length} databases in ${region} environment`, 'success');
            } else {
                console.log(`Loaded ${result.data.length} cached databases for ${region}`);
            }
        } else {
            // Handle error
            databaseField.innerHTML = '<option value="">Failed to load databases</option>';
            console.error(`[DV-ETL] Failed to fetch databases from ${region}:`, result.error);
            showNotification(`Failed to fetch databases from ${region}: ${result.error}`, 'error');
            
            // Error visual feedback
            databaseField.style.borderColor = '#dc3545';
            databaseField.style.backgroundColor = '#ffebee';
            setTimeout(() => {
                databaseField.style.borderColor = '';
                databaseField.style.backgroundColor = '';
            }, 5000);
        }
    } catch (error) {
        console.error(`[DV-ETL] Error fetching databases for ${region}:`, error);
        databaseField.innerHTML = '<option value="">Error loading databases</option>';
        showNotification(`Error fetching databases: Unable to reach server. Make sure backend is running on http://localhost:8080`, 'error');
        
        // Error visual feedback
        databaseField.style.borderColor = '#dc3545';
        databaseField.style.backgroundColor = '#ffebee';
        setTimeout(() => {
            databaseField.style.borderColor = '';
            databaseField.style.backgroundColor = '';
        }, 5000);
    } finally {
        databaseField.disabled = false;
        
        // Remove loading animation
        databaseField.style.background = '';
        databaseField.style.backgroundSize = '';
        databaseField.style.animation = '';
    }
}

// Populate database dropdown with fetched data
function populateDatabaseDropdown(databaseField, databases) {
    console.log('🔄 Populating database dropdown for region:', getSelectedRegion());
    
    // Clear existing options
    databaseField.innerHTML = '<option value="">Select Database</option>';
    
    // Add test VMS databases for demonstration (only in DEV environment)
    const region = getSelectedRegion();
    if (region === 'DEV') {
        console.log('✅ Adding VMS test databases for DEV environment');
        const testVMSDatabases = [
            'VMS_CUSTOMER01_DB',
            'VMS_HEALTHCARE_DB', 
            'VMS_FINANCE_DB',
            'VMS_LOGISTICS_DB',
            'VMS_RETAIL_DB'
        ];
        
        // Add separator option
        const separatorOption = document.createElement('option');
        separatorOption.value = '';
        separatorOption.textContent = '--- VMS Tenant Databases (Test Data) ---';
        separatorOption.style.color = '#6c757d';
        separatorOption.style.fontWeight = 'bold';
        separatorOption.disabled = true;
        databaseField.appendChild(separatorOption);
        
        // Add VMS test databases
        testVMSDatabases.forEach(dbName => {
            console.log('➕ Adding VMS database:', dbName);
            const option = document.createElement('option');
            option.value = dbName;
            option.textContent = dbName;
            option.style.color = '#28a745'; // Green color for VMS databases
            databaseField.appendChild(option);
        });
        
        console.log('✅ VMS databases added successfully');
        
        // Add separator for real databases
        if (databases && databases.length > 0) {
            const realSeparatorOption = document.createElement('option');
            realSeparatorOption.value = '';
            realSeparatorOption.textContent = '--- Production Databases ---';
            realSeparatorOption.style.color = '#6c757d';
            realSeparatorOption.style.fontWeight = 'bold';
            realSeparatorOption.disabled = true;
            databaseField.appendChild(realSeparatorOption);
        }
    }
    
    // Add databases to dropdown
    if (databases && databases.length > 0) {
        // Check if these are error databases (indicating environment issues)
        const hasErrorDatabases = databases.some(db => 
            (typeof db === 'string' && db.startsWith('ERROR_')) ||
            (typeof db === 'object' && (db.name || db.database_name || '').startsWith('ERROR_'))
        );
        
        if (hasErrorDatabases) {
            // Handle error databases differently
            const region = getSelectedRegion();
            
            // Add informative option
            const errorOption = document.createElement('option');
            errorOption.value = '';
            errorOption.textContent = `⚠️ ${region} Environment Not Available`;
            errorOption.style.color = '#dc3545';
            errorOption.style.fontWeight = 'bold';
            errorOption.disabled = true;
            databaseField.appendChild(errorOption);
            
            // Add explanation options
            const explanations = [
                '• Connection credentials may be incorrect',
                '• Snowflake instance may be inactive',
                '• Network connectivity issues',
                '• Please contact system administrator'
            ];
            
            explanations.forEach(explanation => {
                const option = document.createElement('option');
                option.value = '';
                option.textContent = explanation;
                option.style.color = '#6c757d';
                option.style.fontSize = '0.9em';
                option.disabled = true;
                databaseField.appendChild(option);
            });
            
            // Visual feedback for error state
            databaseField.style.borderColor = '#ffc107';
            databaseField.style.backgroundColor = '#fff3cd';
            
            // Show user-friendly notification
            showNotification(`${region} environment is currently not accessible. Please try DEV environment or contact support.`, 'warning');
            
            console.log(`Environment ${region} returned error databases:`, databases);
            
        } else {
            // Handle normal databases
            databases.forEach(db => {
                const option = document.createElement('option');
                
                // Handle different data formats from SHOW DATABASES query
                let dbName;
                if (typeof db === 'string') {
                    dbName = db;
                } else if (typeof db === 'object') {
                    // SHOW DATABASES returns objects with property names like 'name', 'database_name', etc.
                    dbName = db.name || db.database_name || db.DATABASE_NAME || db.Name || 
                            (db.hasOwnProperty('0') ? db['0'] : null); // Handle array-like objects
                }
                
                if (dbName) {
                    option.value = dbName;
                    option.textContent = dbName;
                    databaseField.appendChild(option);
                }
            });
            
            console.log(`Populated database dropdown with ${databases.length} databases`);
            
            // Add positive visual feedback for successful load
            databaseField.style.borderColor = '#28a745';
            databaseField.style.backgroundColor = '';
            setTimeout(() => {
                databaseField.style.borderColor = '';
            }, 2000);
        }
    } else {
        const option = document.createElement('option');
        option.value = '';
        option.textContent = 'No databases found';
        databaseField.appendChild(option);
        
        // Visual feedback for empty result
        databaseField.style.borderColor = '#ffc107';
        setTimeout(() => {
            databaseField.style.borderColor = '';
        }, 2000);
    }
}

// Refresh database list manually
function refreshDatabaseList() {
    const regionSelect = document.getElementById('region');
    const databaseField = document.getElementById('database');
    const refreshButton = document.querySelector('.btn-refresh');
    
    if (!regionSelect || !regionSelect.value) {
        showNotification('Please select a region first', 'warning');
        return;
    }
    
    if (!databaseField) {
        console.error('Database field not found');
        return;
    }
    
    // Disable refresh button during loading
    if (refreshButton) {
        refreshButton.disabled = true;
        refreshButton.innerHTML = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" class="spinning"><circle cx="12" cy="12" r="10"></circle><path d="M12 6v6l4 2"></path></svg>';
    }
    
    // Clear cache and fetch fresh data
    window.connectionHelper.clearDatabasesCache(regionSelect.value)
        .then(() => {
            return fetchDatabasesForRegion(regionSelect.value, databaseField, true); // Force refresh
        })
        .finally(() => {
            // Re-enable refresh button
            if (refreshButton) {
                refreshButton.disabled = false;
                refreshButton.innerHTML = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="23,4 23,10 17,10"></polyline><polyline points="1,20 1,14 7,14"></polyline><path d="M20.49 9A9 9 0 0 0 5.64 5.64L1 10m22 4l-4.64 4.36A9 9 0 0 1 3.51 15"></path></svg>';
            }
        });
}

// Switch between connection and tasks tabs
function switchTab(tabName) {
    // Update tab buttons
    document.querySelectorAll('.tab-button').forEach(btn => btn.classList.remove('active'));
    event.target.classList.add('active');
    
    // Update tab content
    document.querySelectorAll('.tab-content').forEach(content => content.classList.remove('active'));
    document.getElementById(tabName + 'Tab').classList.add('active');
    
    currentTab = tabName;
}

// Switch between connection and tasks tabs
function switchTab(tabName) {
    // Update tab buttons
    document.querySelectorAll('.tab-button').forEach(btn => btn.classList.remove('active'));
    event.target.classList.add('active');
    
    // Update tab content
    document.querySelectorAll('.tab-content').forEach(content => content.classList.remove('active'));
    document.getElementById(tabName + 'Tab').classList.add('active');
    
    currentTab = tabName;
}

// Validate individual field
function validateField(event) {
    const field = event.target;
    const value = field.value.trim();
    
    field.style.borderColor = '#e9ecef';
    
    if (!value && field.required) {
        field.style.borderColor = '#dc3545';
        return false;
    }
    
    field.style.borderColor = '#28a745';
    return true;
}

// Test Snowflake connection
async function testSnowflakeConnection() {
    const config = getSnowflakeConfig();
    
    if (!validateSnowflakeConfig(config)) {
        showNotification('Please fill in all required fields', 'error');
        return;
    }
    
    showModal('Testing Connection...', 'Connecting to Snowflake server');
    displayConnectionStatus('Testing', 'Attempting to connect...');
    
    try {
        // Use the new connection helper
        const result = await window.connectionHelper.testConnection(config);
        hideModal();
        
        if (result.success) {
            // Connection successful - status updated by global listener
            console.log('Connection details:', result.data.connectionInfo);
        } else {
            // Connection failed - status updated by global listener
        }
    } catch (error) {
        hideModal();
        displayConnectionStatus('Error', 'Unable to reach server');
        console.error('Connection test error:', error);
        showNotification('Connection test failed: Unable to reach server', 'error');
    }
}

// Get Snowflake configuration from form
function getSnowflakeConfig() {
    return {
        region: document.getElementById('region').value,
        serverName: document.getElementById('serverName').value,
        userName: document.getElementById('userName').value,
        warehouse: document.getElementById('warehouse').value,
        database: document.getElementById('database').value,
        schema: document.getElementById('schema').value
    };
}

// Validate Snowflake configuration
function validateSnowflakeConfig(config) {
    const required = ['region', 'serverName', 'userName', 'warehouse', 'database', 'schema'];
    return required.every(field => config[field] && config[field].trim() !== '');
}

// Validate job configuration
function validateJobConfig() {
    const config = getSnowflakeConfig();
    
    if (!validateSnowflakeConfig(config)) {
        showNotification('Configuration validation failed. Please check all required fields.', 'error');
        return;
    }
    
    showNotification('Configuration is valid!', 'success');
}

// Save job configuration
function saveJobConfig() {
    const config = getSnowflakeConfig();
    
    if (!validateSnowflakeConfig(config)) {
        showNotification('Please fill in all required fields before saving', 'error');
        return;
    }
    
    // Save to global connection manager
    window.globalConnectionManager.saveConnection(config, false);
    showNotification('Configuration saved successfully!', 'success');
}

// Handle form submission
function handleSnowflakeJobSubmit(event) {
    event.preventDefault();
    
    const config = getSnowflakeConfig();
    
    if (!validateSnowflakeConfig(config)) {
        showNotification('Please fill in all required fields', 'error');
        return;
    }
    
    snowflakeConfig = config;
    triggerSnowflakeJob();
}

// Trigger Snowflake job
async function triggerSnowflakeJob() {
    showModal('Triggering Snowflake Job...', 'Starting ETL job execution');
    
    try {
        // Use connection helper to trigger job
        const result = await window.connectionHelper.triggerJob('ETL', {
            description: 'Snowflake ETL job execution',
            jobName: 'DV_ETL_SNOWFLAKE_' + Date.now(),
            triggeredBy: getCurrentUser().name
        });
        
        if (result.success) {
            // Update status
            updateJobStatus('running');
            
            // Reset all tasks to pending state
            tasks.forEach(task => {
                task.status = 'pending';
                task.progress = 0;
                task.startTime = null;
                task.duration = '--';
            });
            
            hideModal();
            showNotification('Snowflake job triggered successfully!', 'success');
            
            // Add to dashboard job history
            addJobToHistory('DV_ETL_SNOWFLAKE_' + Date.now(), 'DV-ETL', 'Snowflake ETL job execution');
            
            // Start monitoring job progress
            monitorJobProgress(result.data.jobId);
            updateTasksTable();
            updateOverallProgress();
        } else {
            hideModal();
            showNotification(`Failed to trigger job: ${result.error}`, 'error');
        }
    } catch (error) {
        hideModal();
        console.error('Job trigger error:', error);
        showNotification('Failed to trigger job: Unable to reach server', 'error');
    }
}

// Add job to dashboard history
function addJobToHistory(jobName, jobType, description) {
    // Call the dashboard function to add to job history
    if (window.dashboardFunctions && window.dashboardFunctions.addJobToHistory) {
        return window.dashboardFunctions.addJobToHistory(jobName, jobType, description);
    }
    
    // Fallback: store in localStorage for dashboard to pick up
    const newJob = {
        id: 'job_' + Date.now(),
        name: jobName,
        description: description,
        type: jobType,
        status: 'Running',
        triggeredBy: getCurrentUser(),
        startTime: new Date().toISOString(),
        duration: '0m',
        endTime: null
    };
    
    let jobHistory = JSON.parse(localStorage.getItem('jobHistory') || '[]');
    jobHistory.unshift(newJob);
    localStorage.setItem('jobHistory', JSON.stringify(jobHistory));
    
    return newJob.id;
}

// Monitor job progress from backend
async function monitorJobProgress(jobId) {
    const pollInterval = 5000; // Poll every 5 seconds
    
    const poll = async () => {
        try {
            const result = await window.globalConnectionManager.monitorJob(jobId);
            
            if (result.success && result.data) {
                // Update tasks based on job status
                if (result.data.tasks && result.data.tasks.length > 0) {
                    result.data.tasks.forEach((taskUpdate, index) => {
                        if (tasks[index]) {
                            tasks[index].status = taskUpdate.status;
                            tasks[index].progress = taskUpdate.progress;
                            tasks[index].startTime = taskUpdate.startTime;
                            tasks[index].duration = taskUpdate.duration;
                        }
                    });
                    
                    updateTasksTable();
                    updateOverallProgress();
                }
                
                // Continue polling if job is still running
                if (result.data.jobStatus === 'running' || result.data.jobStatus === 'pending') {
                    setTimeout(poll, pollInterval);
                } else {
                    // Job completed
                    updateJobStatus(result.data.jobStatus);
                    showNotification(`Job ${result.data.jobStatus}!`, result.data.jobStatus === 'completed' ? 'success' : 'warning');
                }
            } else {
                console.error('Failed to get job status:', result.error);
            }
        } catch (error) {
            console.error('Error monitoring job progress:', error);
            // Fall back to simulated progress
            startNextTask();
        }
    };
    
    // Start polling
    setTimeout(poll, pollInterval);
}

// Display connection status
function displayConnectionStatus(status, details = '') {
    const statusDisplay = document.getElementById('statusDisplay');
    if (!statusDisplay) return;
    
    const connectionStatusHtml = `
        <div class="status-item">
            <span class="status-label">Connection Status:</span>
            <span class="status-value ${status.toLowerCase()}">${status}</span>
        </div>
        ${details ? `<div class="status-item">
            <span class="status-label">Details:</span>
            <span class="status-value">${details}</span>
        </div>` : ''}
    `;
    
    // Update or add connection status
    const existingConnectionStatus = statusDisplay.querySelector('.connection-status');
    if (existingConnectionStatus) {
        existingConnectionStatus.innerHTML = connectionStatusHtml;
    } else {
        const connectionDiv = document.createElement('div');
        connectionDiv.className = 'connection-status';
        connectionDiv.innerHTML = connectionStatusHtml;
        statusDisplay.insertBefore(connectionDiv, statusDisplay.firstChild);
    }
}

// Get current user info
function getCurrentUser() {
    return {
        name: currentUser ? `${currentUser.firstName} ${currentUser.lastName}` : 'System User',
        email: currentUser ? currentUser.email : 'system@company.com',
        initials: currentUser ? 
            (currentUser.firstName.charAt(0) + currentUser.lastName.charAt(0)).toUpperCase() : 
            'SU'
    };
}

// Start the next pending task
function startNextTask() {
    const pendingTask = tasks.find(task => task.status === 'pending');
    if (pendingTask) {
        pendingTask.status = 'running';
        pendingTask.startTime = new Date().toISOString();
        pendingTask.progress = 0;
        updateTasksTable();
    }
}

// Update running tasks progress
function updateRunningTasks() {
    tasks.forEach(task => {
        if (task.status === 'running') {
            // Simulate progress
            task.progress = Math.min(100, task.progress + Math.random() * 5);
            
            // Complete task when progress reaches 100%
            if (task.progress >= 100) {
                task.status = 'completed';
                task.progress = 100;
                
                // Start next task
                setTimeout(startNextTask, 1000);
            }
            
            // Update duration
            if (task.startTime) {
                const start = new Date(task.startTime);
                const now = new Date();
                const duration = Math.floor((now - start) / 1000);
                const minutes = Math.floor(duration / 60);
                const seconds = duration % 60;
                task.duration = `${minutes}m ${seconds}s`;
            }
        }
    });
    
    updateTasksTable();
    updateOverallProgress();
}

// Update tasks table
function updateTasksTable() {
    const tbody = document.getElementById('tasksTableBody');
    if (!tbody) return;
    
    tbody.innerHTML = '';
    
    tasks.forEach(task => {
        const row = createTaskRow(task);
        tbody.appendChild(row);
    });
}

// Create task row element
function createTaskRow(task) {
    const row = document.createElement('tr');
    row.className = 'task-row';
    row.setAttribute('data-task-id', task.id);
    
    const statusIcon = getTaskStatusIcon(task.status);
    const actionButton = getTaskActionButton(task);
    
    const startTime = task.startTime ? new Date(task.startTime) : null;
    const timeDisplay = startTime ? {
        primary: startTime.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' }),
        secondary: startTime.toLocaleDateString('en-US', { month: 'short', day: 'numeric' })
    } : { primary: '--', secondary: '--' };
    
    row.innerHTML = `
        <td>
            <div class="task-name-cell">
                <span class="task-name">${task.name}</span>
                <span class="task-description">${task.description}</span>
            </div>
        </td>
        <td>
            <span class="task-status ${task.status}">
                ${statusIcon}
                ${task.status.charAt(0).toUpperCase() + task.status.slice(1)}
            </span>
        </td>
        <td>
            <div class="progress-container">
                <div class="progress-bar-small">
                    <div class="progress-fill-small" style="width: ${task.progress}%"></div>
                </div>
                <span class="progress-text">${task.progress}%</span>
            </div>
        </td>
        <td>
            <div class="time-cell">
                <span class="time-primary">${timeDisplay.primary}</span>
                <span class="time-secondary">${timeDisplay.secondary}</span>
            </div>
        </td>
        <td><span class="duration">${task.duration}</span></td>
        <td>
            <div class="task-actions">
                <button class="action-btn" onclick="viewTaskDetails('${task.id}')" title="View Details">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path>
                        <circle cx="12" cy="12" r="3"></circle>
                    </svg>
                </button>
                ${actionButton}
            </div>
        </td>
    `;
    
    return row;
}

// Get task status icon
function getTaskStatusIcon(status) {
    const icons = {
        'completed': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <polyline points="20,6 9,17 4,12"></polyline>
                      </svg>`,
        'running': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <circle cx="12" cy="12" r="10"></circle>
                      <line x1="12" y1="8" x2="12" y2="12"></line>
                      <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>`,
        'pending': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <circle cx="12" cy="12" r="10"></circle>
                      <line x1="12" y1="6" x2="12" y2="12"></line>
                      <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>`,
        'suspended': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <rect x="6" y="4" width="4" height="16"></rect>
                        <rect x="14" y="4" width="4" height="16"></rect>
                      </svg>`,
        'failed': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                     <circle cx="12" cy="12" r="10"></circle>
                     <line x1="15" y1="9" x2="9" y2="15"></line>
                     <line x1="9" y1="9" x2="15" y2="15"></line>
                   </svg>`
    };
    
    return icons[status] || '';
}

// Get task action button
function getTaskActionButton(task) {
    if (task.status === 'running') {
        return `<button class="action-btn suspend-btn" onclick="suspendTask('${task.id}')" title="Suspend Task">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <rect x="6" y="4" width="4" height="16"></rect>
                        <rect x="14" y="4" width="4" height="16"></rect>
                    </svg>
                </button>`;
    } else if (task.status === 'suspended') {
        return `<button class="action-btn resume-btn" onclick="resumeTask('${task.id}')" title="Resume Task">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <polygon points="5,3 19,12 5,21"></polygon>
                    </svg>
                </button>`;
    }
    return '';
}

// Task management functions
function suspendTask(taskId) {
    const task = tasks.find(t => t.id === taskId);
    if (task && task.status === 'running') {
        task.status = 'suspended';
        updateTasksTable();
        showNotification(`Task "${task.name}" suspended`, 'warning');
    }
}

function resumeTask(taskId) {
    const task = tasks.find(t => t.id === taskId);
    if (task && task.status === 'suspended') {
        task.status = 'running';
        if (!task.startTime) {
            task.startTime = new Date().toISOString();
        }
        updateTasksTable();
        showNotification(`Task "${task.name}" resumed`, 'success');
    }
}

function suspendAllTasks() {
    if (confirm('Are you sure you want to suspend all running tasks?')) {
        tasks.forEach(task => {
            if (task.status === 'running') {
                task.status = 'suspended';
            }
        });
        updateTasksTable();
        showNotification('All running tasks suspended', 'warning');
    }
}

function resumeAllTasks() {
    const suspendedTasks = tasks.filter(t => t.status === 'suspended');
    if (suspendedTasks.length === 0) {
        showNotification('No suspended tasks to resume', 'info');
        return;
    }
    
    if (confirm(`Are you sure you want to resume ${suspendedTasks.length} suspended task(s)?`)) {
        suspendedTasks.forEach(task => {
            task.status = 'running';
            if (!task.startTime) {
                task.startTime = new Date().toISOString();
            }
        });
        updateTasksTable();
        showNotification(`${suspendedTasks.length} task(s) resumed`, 'success');
    }
}

function refreshTaskStatus() {
    updateTasksTable();
    showNotification('Task status refreshed', 'info');
}

function viewTaskDetails(taskId) {
    const task = tasks.find(t => t.id === taskId);
    if (!task) return;
    
    const details = `Task Details:
    
Name: ${task.name}
Description: ${task.description}
Status: ${task.status}
Progress: ${task.progress}%
Start Time: ${task.startTime ? new Date(task.startTime).toLocaleString() : 'Not started'}
Duration: ${task.duration}`;
    
    alert(details);
}

// Update overall progress and task statistics
function updateOverallProgress() {
    const completedTasks = tasks.filter(t => t.status === 'completed').length;
    const runningTasks = tasks.filter(t => t.status === 'running').length;
    const suspendedTasks = tasks.filter(t => t.status === 'suspended').length;
    const pendingTasks = tasks.filter(t => t.status === 'pending').length;
    const overallProgress = Math.floor((completedTasks / tasks.length) * 100);
    
    // Update task statistics in the UI
    const totalTasksElement = document.getElementById('totalTasks');
    const runningTasksElement = document.getElementById('runningTasks');
    const completedTasksElement = document.getElementById('completedTasks');
    const suspendedTasksElement = document.getElementById('suspendedTasks');
    
    if (totalTasksElement) totalTasksElement.textContent = tasks.length;
    if (runningTasksElement) runningTasksElement.textContent = runningTasks;
    if (completedTasksElement) completedTasksElement.textContent = completedTasks;
    if (suspendedTasksElement) suspendedTasksElement.textContent = suspendedTasks;
    
    // Update overall job status based on task states
    updateJobStatus(getJobStatus());
}

// Get overall job status based on task states
function getJobStatus() {
    const hasRunning = tasks.some(t => t.status === 'running');
    const hasSuspended = tasks.some(t => t.status === 'suspended');
    const allCompleted = tasks.every(t => t.status === 'completed');
    const hasFailed = tasks.some(t => t.status === 'failed');
    
    if (hasFailed) return 'failed';
    if (allCompleted) return 'completed';
    if (hasRunning) return 'running';
    if (hasSuspended) return 'suspended';
    return 'pending';
}

// Update job status display
function updateJobStatus(status) {
    const statusElement = document.querySelector('.status-value.ready');
    if (statusElement) {
        statusElement.textContent = status.charAt(0).toUpperCase() + status.slice(1);
        statusElement.className = `status-value ${status}`;
    }
}

// Utility functions for modal and notifications
function showModal(title, description) {
    const modal = document.getElementById('loadingModal');
    const loadingText = document.getElementById('loadingText');
    const loadingDescription = document.getElementById('loadingDescription');
    
    if (modal && loadingText && loadingDescription) {
        loadingText.textContent = title;
        loadingDescription.textContent = description;
        modal.classList.add('show');
    }
}

function hideModal() {
    const modal = document.getElementById('loadingModal');
    if (modal) {
        modal.classList.remove('show');
    }
}

function showNotification(message, type = 'info') {
    // Create notification element if it doesn't exist
    let notification = document.getElementById('notification');
    if (!notification) {
        notification = document.createElement('div');
        notification.id = 'notification';
        notification.style.cssText = `
            position: fixed;
            top: 20px;
            right: 20px;
            padding: 12px 20px;
            border-radius: 6px;
            color: white;
            font-weight: 500;
            z-index: 1000;
            opacity: 0;
            transition: all 0.3s ease;
            max-width: 300px;
            box-shadow: 0 4px 12px rgba(0,0,0,0.15);
        `;
        document.body.appendChild(notification);
    }
    
    // Set notification style based on type
    const colors = {
        success: '#28a745',
        error: '#dc3545',
        warning: '#ffc107',
        info: '#17a2b8'
    };
    
    notification.style.backgroundColor = colors[type] || colors.info;
    notification.textContent = message;
    notification.style.opacity = '1';
    notification.style.transform = 'translateY(0)';
    
    // Auto-hide after 4 seconds
    setTimeout(() => {
        notification.style.opacity = '0';
        notification.style.transform = 'translateY(-20px)';
    }, 4000);
}

// Add activity to dashboard history
function addActivityToHistory(operation, details, status) {
    const activity = {
        operation: operation,
        details: details,
        status: status,
        timestamp: new Date().toISOString(),
        user: currentUser.firstName + ' ' + currentUser.lastName
    };
    
    let history = JSON.parse(localStorage.getItem('activityHistory') || '[]');
    history.unshift(activity);
    history = history.slice(0, 10);
    
    localStorage.setItem('activityHistory', JSON.stringify(history));
}

// Navigation function
function goBack() {
    window.location.href = 'dashboard.html';
}

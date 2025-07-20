// Global Variables
let currentUser = {
    firstName: '',
    lastName: '',
    email: '',
    mobile: ''
};

let connectionConfig = {};
let isAdvancedVisible = false;

// Initialize page when loaded
document.addEventListener('DOMContentLoaded', function() {
    loadUserData();
    initializeEventListeners();
    setupGlobalConnectionListener();
    
    // Setup ingestion username change handling with a slight delay
    setTimeout(setupIngestionUsernameChangeHandling, 500);
});

// Initialize event listeners
function initializeEventListeners() {
    // Pipeline name change handler
    const pipelineSelect = document.getElementById('pipelineName');
    if (pipelineSelect) {
        pipelineSelect.addEventListener('change', handlePipelineChange);
    }
    
    // Region change handler
    const regionSelect = document.getElementById('region');
    if (regionSelect) {
        regionSelect.addEventListener('change', handleRegionChange);
    }
    
    // Database change handler for automatic ingestion username population
    const databaseSelect = document.getElementById('database');
    if (databaseSelect && !window.adfDatabaseChangeHandlerAttached) {
        console.log('✅ ADF: Database select found, adding event listener');
        databaseSelect.addEventListener('change', handleDatabaseChange);
        window.adfDatabaseChangeHandlerAttached = true;
    } else if (window.adfDatabaseChangeHandlerAttached) {
        console.log('ℹ️ ADF: Database change handler already attached, skipping');
    } else {
        console.log('❌ ADF: Database select not found!');
    }
    
    // Form validation
    const requiredFields = document.querySelectorAll('[required]');
    requiredFields.forEach(field => {
        field.addEventListener('blur', validateField);
    });
}

// Handle region selection change
async function handleRegionChange(event) {
    const selectedRegion = event.target.value;
    const serverField = document.getElementById('server');
    const databaseField = document.getElementById('database');
    
    if (selectedRegion) {
        try {
            // Show loading state for server field
            serverField.value = 'Loading server URL...';
            serverField.disabled = true;
            
            // Try to fetch server URL from backend first
            const response = await fetch(`http://localhost:8080/api/connection/server-url/${selectedRegion}`);
            const result = await response.json();
            
            if (result.success && result.data) {
                serverField.value = result.data;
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
                serverField.value = fallbackUrls[selectedRegion];
                showNotification(`Using fallback server URL for ${selectedRegion} (backend unavailable)`, 'warning');
                console.log(`Fallback server URL used for ${selectedRegion}:`, fallbackUrls[selectedRegion]);
                
                // Fetch databases for the selected region
                fetchDatabasesForRegion(selectedRegion, databaseField);
            } else {
                serverField.value = '';
                showNotification(`Unknown region: ${selectedRegion}`, 'error');
            }
        } finally {
            serverField.disabled = false;
        }
    } else {
        serverField.value = '';
        // Clear database options
        if (databaseField) {
            databaseField.innerHTML = '<option value="">Select Database</option>';
        }
    }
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
            showNotification(`Failed to fetch databases from ${region}: ${result.error}`, 'error');
            
            // Error visual feedback
            databaseField.style.borderColor = '#dc3545';
            setTimeout(() => {
                databaseField.style.borderColor = '';
            }, 3000);
        }
    } catch (error) {
        console.error('Error fetching databases:', error);
        databaseField.innerHTML = '<option value="">Error loading databases</option>';
        showNotification('Error fetching databases: Unable to reach server', 'error');
        
        // Error visual feedback
        databaseField.style.borderColor = '#dc3545';
        setTimeout(() => {
            databaseField.style.borderColor = '';
        }, 3000);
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
    console.log('🔄 ADF: Populating database dropdown');
    
    // Clear existing options
    databaseField.innerHTML = '<option value="">Select Database</option>';
    
    // Add databases to dropdown
    if (databases && databases.length > 0) {
        databases.forEach(db => {
            const option = document.createElement('option');
            // Handle both array format (from SHOW DATABASES) and object format
            const dbName = typeof db === 'string' ? db : (db.name || db.database_name || db.DATABASE_NAME);
            
            option.value = dbName;
            option.textContent = dbName;
            databaseField.appendChild(option);
        });
        
        console.log(`ADF: Populated database dropdown with ${databases.length} databases`);
    } else {
        const option = document.createElement('option');
        option.value = '';
        option.textContent = 'No databases found';
        databaseField.appendChild(option);
    }
}

// Helper function to get currently selected region
function getSelectedRegion() {
    const regionSelect = document.getElementById('region');
    return regionSelect ? regionSelect.value : '';
}

// Refresh database list function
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

// Handle database selection change - Auto-populate ingestion username and fetch site codes
function handleDatabaseChange(event) {
    console.log('🔍 ADF: Database change detected:', event.target.value);
    console.log('🔍 ADF: Event type:', event.type, 'Target:', event.target.id);
    
    const selectedDatabase = event.target.value;
    const ingestionUsernameField = document.querySelector('input[name="username"]');
    const siteCodeField = document.getElementById('siteCode');
    
    console.log('🔍 ADF: Selected database:', selectedDatabase);
    console.log('🔍 ADF: Ingestion username field found:', !!ingestionUsernameField);
    console.log('🔍 ADF: Site code field found:', !!siteCodeField);
    console.log('🔍 ADF: Site code field tag:', siteCodeField ? siteCodeField.tagName : 'null');
    
    if (!selectedDatabase) {
        console.log('⚠️ ADF: Database cleared - resetting fields');
        if (ingestionUsernameField) {
            ingestionUsernameField.value = '';
            ingestionUsernameField.style.backgroundColor = '';
            ingestionUsernameField.style.border = '';
            ingestionUsernameField.title = '';
        }
        if (siteCodeField) {
            resetSiteCodeField(siteCodeField);
        }
        return;
    }
    
    if (!ingestionUsernameField || !siteCodeField) {
        console.log('⚠️ ADF: Missing required fields');
        console.log('⚠️ ADF: ingestionUsernameField:', !!ingestionUsernameField);
        console.log('⚠️ ADF: siteCodeField:', !!siteCodeField);
        return;
    }
    
    // Check if database follows VMS_<TENANTID>_DB naming convention
    const vmsPattern = /^VMS_(.+?)_DB$/i;
    const match = selectedDatabase.match(vmsPattern);
    
    console.log('🔍 ADF: VMS pattern match:', match);
    console.log('🔍 ADF: Pattern test result:', vmsPattern.test(selectedDatabase));
    
    if (match && match[1]) {
        // Extract TENANTID and construct ingestion username: VMS_<TENANTID>_INGESTION_USER
        const tenantId = match[1];
        const constructedUsername = `VMS_${tenantId}_INGESTION_USER`;
        
        console.log('✅ ADF: Auto-populating ingestion username:', constructedUsername);
        console.log('🔍 ADF: Fetching site codes for tenant:', tenantId);
        
        // Populate the ingestion username field using our tracking system
        if (window.setADFIngestionUsernameValue) {
            window.setADFIngestionUsernameValue(constructedUsername, true);
        } else {
            // Fallback if tracking not yet setup
            ingestionUsernameField.value = constructedUsername;
            ingestionUsernameField.style.backgroundColor = '#e8f5e8';
            ingestionUsernameField.title = 'Auto-populated from VMS database selection';
        }
        
        // Visual feedback
        ingestionUsernameField.style.border = '2px solid #28a745';
        ingestionUsernameField.style.transition = 'all 0.3s ease';
        
        // Show notification
        showNotification(`Ingestion username auto-populated for tenant: ${tenantId}`, 'success');
        
        // Remove visual feedback after 2 seconds
        setTimeout(() => {
            ingestionUsernameField.style.backgroundColor = '';
            ingestionUsernameField.style.border = '';
            ingestionUsernameField.title = '';
        }, 2000);
        
        // Fetch site codes for this tenant
        console.log('🚀 ADF: About to call fetchSiteCodesForTenant...');
        fetchSiteCodesForTenant(tenantId, siteCodeField);
        
        console.log(`ADF: Auto-populated ingestion username: ${constructedUsername} for database: ${selectedDatabase}`);
        
    } else {
        console.log('⚠️ ADF: Database does not match VMS pattern:', selectedDatabase);
        
        // Database doesn't follow VMS convention, clear any auto-populated fields
        // Only clear if the current values follow the VMS patterns
        const currentUsername = ingestionUsernameField.value;
        const usernamePattern = /^VMS_.+?_INGESTION_USER$/i;
        
        if (currentUsername && usernamePattern.test(currentUsername)) {
            ingestionUsernameField.value = '';
            ingestionUsernameField.title = '';
            showNotification('Database doesn\'t follow VMS naming convention. Please enter ingestion username manually.', 'info');
            console.log('🧹 ADF: Cleared auto-populated ingestion username');
        }
        
        // Reset site code field for non-VMS databases
        resetSiteCodeField(siteCodeField);
        showNotification('Site codes not available for non-VMS databases.', 'info');
    }
}

// Fetch site codes for a specific tenant from Snowflake
async function fetchSiteCodesForTenant(tenantId, siteCodeField) {
    try {
        console.log('🔍 ADF: Fetching site codes for tenant:', tenantId);
        
        // Get the current environment/region from the region dropdown
        const regionSelect = document.getElementById('region');
        const currentEnvironment = regionSelect ? regionSelect.value : 'DEV';
        
        if (!currentEnvironment) {
            throw new Error('No environment/region selected. Please select a region first.');
        }
        
        console.log('🔍 ADF: Using environment:', currentEnvironment);
        
        // Show loading state in site code field
        setSiteCodeLoading(siteCodeField, true);
        showNotification(`🔍 Fetching site codes for ${currentEnvironment}...`, 'info');
        
        const response = await fetch(`http://localhost:8080/api/adf/site-codes/${currentEnvironment}`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                tenantId: tenantId,
                query: "SELECT TENANTID FROM ACDP_CONFIG_DB.CNFG.TENANTINFO WHERE ENTERPRISETENANTID = ? AND issite = TRUE"
            })
        });
        
        console.log('🔍 ADF: Site codes response status:', response.status);
        
        if (!response.ok) {
            const errorText = await response.text();
            console.error('❌ ADF: Site codes fetch failed:', response.status, errorText);
            throw new Error(`HTTP error ${response.status}: ${response.statusText}`);
        }
        
        const result = await response.json();
        console.log('🔍 ADF: Site codes result:', result);
        
        if (result.success && result.data && Array.isArray(result.data) && result.data.length > 0) {
            populateSiteCodeDropdown(siteCodeField, result.data, tenantId);
            showNotification(`✅ Found ${result.data.length} site code(s) for tenant: ${tenantId} in ${currentEnvironment}`, 'success');
        } else {
            // Handle case when no site codes found or backend returns error
            const errorMessage = result.message || `No site codes found for this tenant in ${currentEnvironment} environment`;
            console.warn('⚠️ ADF: No site codes available:', errorMessage);
            
            // Show error in dropdown instead of sample values
            showNoSiteCodesError(siteCodeField, tenantId, errorMessage);
            showNotification(`❌ ${errorMessage}`, 'error');
        }
        
    } catch (error) {
        console.error('❌ ADF: Error fetching site codes:', error);
        resetSiteCodeField(siteCodeField);
        showNotification(`❌ Failed to fetch site codes: ${error.message}`, 'error');
    } finally {
        setSiteCodeLoading(siteCodeField, false);
    }
}

// Populate site code dropdown with fetched data
function populateSiteCodeDropdown(siteCodeField, siteCodes, tenantId) {
    console.log('🔄 ADF: Populating site code dropdown for tenant:', tenantId);
    
    // Convert input field to select dropdown if it isn't already
    if (siteCodeField.tagName.toLowerCase() !== 'select') {
        const selectElement = convertToSelect(siteCodeField);
        if (!selectElement) {
            console.error('❌ ADF: Failed to convert site code field to select');
            return;
        }
        siteCodeField = selectElement;
    }
    
    // Clear existing options
    siteCodeField.innerHTML = '<option value="">Select Site Code</option>';
    
    if (siteCodes && siteCodes.length > 0) {
        // Add separator for tenant info
        const separatorOption = document.createElement('option');
        separatorOption.value = '';
        separatorOption.textContent = `--- Site Codes for ${tenantId} ---`;
        separatorOption.style.color = '#6c757d';
        separatorOption.style.fontWeight = 'bold';
        separatorOption.disabled = true;
        siteCodeField.appendChild(separatorOption);
        
        // Add site codes
        siteCodes.forEach(siteCode => {
            console.log('➕ ADF: Adding site code:', siteCode);
            const option = document.createElement('option');
            
            // Handle different response formats
            const codeValue = typeof siteCode === 'string' ? siteCode : 
                            (siteCode.TENANTID || siteCode.tenantid || siteCode.TenantId || siteCode);
            
            if (codeValue) {
                option.value = codeValue;
                option.textContent = codeValue;
                option.style.color = '#28a745'; // Green color for fetched site codes
                siteCodeField.appendChild(option);
            }
        });
        
        // Add visual feedback for successful population
        siteCodeField.style.borderColor = '#28a745';
        siteCodeField.style.backgroundColor = '#f8fff8';
        
        // Remove visual feedback after 2 seconds
        setTimeout(() => {
            siteCodeField.style.borderColor = '';
            siteCodeField.style.backgroundColor = '';
        }, 2000);
        
        console.log('✅ ADF: Site code dropdown populated successfully');
    } else {
        // No site codes found
        const option = document.createElement('option');
        option.value = '';
        option.textContent = 'No site codes found';
        option.disabled = true;
        siteCodeField.appendChild(option);
        
        siteCodeField.style.borderColor = '#ffc107';
        siteCodeField.style.backgroundColor = '#fff3cd';
    }
}

// Convert input field to select dropdown
function convertToSelect(inputField) {
    const selectElement = document.createElement('select');
    selectElement.id = inputField.id;
    selectElement.name = inputField.name;
    selectElement.className = inputField.className;
    selectElement.required = inputField.required;
    
    // Copy any other attributes
    Array.from(inputField.attributes).forEach(attr => {
        if (!['type', 'value', 'placeholder'].includes(attr.name)) {
            selectElement.setAttribute(attr.name, attr.value);
        }
    });
    
    // Replace the input field with select
    inputField.parentNode.replaceChild(selectElement, inputField);
    
    console.log('🔄 ADF: Converted input field to select dropdown');
    return selectElement;
}

// Reset site code field to default state
function resetSiteCodeField(siteCodeField) {
    if (siteCodeField.tagName.toLowerCase() === 'select') {
        siteCodeField.innerHTML = '<option value="">Select Site Code</option>';
    } else {
        siteCodeField.value = '';
        siteCodeField.placeholder = 'e.g., NYC01, LA02, CHI03';
    }
    
    // Reset visual styling
    siteCodeField.style.borderColor = '';
    siteCodeField.style.backgroundColor = '';
    
    console.log('🧹 ADF: Site code field reset');
}

// Show error in site code field when no site codes are found
function showNoSiteCodesError(siteCodeField, tenantId, errorMessage) {
    console.log('❌ ADF: Showing site codes error for tenant:', tenantId);
    
    // Convert input field to select dropdown if it isn't already
    if (siteCodeField.tagName.toLowerCase() !== 'select') {
        const selectElement = convertToSelect(siteCodeField);
        if (!selectElement) {
            console.error('❌ ADF: Failed to convert site code field to select');
            return;
        }
        siteCodeField = selectElement;
    }
    
    // Clear existing options and show error
    siteCodeField.innerHTML = '';
    
    // Add error message option
    const errorOption = document.createElement('option');
    errorOption.value = '';
    errorOption.textContent = `❌ ${errorMessage}`;
    errorOption.style.color = '#dc3545';
    errorOption.style.fontWeight = 'bold';
    errorOption.disabled = true;
    errorOption.selected = true;
    siteCodeField.appendChild(errorOption);
    
    // Add visual feedback for error state
    siteCodeField.style.borderColor = '#dc3545';
    siteCodeField.style.backgroundColor = '#f8d7da';
    siteCodeField.disabled = true;
    
    console.log('❌ ADF: Site code error displayed:', errorMessage);
}

// Set loading state for site code field
function setSiteCodeLoading(siteCodeField, isLoading) {
    if (isLoading) {
        siteCodeField.disabled = true;
        if (siteCodeField.tagName.toLowerCase() === 'select') {
            siteCodeField.innerHTML = '<option value="">Loading site codes...</option>';
        } else {
            siteCodeField.value = 'Loading site codes...';
        }
        
        // Add loading animation
        siteCodeField.style.background = 'linear-gradient(90deg, #f8f9fa 0%, #e9ecef 50%, #f8f9fa 100%)';
        siteCodeField.style.backgroundSize = '200% 100%';
        siteCodeField.style.animation = 'loading 1.5s ease-in-out infinite';
    } else {
        siteCodeField.disabled = false;
        
        // Remove loading animation
        siteCodeField.style.background = '';
        siteCodeField.style.backgroundSize = '';
        siteCodeField.style.animation = '';
    }
}

// Setup ingestion username change tracking
function setupIngestionUsernameChangeHandling() {
    const ingestionUsernameField = document.querySelector('input[name="username"]');
    if (!ingestionUsernameField) {
        console.warn('⚠️ ADF: Ingestion username field not found for change handling');
        return;
    }
    
    let lastKnownValue = ingestionUsernameField.value;
    let isAutoPopulated = false;
    
    // Track when username is auto-populated
    const originalSetValue = function(value, isAuto = false) {
        ingestionUsernameField.value = value;
        lastKnownValue = value;
        isAutoPopulated = isAuto;
        
        if (isAuto) {
            // Add visual indicator for auto-populated value
            ingestionUsernameField.style.backgroundColor = '#e8f5e8';
            ingestionUsernameField.title = 'Auto-populated from VMS database selection';
        } else {
            ingestionUsernameField.style.backgroundColor = '';
            ingestionUsernameField.title = '';
        }
    };
    
    // Monitor for manual changes
    ingestionUsernameField.addEventListener('input', function(event) {
        const currentValue = event.target.value;
        
        if (currentValue !== lastKnownValue) {
            console.log('👤 ADF: Manual ingestion username change detected:', { 
                from: lastKnownValue, 
                to: currentValue,
                wasAutoPopulated: isAutoPopulated
            });
            
            // Show notification if this was an auto-populated value being changed
            if (isAutoPopulated) {
                showNotification('✏️ Ingestion username manually modified - will use custom value', 'info');
            }
            
            // Remove auto-populated styling
            event.target.style.backgroundColor = '';
            event.target.title = '';
            isAutoPopulated = false;
            lastKnownValue = currentValue;
        }
    });
    
    // Override the auto-population to use our tracking
    window.setADFIngestionUsernameValue = originalSetValue;
    
    console.log('✅ ADF: Ingestion username change handling setup complete');
}

// Setup global connection listener for ADF
function setupGlobalConnectionListener() {
    if (window.connectionHelper) {
        // Load existing connection if available
        const connectionStatus = window.connectionHelper.getConnectionStatus();
        if (connectionStatus.isConnected && connectionStatus.config) {
            displayConnectionStatus('Connected', `Using ${connectionStatus.config.region} environment`);
        }
        
        window.connectionHelper.addEventListener((eventType, data) => {
            switch (eventType) {
                case 'connection-success':
                    displayConnectionStatus('Connected', `Using ${data.config.region} environment`);
                    updateConnectionDisplay(data.config);
                    break;
                case 'connection-failed':
                case 'connection-error':
                    displayConnectionStatus('Disconnected', 'No active connection');
                    break;
                case 'connection-disconnected':
                    displayConnectionStatus('Disconnected', 'Connection ended');
                    break;
            }
        });
    }
}

// Display connection status in ADF page
function displayConnectionStatus(status, details = '') {
    // Add connection status display to ADF page
    let statusContainer = document.getElementById('adf-connection-status');
    if (!statusContainer) {
        statusContainer = document.createElement('div');
        statusContainer.id = 'adf-connection-status';
        statusContainer.className = 'connection-status-display';
        
        const configSection = document.querySelector('.config-section');
        if (configSection) {
            configSection.insertBefore(statusContainer, configSection.firstChild);
        }
    }
    
    statusContainer.innerHTML = `
        <div class="status-item">
            <span class="status-label">Snowflake Connection:</span>
            <span class="status-value ${status.toLowerCase()}">${status}</span>
        </div>
        ${details ? `<div class="status-item">
            <span class="status-label">Details:</span>
            <span class="status-value">${details}</span>
        </div>` : ''}
    `;
}

// Update connection display with config details
function updateConnectionDisplay(config) {
    // You can add more specific connection details for ADF here
    console.log('ADF using connection:', config);
}

// Load user data from localStorage
function loadUserData() {
    const userData = localStorage.getItem('currentUser');
    if (userData) {
        currentUser = JSON.parse(userData);
        updateUserDisplay();
    } else {
        // Redirect to login if no user data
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

// Handle pipeline selection change  
function handlePipelineChange() {
    const pipelineSelect = document.getElementById('pipelineName');
    const customGroup = document.getElementById('customPipelineGroup');
    
    if (pipelineSelect.value === 'custom-pipeline') {
        customGroup.style.display = 'block';
        document.getElementById('customPipelineName').required = true;
    } else {
        customGroup.style.display = 'none';
        document.getElementById('customPipelineName').required = false;
    }
}

// Validate individual field
function validateField(event) {
    const field = event.target;
    const value = field.value.trim();
    
    // Remove previous error styling
    field.style.borderColor = '#e9ecef';
    
    if (!value && field.required) {
        field.style.borderColor = '#dc3545';
        return false;
    }
    
    // Specific validations
    if (field.type === 'email' && value) {
        const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
        if (!emailRegex.test(value)) {
            field.style.borderColor = '#dc3545';
            return false;
        }
    }
    
    field.style.borderColor = '#28a745';
    return true;
}

// Toggle advanced options
function toggleAdvanced() {
    const advancedOptions = document.getElementById('advancedOptions');
    const toggleButton = document.querySelector('.toggle-advanced');
    
    isAdvancedVisible = !isAdvancedVisible;
    
    if (isAdvancedVisible) {
        advancedOptions.classList.add('show');
        toggleButton.classList.add('active');
    } else {
        advancedOptions.classList.remove('show');
        toggleButton.classList.remove('active');
    }
}

// Handle form submission
async function handleADFSubmit(event) {
    event.preventDefault();
    
    console.log('🚀 ADF: Starting pipeline execution...');
    
    try {
        // Show loading modal
        showModal('Executing ADF Pipeline...', 'Preparing pipeline configuration...');
        
        // Collect all form data
        const formData = collectADFFormData();
        
        // Validate required fields
        const validation = validateADFConfiguration(formData);
        if (!validation.isValid) {
            hideModal();
            showNotification(`❌ Validation Error: ${validation.message}`, 'error');
            return;
        }
        
        // Update progress
        updateLoadingProgress(25, 'Sending configuration to ADF...');
        
        // Call ADF trigger API
        const response = await fetch('http://localhost:8080/api/adf/trigger', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(formData)
        });
        
        console.log('🔍 ADF: API response status:', response.status);
        
        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(`HTTP error ${response.status}: ${errorText}`);
        }
        
        const result = await response.json();
        console.log('✅ ADF: API response:', result);
        
        // Update progress
        updateLoadingProgress(75, 'Pipeline execution initiated...');
        
        if (result.success) {
            // Update progress to complete
            updateLoadingProgress(100, 'Pipeline execution started successfully!');
            
            // Update status display
            updatePipelineStatus(result.data);
            
            // Show success notification
            setTimeout(() => {
                hideModal();
                showNotification(`✅ ADF Pipeline "${formData.pipelineName}" executed successfully! Run ID: ${result.data.runId}`, 'success');
                
                // Start status polling
                startStatusPolling(result.data.runId);
            }, 1000);
            
        } else {
            throw new Error(result.message || 'Pipeline execution failed');
        }
        
    } catch (error) {
        console.error('❌ ADF: Pipeline execution failed:', error);
        hideModal();
        showNotification(`❌ Pipeline execution failed: ${error.message}`, 'error');
    }
}

// Function to collect all form data
function collectADFFormData() {
    const formData = {
        // Basic Configuration
        region: document.getElementById('region')?.value || '',
        server: document.getElementById('server')?.value || '',
        database: document.getElementById('database')?.value || '',
        hostname: document.getElementById('hostname')?.value || '',
        warehouse: document.getElementById('warehouse')?.value || '',
        username: document.getElementById('username')?.value || '',
        
        // ARIA Configuration
        ariaUserName: document.getElementById('ariaUserName')?.value || '',
        ariaUserPassword: document.getElementById('ariaUserPassword')?.value || '',
        
        // Site Configuration
        siteCode: document.getElementById('siteCode')?.value || '',
        
        // Pipeline Configuration
        pipelineName: document.getElementById('pipelineName')?.value || '',
        customPipelineName: document.getElementById('customPipelineName')?.value || '',
        executionMode: document.getElementById('executionMode')?.value || 'immediate',
        
        // Advanced Options
        timeout: parseInt(document.getElementById('timeout')?.value) || 60,
        retryCount: parseInt(document.getElementById('retryCount')?.value) || 3,
        priority: document.getElementById('priority')?.value || 'normal',
        notifications: document.getElementById('notifications')?.value || '',
        
        // Timestamp
        requestTimestamp: new Date().toISOString()
    };
    
    // Handle custom pipeline name
    if (formData.pipelineName === 'custom-pipeline' && formData.customPipelineName) {
        formData.pipelineName = formData.customPipelineName;
    }
    
    console.log('📋 ADF: Collected form data:', formData);
    return formData;
}

// Function to validate ADF configuration
function validateADFConfiguration(formData) {
    const requiredFields = [
        { field: 'region', name: 'Region' },
        { field: 'server', name: 'Server' },
        { field: 'database', name: 'Database' },
        { field: 'hostname', name: 'Hostname' },
        { field: 'warehouse', name: 'Warehouse' },
        { field: 'username', name: 'Ingestion Username' },
        { field: 'ariaUserName', name: 'ARIA User Name' },
        { field: 'ariaUserPassword', name: 'ARIA User Password' },
        { field: 'siteCode', name: 'Site Code' },
        { field: 'pipelineName', name: 'Pipeline Name' }
    ];
    
    for (const { field, name } of requiredFields) {
        if (!formData[field] || formData[field].toString().trim() === '') {
            return {
                isValid: false,
                message: `${name} is required`
            };
        }
    }
    
    // Validate email format if provided
    if (formData.notifications && !isValidEmail(formData.notifications)) {
        return {
            isValid: false,
            message: 'Please enter a valid email address for notifications'
        };
    }
    
    return { isValid: true };
}

// Helper function to validate email
function isValidEmail(email) {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return emailRegex.test(email);
}

// Function to update loading progress
function updateLoadingProgress(percentage, message) {
    const progressFill = document.getElementById('progressFill');
    const loadingDescription = document.getElementById('loadingDescription');
    
    if (progressFill) {
        progressFill.style.width = percentage + '%';
    }
    if (loadingDescription) {
        loadingDescription.textContent = message;
    }
}

// Function to update pipeline status display
function updatePipelineStatus(data) {
    if (!data) return;
    
    const statusDisplay = document.getElementById('statusDisplay');
    if (statusDisplay) {
        statusDisplay.innerHTML = `
            <div class="status-item">
                <span class="status-label">Current Status:</span>
                <span class="status-value running">${data.status || 'TRIGGERED'}</span>
            </div>
            <div class="status-item">
                <span class="status-label">Run ID:</span>
                <span class="status-value">${data.runId || 'N/A'}</span>
            </div>
            <div class="status-item">
                <span class="status-label">Pipeline:</span>
                <span class="status-value">${data.pipelineName || 'N/A'}</span>
            </div>
            <div class="status-item">
                <span class="status-label">Region:</span>
                <span class="status-value">${data.region || 'N/A'}</span>
            </div>
            <div class="status-item">
                <span class="status-label">Tenant:</span>
                <span class="status-value">${data.tenantId || 'N/A'}</span>
            </div>
            <div class="status-item">
                <span class="status-label">Site Code:</span>
                <span class="status-value">${data.siteCode || 'N/A'}</span>
            </div>
            <div class="status-item">
                <span class="status-label">Triggered At:</span>
                <span class="status-value">${data.triggeredAt ? new Date(data.triggeredAt).toLocaleString() : 'Just now'}</span>
            </div>
        `;
    }
}

// Function to start status polling
function startStatusPolling(runId) {
    if (!runId) return;
    
    console.log('📊 ADF: Starting status polling for run ID:', runId);
    
    const pollInterval = setInterval(async () => {
        try {
            const response = await fetch(`http://localhost:8080/api/adf/status/${runId}`);
            if (response.ok) {
                const result = await response.json();
                if (result.success && result.data) {
                    updatePipelineStatusFromPolling(result.data);
                    
                    // Stop polling if pipeline completed
                    if (result.data.status === 'COMPLETED' || result.data.status === 'FAILED') {
                        clearInterval(pollInterval);
                        showNotification(`Pipeline ${result.data.status.toLowerCase()}`, 
                                       result.data.status === 'COMPLETED' ? 'success' : 'error');
                    }
                }
            }
        } catch (error) {
            console.warn('⚠️ ADF: Status polling error:', error.message);
        }
    }, 10000); // Poll every 10 seconds
    
    // Stop polling after 30 minutes
    setTimeout(() => {
        clearInterval(pollInterval);
        console.log('⏰ ADF: Status polling timeout reached');
    }, 30 * 60 * 1000);
}

// Function to update status from polling
function updatePipelineStatusFromPolling(data) {
    const statusElement = document.querySelector('.status-value.running');
    if (statusElement) {
        statusElement.textContent = data.status;
        statusElement.className = `status-value ${data.status.toLowerCase()}`;
    }
}

// Get form data (backwards compatibility)
function getFormData() {
    return collectADFFormData();
}

// Validate form (backwards compatibility)
function validateForm(data) {
    const validation = validateADFConfiguration(data);
    if (!validation.isValid) {
        showNotification(validation.message, 'error');
        return false;
    }
    return true;
}

// Populate form with data
function populateForm(data) {
    Object.keys(data).forEach(key => {
        const element = document.getElementById(key);
        if (element) {
            element.value = data[key];
        }
    });
    
    // If region is set, fetch databases for that region
    if (data.region) {
        const databaseField = document.getElementById('database');
        if (databaseField) {
            fetchDatabasesForRegion(data.region, databaseField).then(() => {
                // After databases are loaded, set the saved database value
                if (data.database) {
                    databaseField.value = data.database;
                }
            });
        }
    }
    
    // Trigger change events
    document.getElementById('pipelineName').dispatchEvent(new Event('change'));
}

// Update execution status
function updateExecutionStatus() {
    updateStatus('Current Status', 'Completed Successfully', 'success');
    updateStatus('Last Execution', 'Just now', 'ready');
    
    const pipelineName = document.getElementById('pipelineName').value;
    const displayName = pipelineName === 'custom-pipeline' 
        ? document.getElementById('customPipelineName').value 
        : pipelineName.replace('-', ' ').replace(/\b\w/g, l => l.toUpperCase());
        
    // Add to recent activity
    if (typeof addActivityToHistory === 'function') {
        addActivityToHistory('ADF Pipeline', displayName, 'success');
    }
}

// Update status display
function updateStatus(label, value, type = 'ready') {
    const statusItems = document.querySelectorAll('.status-item');
    statusItems.forEach(item => {
        const statusLabel = item.querySelector('.status-label');
        if (statusLabel && statusLabel.textContent === label + ':') {
            const statusValue = item.querySelector('.status-value');
            statusValue.textContent = value;
            statusValue.className = `status-value ${type}`;
        }
    });
}

// Modal functions
function showModal(title, description) {
    const modal = document.getElementById('loadingModal');
    const loadingText = document.getElementById('loadingText');
    const loadingDescription = document.getElementById('loadingDescription');
    const progressFill = document.getElementById('progressFill');
    
    loadingText.textContent = title;
    loadingDescription.textContent = description;
    progressFill.style.width = '0%';
    
    modal.classList.add('show');
}

function hideModal() {
    const modal = document.getElementById('loadingModal');
    modal.classList.remove('show');
}

// Notification function
function showNotification(message, type = 'success') {
    const notification = document.createElement('div');
    notification.className = `notification notification-${type}`;
    
    let bgColor, textColor, borderColor;
    
    switch(type) {
        case 'success':
            bgColor = '#d4edda';
            textColor = '#155724';
            borderColor = '#c3e6cb';
            break;
        case 'warning':
            bgColor = '#fff3cd';
            textColor = '#856404';
            borderColor = '#ffeaa7';
            break;
        case 'info':
            bgColor = '#d1ecf1';
            textColor = '#0c5460';
            borderColor = '#bee5eb';
            break;
        default: // error
            bgColor = '#f8d7da';
            textColor = '#721c24';
            borderColor = '#f5c6cb';
    }
    
    notification.style.cssText = `
        position: fixed;
        top: 20px;
        right: 20px;
        background: ${bgColor};
        color: ${textColor};
        padding: 16px 20px;
        border-radius: 8px;
        border: 1px solid ${borderColor};
        box-shadow: 0 4px 15px rgba(0, 0, 0, 0.1);
        z-index: 1001;
        animation: slideIn 0.3s ease;
        max-width: 400px;
        font-weight: 500;
    `;
    
    notification.textContent = message;
    
    // Add animation styles if not exists
    if (!document.querySelector('#notificationStyles')) {
        const style = document.createElement('style');
        style.id = 'notificationStyles';
        style.textContent = `
            @keyframes slideIn {
                from { transform: translateX(100%); opacity: 0; }
                to { transform: translateX(0); opacity: 1; }
            }
            @keyframes slideOut {
                from { transform: translateX(0); opacity: 1; }
                to { transform: translateX(100%); opacity: 0; }
            }
        `;
        document.head.appendChild(style);
    }
    
    document.body.appendChild(notification);
    
    // Remove after 4 seconds
    setTimeout(function() {
        notification.style.animation = 'slideOut 0.3s ease';
        setTimeout(function() {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
        }, 300);
    }, 4000);
}

// Add activity to dashboard history (if available)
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
    history = history.slice(0, 10); // Keep only last 10 items
    
    localStorage.setItem('activityHistory', JSON.stringify(history));
}

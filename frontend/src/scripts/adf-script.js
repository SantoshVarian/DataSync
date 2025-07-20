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
    
    // Add test VMS databases for demonstration (only in DEV environment)
    const region = getSelectedRegion();
    if (region === 'DEV') {
        console.log('✅ ADF: Adding VMS test databases for DEV environment');
        const testVMSDatabases = [
            'VMS_G8DMKQ_DB',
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
            console.log('➕ ADF: Adding VMS database:', dbName);
            const option = document.createElement('option');
            option.value = dbName;
            option.textContent = dbName;
            option.style.color = '#28a745'; // Green color for VMS databases
            databaseField.appendChild(option);
        });
        
        console.log('✅ ADF: VMS databases added successfully');
        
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
        
        // Show loading state in site code field
        setSiteCodeLoading(siteCodeField, true);
        showNotification('🔍 Fetching site codes...', 'info');
        
        // FOR TESTING: Add a mock response first
        console.log('🔍 ADF: Testing with mock data first...');
        
        // Mock data for testing
        const mockSiteCodes = ['SITE_' + tenantId + '_01', 'SITE_' + tenantId + '_02', 'SITE_' + tenantId + '_03'];
        
        // Test with mock data first
        if (false) { // Disable mock, use real backend now
            console.log('🧪 ADF: Using mock site codes for testing:', mockSiteCodes);
            setTimeout(() => {
                populateSiteCodeDropdown(siteCodeField, mockSiteCodes, tenantId);
                showNotification(`✅ [MOCK] Found ${mockSiteCodes.length} site code(s) for tenant: ${tenantId}`, 'success');
                setSiteCodeLoading(siteCodeField, false);
            }, 1000); // Simulate network delay
            return;
        }
        
        const response = await fetch('http://127.0.0.1:8080/api/adf/site-codes', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                tenantId: tenantId,
                query: `SELECT TENANTID FROM ACDP_CONFIG_DB.CNFG.TENANTINFO WHERE ENTERPRISETENANTID = '${tenantId.toLowerCase()}'`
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
        
        if (result.success && result.data && Array.isArray(result.data)) {
            populateSiteCodeDropdown(siteCodeField, result.data, tenantId);
            showNotification(`✅ Found ${result.data.length} site code(s) for tenant: ${tenantId}`, 'success');
        } else {
            throw new Error(result.message || 'No site codes found');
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

// Test database connection
async function testConnection() {
    const formData = getFormData();
    
    if (!validateConnectionFields(formData)) {
        return;
    }
    
    showModal('Testing Connection...', 'Validating database connection parameters');
    displayConnectionStatus('Testing', 'Attempting to connect...');
    
    try {
        // Use the connection helper to test connection
        const result = await window.connectionHelper.testConnection(formData);
        hideModal();
        
        if (result.success) {
            showNotification('Connection test successful!', 'success');
            displayConnectionStatus('Connected', `Successfully connected to ${formData.region} environment`);
        } else {
            showNotification(`Connection test failed: ${result.error}`, 'error');
            displayConnectionStatus('Failed', result.error);
        }
    } catch (error) {
        hideModal();
        console.error('Connection test error:', error);
        showNotification('Connection test failed: Unable to reach server', 'error');
        displayConnectionStatus('Error', 'Unable to reach server');
    }
}

// Save configuration as draft
function saveDraft() {
    const formData = getFormData();
    
    // Save to localStorage
    localStorage.setItem('adf_draft_config', JSON.stringify({
        ...formData,
        savedAt: new Date().toISOString()
    }));
    
    showNotification('Configuration saved as draft', 'success');
}

// Load saved draft
function loadDraft() {
    const draft = localStorage.getItem('adf_draft_config');
    if (draft) {
        const config = JSON.parse(draft);
        populateForm(config);
        showNotification('Draft configuration loaded', 'success');
    }
}

// Handle form submission
function handleADFSubmit(event) {
    event.preventDefault();
    
    const formData = getFormData();
    
    if (!validateForm(formData)) {
        return;
    }
    
    // Store configuration
    connectionConfig = formData;
    
    // Show execution modal
    showModal('Executing ADF Pipeline...', 'Initializing Azure Data Factory pipeline execution');
    
    // Simulate pipeline execution with progress
    simulateExecution();
}

// Get form data
function getFormData() {
    return {
        region: document.getElementById('region').value,
        server: document.getElementById('server').value,
        database: document.getElementById('database').value,
        hostname: document.getElementById('hostname').value,
        warehouse: document.getElementById('warehouse').value,
        username: document.getElementById('username').value,
        ariaUserName: document.getElementById('ariaUserName').value,
        ariaUserPassword: document.getElementById('ariaUserPassword').value,
        siteCode: document.getElementById('siteCode').value,
        pipelineName: document.getElementById('pipelineName').value,
        customPipelineName: document.getElementById('customPipelineName').value,
        executionMode: document.getElementById('executionMode').value,
        timeout: document.getElementById('timeout').value,
        retryCount: document.getElementById('retryCount').value,
        priority: document.getElementById('priority').value,
        notifications: document.getElementById('notifications').value
    };
}

// Validate form
function validateForm(data) {
    const requiredFields = ['server', 'database', 'hostname', 'username', 'pipelineName'];
    
    for (let field of requiredFields) {
        if (!data[field]) {
            showNotification(`Please fill in the ${field} field`, 'error');
            return false;
        }
    }
    
    if (data.pipelineName === 'custom-pipeline' && !data.customPipelineName) {
        showNotification('Please enter the custom pipeline name', 'error');
        return false;
    }
    
    return true;
}

// Validate connection fields only
function validateConnectionFields(data) {
    const requiredFields = ['region', 'server', 'database', 'hostname', 'warehouse', 'username', 'ariaUserName', 'ariaUserPassword', 'siteCode'];
    
    for (let field of requiredFields) {
        if (!data[field]) {
            let fieldName = field;
            switch(field) {
                case 'siteCode':
                    fieldName = 'site code';
                    break;
                case 'ariaUserName':
                    fieldName = 'ARIA user name';
                    break;
                case 'ariaUserPassword':
                    fieldName = 'ARIA user password';
                    break;
            }
            showNotification(`Please fill in the ${fieldName} field`, 'error');
            return false;
        }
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

// Simulate pipeline execution
function simulateExecution() {
    let progress = 0;
    const progressFill = document.getElementById('progressFill');
    const loadingText = document.getElementById('loadingText');
    const loadingDescription = document.getElementById('loadingDescription');
    
    const phases = [
        { text: 'Initializing Pipeline...', description: 'Setting up execution environment' },
        { text: 'Connecting to Data Sources...', description: 'Establishing database connections' },
        { text: 'Validating Data...', description: 'Running data quality checks' },
        { text: 'Processing Data...', description: 'Executing transformation logic' },
        { text: 'Loading Data...', description: 'Writing processed data to target' },
        { text: 'Finalizing...', description: 'Cleaning up and generating reports' }
    ];
    
    let currentPhase = 0;
    
    const interval = setInterval(function() {
        progress += Math.random() * 15 + 5;
        
        if (progress >= 100) {
            progress = 100;
            clearInterval(interval);
            
            setTimeout(function() {
                hideModal();
                showNotification('ADF Pipeline executed successfully!', 'success');
                updateExecutionStatus();
            }, 1000);
        }
        
        // Update phase
        const phaseProgress = Math.floor((progress / 100) * phases.length);
        if (phaseProgress > currentPhase && phaseProgress < phases.length) {
            currentPhase = phaseProgress;
            loadingText.textContent = phases[currentPhase].text;
            loadingDescription.textContent = phases[currentPhase].description;
        }
        
        progressFill.style.width = progress + '%';
    }, 800);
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

// Initialize page with any saved drafts
document.addEventListener('DOMContentLoaded', function() {
    // Check if there's a saved draft
    const draft = localStorage.getItem('adf_draft_config');
    if (draft) {
        const config = JSON.parse(draft);
        const savedTime = new Date(config.savedAt).toLocaleString();
        
        // Show option to load draft
        setTimeout(function() {
            if (confirm(`Found a saved draft from ${savedTime}. Would you like to load it?`)) {
                loadDraft();
            }
        }, 1000);
    }
});

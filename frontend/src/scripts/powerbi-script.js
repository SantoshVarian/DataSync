// Global Variables
let currentUser = {
    firstName: '',
    lastName: '',
    email: '',
    mobile: ''
};

let connectionConfig = {};
let isAdvancedVisible = false;
let selectedDataSource = '';

// Initialize page when loaded
document.addEventListener('DOMContentLoaded', function() {
    loadUserData();
    initializeEventListeners();
    setupGlobalConnectionListener();
});

// Setup global connection listener for PowerBI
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

// Display connection status in PowerBI page
function displayConnectionStatus(status, details = '') {
    // Add connection status display to PowerBI page
    let statusContainer = document.getElementById('powerbi-connection-status');
    if (!statusContainer) {
        statusContainer = document.createElement('div');
        statusContainer.id = 'powerbi-connection-status';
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
    // You can add more specific connection details for PowerBI here
    console.log('PowerBI using connection:', config);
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
    // Workspace and dataset change listeners
    document.getElementById('workspace').addEventListener('change', function() {
        const customGroup = document.getElementById('customWorkspaceGroup');
        if (this.value === 'custom-workspace') {
            customGroup.style.display = 'block';
            document.getElementById('customWorkspace').required = true;
        } else {
            customGroup.style.display = 'none';
            document.getElementById('customWorkspace').required = false;
        }
    });

    document.getElementById('dataset').addEventListener('change', function() {
        const customGroup = document.getElementById('customDatasetGroup');
        if (this.value === 'custom-dataset') {
            customGroup.style.display = 'block';
            document.getElementById('customDataset').required = true;
        } else {
            customGroup.style.display = 'none';
            document.getElementById('customDataset').required = false;
        }
    });

    // Form validation
    const requiredFields = document.querySelectorAll('[required]');
    requiredFields.forEach(field => {
        field.addEventListener('blur', validateField);
    });
}

// Select data source type
function selectDataSource(dataSource) {
    selectedDataSource = dataSource;
    
    // Update visual selection
    document.querySelectorAll('.datasource-option').forEach(option => {
        option.classList.remove('selected');
    });
    event.currentTarget.classList.add('selected');
    
    // Check the radio button
    document.getElementById(getDataSourceElementId(dataSource)).checked = true;
    
    // Show connection details
    const connectionDetails = document.getElementById('connectionDetails');
    connectionDetails.style.display = 'block';
    
    // Update field visibility based on data source
    updateFieldVisibility(dataSource);
}

// Get element ID for data source
function getDataSourceElementId(dataSource) {
    const mapping = {
        'sql-server': 'sqlServer',
        'snowflake': 'snowflake',
        'azure-sql': 'azureSQL',
        'synapse': 'synapse'
    };
    return mapping[dataSource];
}

// Update field visibility based on data source
function updateFieldVisibility(dataSource) {
    const warehouseField = document.querySelector('.warehouse-field');
    const roleField = document.querySelector('.role-field');
    
    if (dataSource === 'snowflake') {
        warehouseField.style.display = 'block';
        roleField.style.display = 'block';
        document.getElementById('warehouse').required = true;
    } else {
        warehouseField.style.display = 'none';
        roleField.style.display = 'none';
        document.getElementById('warehouse').required = false;
    }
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
function testConnection() {
    if (!selectedDataSource) {
        showNotification('Please select a data source type first', 'error');
        return;
    }
    
    const connectionData = getConnectionData();
    
    if (!validateConnectionData(connectionData)) {
        return;
    }
    
    showModal('Testing Connection...', `Testing ${selectedDataSource} database connection`);
    
    setTimeout(function() {
        hideModal();
        
        const isSuccess = Math.random() > 0.25;
        
        if (isSuccess) {
            showNotification('Connection test successful!', 'success');
            updateStatus('Connection Status', 'Connected', 'success');
        } else {
            showNotification('Connection test failed. Please check your credentials.', 'error');
            updateStatus('Connection Status', 'Failed', 'error');
        }
    }, 2000);
}

// Validate dataset configuration
function validateDataset() {
    const workspace = document.getElementById('workspace').value;
    const dataset = document.getElementById('dataset').value;
    
    if (!workspace || !dataset) {
        showNotification('Please select workspace and dataset first', 'error');
        return;
    }
    
    showModal('Validating Dataset...', 'Checking Power BI dataset configuration and permissions');
    
    setTimeout(function() {
        hideModal();
        
        const isValid = Math.random() > 0.2;
        
        if (isValid) {
            showNotification('Dataset validation successful!', 'success');
            updateStatus('Dataset Status', 'Valid', 'success');
        } else {
            showNotification('Dataset validation failed. Check permissions or dataset exists.', 'error');
            updateStatus('Dataset Status', 'Invalid', 'error');
        }
    }, 1500);
}

// Save configuration as draft
function saveDraft() {
    const formData = getFormData();
    
    localStorage.setItem('powerbi_draft_config', JSON.stringify({
        ...formData,
        savedAt: new Date().toISOString()
    }));
    
    showNotification('Configuration saved as draft', 'success');
}

// Handle form submission
function handlePowerBISubmit(event) {
    event.preventDefault();
    
    const formData = getFormData();
    
    if (!validateForm(formData)) {
        return;
    }
    
    connectionConfig = formData;
    
    showModal('Starting Dataset Refresh...', 'Initializing Power BI dataset refresh process');
    
    simulateRefreshExecution(formData);
}

// Get complete form data
function getFormData() {
    const selectedReports = Array.from(document.querySelectorAll('input[name="reports"]:checked'))
        .map(cb => cb.value);
    
    return {
        dataSource: selectedDataSource,
        server: document.getElementById('server').value,
        database: document.getElementById('database').value,
        schema: document.getElementById('schema').value,
        warehouse: document.getElementById('warehouse').value,
        username: document.getElementById('username').value,
        role: document.getElementById('role').value,
        workspace: document.getElementById('workspace').value,
        customWorkspace: document.getElementById('customWorkspace').value,
        dataset: document.getElementById('dataset').value,
        customDataset: document.getElementById('customDataset').value,
        refreshType: document.getElementById('refreshType').value,
        refreshFrequency: document.getElementById('refreshFrequency').value,
        selectedReports: selectedReports,
        maxRetries: document.getElementById('maxRetries').value,
        timeout: document.getElementById('timeout').value,
        priority: document.getElementById('priority').value,
        notificationEmail: document.getElementById('notificationEmail').value,
        enableNotifications: document.getElementById('enableNotifications').checked,
        allowConcurrent: document.getElementById('allowConcurrent').checked
    };
}

// Get connection data
function getConnectionData() {
    return {
        server: document.getElementById('server').value,
        database: document.getElementById('database').value,
        schema: document.getElementById('schema').value,
        warehouse: document.getElementById('warehouse').value,
        username: document.getElementById('username').value,
        role: document.getElementById('role').value
    };
}

// Validate form
function validateForm(data) {
    if (!selectedDataSource) {
        showNotification('Please select a data source type', 'error');
        return false;
    }
    
    const connectionRequired = ['server', 'database', 'schema', 'username'];
    for (let field of connectionRequired) {
        if (!data[field]) {
            showNotification(`Please fill in the ${field} field`, 'error');
            return false;
        }
    }
    
    if (selectedDataSource === 'snowflake' && !data.warehouse) {
        showNotification('Warehouse is required for Snowflake connections', 'error');
        return false;
    }
    
    if (!data.workspace) {
        showNotification('Please select a workspace', 'error');
        return false;
    }
    
    if (!data.dataset) {
        showNotification('Please select a dataset', 'error');
        return false;
    }
    
    if (data.workspace === 'custom-workspace' && !data.customWorkspace) {
        showNotification('Please enter the custom workspace name', 'error');
        return false;
    }
    
    if (data.dataset === 'custom-dataset' && !data.customDataset) {
        showNotification('Please enter the custom dataset name', 'error');
        return false;
    }
    
    return true;
}

// Validate connection data
function validateConnectionData(data) {
    const required = ['server', 'database', 'schema', 'username'];
    
    for (let field of required) {
        if (!data[field]) {
            showNotification(`Please fill in the ${field} field`, 'error');
            return false;
        }
    }
    
    return true;
}

// Simulate refresh execution
function simulateRefreshExecution(formData) {
    let progress = 0;
    let tablesRefreshed = 0;
    let reportsUpdated = 0;
    
    const totalTables = Math.floor(Math.random() * 15) + 10;
    const totalReports = formData.selectedReports.length || Math.floor(Math.random() * 5) + 3;
    
    const progressFill = document.getElementById('progressFill');
    const loadingText = document.getElementById('loadingText');
    const loadingDescription = document.getElementById('loadingDescription');
    const refreshStats = document.getElementById('refreshStats');
    const tablesElement = document.getElementById('tablesRefreshed');
    const reportsElement = document.getElementById('reportsUpdated');
    
    const refreshPhases = [
        { text: 'Connecting to Data Source...', description: 'Establishing connection to database' },
        { text: 'Refreshing Dataset Tables...', description: 'Updating data from source systems' },
        { text: 'Processing Calculations...', description: 'Recalculating measures and columns' },
        { text: 'Updating Reports...', description: 'Refreshing associated reports' },
        { text: 'Optimizing Performance...', description: 'Compressing and optimizing dataset' },
        { text: 'Publishing Changes...', description: 'Making updated data available' }
    ];
    
    let currentPhase = 0;
    
    const interval = setInterval(function() {
        const increment = Math.random() * 8 + 3;
        progress += increment;
        
        // Update counters
        const tableProgress = Math.floor((progress / 100) * totalTables);
        const reportProgress = Math.floor((progress / 100) * totalReports);
        
        tablesRefreshed = Math.min(tableProgress, totalTables);
        reportsUpdated = Math.min(reportProgress, totalReports);
        
        if (progress >= 100) {
            progress = 100;
            tablesRefreshed = totalTables;
            reportsUpdated = totalReports;
            clearInterval(interval);
            
            setTimeout(function() {
                hideModal();
                showNotification('Power BI dataset refresh completed successfully!', 'success');
                updateRefreshStatus(formData, tablesRefreshed, reportsUpdated);
            }, 1000);
        }
        
        // Update phase
        const phaseProgress = Math.floor((progress / 100) * refreshPhases.length);
        if (phaseProgress > currentPhase && phaseProgress < refreshPhases.length) {
            currentPhase = phaseProgress;
            loadingText.textContent = refreshPhases[currentPhase].text;
            loadingDescription.textContent = refreshPhases[currentPhase].description;
        }
        
        // Update UI
        progressFill.style.width = progress + '%';
        tablesElement.textContent = tablesRefreshed;
        reportsElement.textContent = reportsUpdated;
        
    }, 1200);
}

// Update refresh status after completion
function updateRefreshStatus(formData, tablesRefreshed, reportsUpdated) {
    updateStatus('Current Status', 'Refresh Completed', 'success');
    updateStatus('Last Refresh', 'Just now', 'ready');
    updateStatus('Success Rate', '100%', 'success');
    
    if (formData.refreshFrequency !== 'manual') {
        const nextRefresh = calculateNextRefresh(formData.refreshFrequency);
        updateStatus('Next Scheduled', nextRefresh, 'ready');
    }
    
    // Get display names
    const workspaceName = formData.workspace === 'custom-workspace' 
        ? formData.customWorkspace 
        : formData.workspace.replace('-', ' ').replace(/\b\w/g, l => l.toUpperCase());
        
    const datasetName = formData.dataset === 'custom-dataset' 
        ? formData.customDataset 
        : formData.dataset.replace('-', ' ').replace(/\b\w/g, l => l.toUpperCase());
    
    // Add to activity history
    addActivityToHistory('Power BI Refresh', `${datasetName} - ${tablesRefreshed} tables, ${reportsUpdated} reports`, 'success');
}

// Calculate next refresh time
function calculateNextRefresh(frequency) {
    const now = new Date();
    let next = new Date(now);
    
    switch (frequency) {
        case 'hourly':
            next.setHours(next.getHours() + 1);
            break;
        case 'daily':
            next.setDate(next.getDate() + 1);
            break;
        case 'weekly':
            next.setDate(next.getDate() + 7);
            break;
        case 'monthly':
            next.setMonth(next.getMonth() + 1);
            break;
        default:
            return 'N/A';
    }
    
    return next.toLocaleString();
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
    
    const bgColor = type === 'success' ? '#d4edda' : type === 'warning' ? '#fff3cd' : '#f8d7da';
    const textColor = type === 'success' ? '#155724' : type === 'warning' ? '#856404' : '#721c24';
    const borderColor = type === 'success' ? '#c3e6cb' : type === 'warning' ? '#ffeaa7' : '#f5c6cb';
    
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
    document.body.appendChild(notification);
    
    setTimeout(function() {
        notification.style.animation = 'slideOut 0.3s ease';
        setTimeout(function() {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
        }, 300);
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

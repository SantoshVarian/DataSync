// Global Variables
let currentUser = {
    firstName: '',
    lastName: '',
    email: '',
    mobile: ''
};

// Job History Management
let jobHistory = [
    {
        id: 'job_001',
        name: 'DAILY_SALES_ETL',
        description: 'Daily sales data processing',
        type: 'DV-ETL',
        status: 'Completed',
        triggeredBy: {
            name: 'John Doe',
            email: 'john.doe@company.com',
            initials: 'JD'
        },
        startTime: '2025-07-14T10:30:00',
        duration: '2h 15m',
        endTime: '2025-07-14T12:45:00'
    },
    {
        id: 'job_002',
        name: 'CUSTOMER_DATA_SYNC',
        description: 'Customer data synchronization',
        type: 'ADF',
        status: 'Running',
        triggeredBy: {
            name: 'Alice Smith',
            email: 'alice.smith@company.com',
            initials: 'AS'
        },
        startTime: '2025-07-14T12:45:00',
        duration: '1h 22m',
        endTime: null
    },
    {
        id: 'job_003',
        name: 'POWERBI_SALES_REFRESH',
        description: 'Power BI sales dashboard refresh',
        type: 'Power BI',
        status: 'Failed',
        triggeredBy: {
            name: 'Mike Brown',
            email: 'mike.brown@company.com',
            initials: 'MB'
        },
        startTime: '2025-07-14T09:15:00',
        duration: '45m',
        endTime: '2025-07-14T10:00:00'
    },
    {
        id: 'job_004',
        name: 'INVENTORY_ETL_PIPELINE',
        description: 'Inventory data ETL processing',
        type: 'DV-ETL',
        status: 'Warning',
        triggeredBy: {
            name: 'Sarah Johnson',
            email: 'sarah.johnson@company.com',
            initials: 'SJ'
        },
        startTime: '2025-07-13T23:20:00',
        duration: '3h 5m',
        endTime: '2025-07-14T02:25:00'
    }
];

// Initialize dashboard when page loads
document.addEventListener('DOMContentLoaded', function() {
    loadUserData();
    initializeEventListeners();
    refreshJobHistory();
    updateJobStats();
    enhanceUserExperience();
});

// Load user data from localStorage or URL parameters
function loadUserData() {
    // Try to get user data from localStorage (set during login)
    const userData = localStorage.getItem('currentUser');
    if (userData) {
        currentUser = JSON.parse(userData);
    } else {
        // Fallback to URL parameters or default values
        const urlParams = new URLSearchParams(window.location.search);
        currentUser = {
            firstName: urlParams.get('firstName') || 'John',
            lastName: urlParams.get('lastName') || 'Doe',
            email: urlParams.get('email') || 'john.doe@company.com',
            mobile: urlParams.get('mobile') || '1234567890'
        };
    }
    
    updateUserDisplay();
}

// Update user information in the header
function updateUserDisplay() {
    const userInitials = document.getElementById('userInitials');
    const userName = document.getElementById('headerUserName');
    const userEmail = document.getElementById('userEmail');
    
    // Generate initials
    const initials = (currentUser.firstName.charAt(0) + currentUser.lastName.charAt(0)).toUpperCase();
    
    // Update display elements
    userInitials.textContent = initials;
    userName.textContent = `${currentUser.firstName} ${currentUser.lastName}`;
    userEmail.textContent = currentUser.email;
}

// Initialize event listeners
function initializeEventListeners() {
    // Close dropdown when clicking outside
    document.addEventListener('click', function(event) {
        const userMenu = document.querySelector('.user-menu');
        const dropdown = document.getElementById('userDropdown');
        
        if (!userMenu.contains(event.target)) {
            dropdown.classList.remove('show');
        }
    });
}

// Toggle user dropdown menu
function toggleUserMenu() {
    const dropdown = document.getElementById('userDropdown');
    dropdown.classList.toggle('show');
}

// User menu functions
function showProfile() {
    alert(`User Profile:\n\nName: ${currentUser.firstName} ${currentUser.lastName}\nEmail: ${currentUser.email}\nMobile: ${currentUser.mobile}`);
    toggleUserMenu();
}

function showSettings() {
    alert('Settings page will be implemented in the next version.');
    toggleUserMenu();
}

function logout() {
    if (confirm('Are you sure you want to logout?')) {
        // Clear user data
        localStorage.removeItem('currentUser');
        
        // Show logout message
        showModal('Logging out...', 'Please wait while we securely log you out');
        
        // Redirect to login page after 2 seconds
        setTimeout(function() {
            window.location.href = '../components/LoginPage.HTML';
        }, 2000);
    }
    toggleUserMenu();
}

// Operation trigger functions
function triggerADF() {
    // Add to job history
    addJobToHistory('ADF_PIPELINE_' + Date.now(), 'ADF', 'Azure Data Factory pipeline execution');
    
    // Redirect to ADF configuration page
    window.location.href = 'adf-page.html';
}

function triggerDVETL() {
    // Add to job history
    addJobToHistory('DV_ETL_' + Date.now(), 'DV-ETL', 'Data Vault ETL process execution');
    
    // Redirect to DV-ETL configuration page
    window.location.href = 'dv-etl-page.html';
}

function triggerPowerBI() {
    // Add to job history
    addJobToHistory('POWERBI_REFRESH_' + Date.now(), 'Power BI', 'Power BI dataset refresh');
    
    // Redirect to Power BI configuration page
    window.location.href = 'powerbi-page.html';
}

// Modal functions
function showModal(title, description) {
    const modal = document.getElementById('loadingModal');
    const loadingText = document.getElementById('loadingText');
    const loadingDescription = document.getElementById('loadingDescription');
    
    loadingText.textContent = title;
    loadingDescription.textContent = description;
    modal.classList.add('show');
}

function hideModal() {
    const modal = document.getElementById('loadingModal');
    modal.classList.remove('show');
}

// Notification function
function showSuccessNotification(message) {
    // Create notification element
    const notification = document.createElement('div');
    notification.className = 'success-notification';
    notification.innerHTML = `
        <div class="notification-content">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <polyline points="20,6 9,17 4,12"></polyline>
            </svg>
            <span>${message}</span>
        </div>
    `;
    
    // Add styles
    notification.style.cssText = `
        position: fixed;
        top: 20px;
        right: 20px;
        background: #d4edda;
        color: #155724;
        padding: 16px 20px;
        border-radius: 8px;
        border: 1px solid #c3e6cb;
        box-shadow: 0 4px 15px rgba(0, 0, 0, 0.1);
        z-index: 1001;
        animation: slideIn 0.3s ease;
    `;
    
    // Add animation styles to document
    if (!document.querySelector('#notificationStyles')) {
        const style = document.createElement('style');
        style.id = 'notificationStyles';
        style.textContent = `
            @keyframes slideIn {
                from {
                    transform: translateX(100%);
                    opacity: 0;
                }
                to {
                    transform: translateX(0);
                    opacity: 1;
                }
            }
            
            @keyframes slideOut {
                from {
                    transform: translateX(0);
                    opacity: 1;
                }
                to {
                    transform: translateX(100%);
                    opacity: 0;
                }
            }
            
            .notification-content {
                display: flex;
                align-items: center;
                gap: 10px;
            }
            
            .success-notification {
                font-weight: 500;
            }
        `;
        document.head.appendChild(style);
    }
    
    // Add to document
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

// Add activity item to recent activity
function addActivityItem(operation, status, message) {
    const activityList = document.querySelector('.activity-list');
    const activityItem = document.createElement('div');
    activityItem.className = 'activity-item';
    
    const iconSvg = status === 'success' 
        ? '<polyline points="20,6 9,17 4,12"></polyline>'
        : '<path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path><line x1="12" y1="9" x2="12" y2="13"></line><line x1="12" y1="17" x2="12.01" y2="17"></line>';
    
    activityItem.innerHTML = `
        <div class="activity-icon ${status}">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                ${iconSvg}
            </svg>
        </div>
        <div class="activity-content">
            <p><strong>${operation}</strong> ${message}</p>
            <span class="activity-time">Just now</span>
        </div>
    `;
    
    // Add to top of list
    activityList.insertBefore(activityItem, activityList.firstChild);
    
    // Keep only last 5 items
    while (activityList.children.length > 5) {
        activityList.removeChild(activityList.lastChild);
    }
}

// Utility function to set user data (called from login page)
function setUserData(userData) {
    currentUser = userData;
    localStorage.setItem('currentUser', JSON.stringify(userData));
    updateUserDisplay();
}

// Refresh job history display
function refreshJobHistory() {
    const tbody = document.getElementById('jobHistoryBody');
    if (!tbody) return;
    
    // Clear existing content
    tbody.innerHTML = '';
    
    // Add each job to the table
    jobHistory.forEach(job => {
        const row = createJobRow(job);
        tbody.appendChild(row);
    });
    
    showNotification('Job history refreshed', 'success');
}

// Create a job row element
function createJobRow(job) {
    const row = document.createElement('tr');
    row.className = 'job-row';
    row.setAttribute('data-job-id', job.id);
    
    const startDate = new Date(job.startTime);
    const formattedDate = startDate.toLocaleDateString('en-US', { 
        year: 'numeric', 
        month: 'long', 
        day: 'numeric' 
    });
    const formattedTime = startDate.toLocaleTimeString('en-US', { 
        hour: 'numeric', 
        minute: '2-digit',
        hour12: true 
    });
    
    row.innerHTML = `
        <td>
            <div class="job-name-cell">
                <span class="job-name">${job.name}</span>
                <span class="job-description">${job.description}</span>
            </div>
        </td>
        <td>
            <span class="job-type ${job.type.toLowerCase().replace(' ', '').replace('-', '')}">${job.type}</span>
        </td>
        <td>
            <span class="job-status ${job.status.toLowerCase()}">
                ${getStatusIcon(job.status)}
                ${job.status}
            </span>
        </td>
        <td>
            <div class="user-info-cell">
                <div class="user-avatar-small">
                    <span>${job.triggeredBy.initials}</span>
                </div>
                <div class="user-details-small">
                    <span class="user-name-small">${job.triggeredBy.name}</span>
                    <span class="user-email-small">${job.triggeredBy.email}</span>
                </div>
            </div>
        </td>
        <td>
            <div class="time-cell">
                <span class="time-primary">${formattedDate}</span>
                <span class="time-secondary">${formattedTime}</span>
            </div>
        </td>
        <td>
            <span class="duration ${job.status.toLowerCase()}">${job.duration}</span>
        </td>
        <td>
            <div class="job-actions">
                <button class="action-btn" onclick="viewJobDetails('${job.id}')" title="View Details">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path>
                        <circle cx="12" cy="12" r="3"></circle>
                    </svg>
                </button>
                ${job.status === 'Running' ? 
                    `<button class="action-btn" onclick="stopJob('${job.id}')" title="Stop Job">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <rect x="6" y="6" width="12" height="12"></rect>
                        </svg>
                    </button>` :
                    `<button class="action-btn" onclick="rerunJob('${job.id}')" title="Rerun Job">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                            <polyline points="23,4 23,10 17,10"></polyline>
                            <path d="M20.49 9A9 9 0 0 0 5.64 5.64L1 10"></path>
                        </svg>
                    </button>`
                }
            </div>
        </td>
    `;
    
    return row;
}

// Get status icon SVG
function getStatusIcon(status) {
    const icons = {
        'Completed': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <polyline points="20,6 9,17 4,12"></polyline>
                      </svg>`,
        'Running': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <circle cx="12" cy="12" r="10"></circle>
                      <line x1="12" y1="8" x2="12" y2="12"></line>
                      <line x1="12" y1="16" x2="12.01" y2="16"></line>
                    </svg>`,
        'Failed': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                     <circle cx="12" cy="12" r="10"></circle>
                     <line x1="15" y1="9" x2="9" y2="15"></line>
                     <line x1="9" y1="9" x2="15" y2="15"></line>
                   </svg>`,
        'Warning': `<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
                      <line x1="12" y1="9" x2="12" y2="13"></line>
                      <line x1="12" y1="17" x2="12.01" y2="17"></line>
                    </svg>`
    };
    
    return icons[status] || '';
}

// View job details
function viewJobDetails(jobId) {
    const job = jobHistory.find(j => j.id === jobId);
    if (!job) return;
    
    // Create a detailed modal or navigate to details page
    alert(`Job Details:\n\nName: ${job.name}\nType: ${job.type}\nStatus: ${job.status}\nTriggered by: ${job.triggeredBy.name}\nStart Time: ${new Date(job.startTime).toLocaleString()}\nDuration: ${job.duration}`);
}

// Rerun a job
function rerunJob(jobId) {
    const job = jobHistory.find(j => j.id === jobId);
    if (!job) return;
    
    if (confirm(`Are you sure you want to rerun "${job.name}"?`)) {
        // Create a new job entry
        const newJob = {
            ...job,
            id: 'job_' + Date.now(),
            status: 'Running',
            startTime: new Date().toISOString(),
            duration: '0m',
            endTime: null,
            triggeredBy: getCurrentUser()
        };
        
        jobHistory.unshift(newJob);
        refreshJobHistory();
        updateJobStats();
        showNotification(`Job "${job.name}" has been restarted`, 'success');
        
        // Simulate job completion after a random time
        setTimeout(() => {
            newJob.status = Math.random() > 0.2 ? 'Completed' : 'Failed';
            newJob.duration = Math.floor(Math.random() * 180 + 30) + 'm';
            newJob.endTime = new Date().toISOString();
            refreshJobHistory();
            updateJobStats();
        }, Math.random() * 5000 + 2000);
    }
}

// Stop a running job
function stopJob(jobId) {
    const job = jobHistory.find(j => j.id === jobId);
    if (!job) return;
    
    if (confirm(`Are you sure you want to stop "${job.name}"?`)) {
        job.status = 'Failed';
        job.endTime = new Date().toISOString();
        refreshJobHistory();
        updateJobStats();
        showNotification(`Job "${job.name}" has been stopped`, 'warning');
    }
}

// View all jobs (navigate to full history page)
function viewAllJobs() {
    // In a real application, this would navigate to a dedicated jobs page
    showNotification('Navigating to full job history...', 'info');
}

// Update job statistics
function updateJobStats() {
    const today = new Date().toDateString();
    const todayJobs = jobHistory.filter(job => 
        new Date(job.startTime).toDateString() === today
    );
    
    const successful = todayJobs.filter(job => job.status === 'Completed').length;
    const running = todayJobs.filter(job => job.status === 'Running').length;
    const failed = todayJobs.filter(job => job.status === 'Failed').length;
    const total = todayJobs.length;
    
    // Update DOM elements if they exist
    const successElement = document.getElementById('successfulJobs');
    const runningElement = document.getElementById('runningJobs');
    const failedElement = document.getElementById('failedJobs');
    const totalElement = document.getElementById('totalJobs');
    
    if (successElement) successElement.textContent = successful;
    if (runningElement) runningElement.textContent = running;
    if (failedElement) failedElement.textContent = failed;
    if (totalElement) totalElement.textContent = total;
}

// Get current user info
function getCurrentUser() {
    return {
        name: currentUser ? `${currentUser.firstName} ${currentUser.lastName}` : 'John Doe',
        email: currentUser ? currentUser.email : 'john.doe@company.com',
        initials: currentUser ? 
            (currentUser.firstName.charAt(0) + currentUser.lastName.charAt(0)).toUpperCase() : 
            'JD'
    };
}

// Add a new job to history (called when jobs are triggered)
function addJobToHistory(jobName, jobType, description) {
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
    
    jobHistory.unshift(newJob);
    refreshJobHistory();
    updateJobStats();
    
    return newJob.id;
}

// Enhanced notification system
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

// Initialize sample activity data
function initializeSampleActivity() {
    const sampleActivities = [
        { operation: 'ADF Pipeline', status: 'success', message: 'completed successfully', time: '2 hours ago' },
        { operation: 'Power BI Dataset', status: 'success', message: 'refreshed successfully', time: '4 hours ago' },
        { operation: 'DV-ETL Process', status: 'warning', message: 'completed with warnings', time: '6 hours ago' }
    ];
    
    // These are already in the HTML, but this function could be used to load dynamic data
}

// Auto-refresh functionality
function startAutoRefresh() {
    // Refresh job history every 30 seconds
    setInterval(() => {
        // Simulate job status updates
        updateRunningJobs();
        refreshJobHistory();
        updateJobStats();
    }, 30000);
}

// Simulate job status updates for running jobs
function updateRunningJobs() {
    jobHistory.forEach(job => {
        if (job.status === 'Running') {
            // Randomly complete some running jobs
            if (Math.random() < 0.1) { // 10% chance per refresh
                job.status = Math.random() > 0.2 ? 'Completed' : 'Failed';
                job.endTime = new Date().toISOString();
                
                // Calculate actual duration
                const startTime = new Date(job.startTime);
                const endTime = new Date(job.endTime);
                const durationMs = endTime - startTime;
                const durationMinutes = Math.floor(durationMs / (1000 * 60));
                const hours = Math.floor(durationMinutes / 60);
                const minutes = durationMinutes % 60;
                
                if (hours > 0) {
                    job.duration = `${hours}h ${minutes}m`;
                } else {
                    job.duration = `${minutes}m`;
                }
                
                // Show notification
                showNotification(`Job "${job.name}" ${job.status.toLowerCase()}`, 
                    job.status === 'Completed' ? 'success' : 'error');
            } else {
                // Update running duration
                const startTime = new Date(job.startTime);
                const now = new Date();
                const durationMs = now - startTime;
                const durationMinutes = Math.floor(durationMs / (1000 * 60));
                const hours = Math.floor(durationMinutes / 60);
                const minutes = durationMinutes % 60;
                
                if (hours > 0) {
                    job.duration = `${hours}h ${minutes}m`;
                } else {
                    job.duration = `${minutes}m`;
                }
            }
        }
    });
}

// Initialize auto-refresh when page loads
window.addEventListener('load', () => {
    startAutoRefresh();
});

// Add keyboard shortcuts
document.addEventListener('keydown', (e) => {
    // Ctrl+R to refresh job history
    if (e.ctrlKey && e.key === 'r') {
        e.preventDefault();
        refreshJobHistory();
        showNotification('Job history refreshed manually', 'info');
    }
    
    // Escape to close any open modals or dropdowns
    if (e.key === 'Escape') {
        const dropdown = document.getElementById('userDropdown');
        if (dropdown) dropdown.classList.remove('show');
        hideModal();
    }
});

// Enhanced user experience improvements
function enhanceUserExperience() {
    // Add tooltips to action buttons
    const actionButtons = document.querySelectorAll('.action-btn');
    actionButtons.forEach(btn => {
        btn.addEventListener('mouseenter', function() {
            this.style.transform = 'scale(1.1)';
        });
        
        btn.addEventListener('mouseleave', function() {
            this.style.transform = 'scale(1)';
        });
    });
    
    // Add hover effects to job rows
    const jobRows = document.querySelectorAll('.job-row');
    jobRows.forEach(row => {
        row.addEventListener('mouseenter', function() {
            this.style.backgroundColor = '#f8f9fa';
        });
        
        row.addEventListener('mouseleave', function() {
            this.style.backgroundColor = '';
        });
    });
}

// Call enhancement function when DOM is ready
document.addEventListener('DOMContentLoaded', function() {
    enhanceUserExperience();
});

// Export functions for global use
window.dashboardFunctions = {
    refreshJobHistory,
    viewJobDetails,
    rerunJob,
    stopJob,
    viewAllJobs,
    updateJobStats,
    addJobToHistory,
    getCurrentUser,
    setUserData
};

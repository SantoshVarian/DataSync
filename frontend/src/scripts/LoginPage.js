// Global Variables
let isLoginMode = true; // Track current form mode

// Main Functions
function toggleFormMode() {
    isLoginMode = !isLoginMode;
    
    const formTitle = document.getElementById('formTitle');
    const formSubtitle = document.getElementById('formSubtitle');
    const modeIndicator = document.getElementById('modeIndicator');
    const submitButton = document.getElementById('submitButton');
    const toggleText = document.getElementById('toggleText');
    const toggleLink = document.getElementById('toggleLink');
    const passwordGroup = document.getElementById('passwordGroup');
    const confirmPasswordGroup = document.getElementById('confirmPasswordGroup');
    const confirmPasswordInput = document.getElementById('confirmPassword');
    
    if (isLoginMode) {
        // Switch to login mode
        formTitle.textContent = 'Welcome Back';
        formSubtitle.textContent = 'Please enter your details to sign in';
        modeIndicator.textContent = 'Existing User Login';
        submitButton.textContent = 'Login';
        toggleText.innerHTML = 'Don\'t have an account? <a href="#" class="toggle-link" onclick="toggleFormMode()">Create New Account</a>';
        
        // Show password, hide confirm password
        passwordGroup.classList.remove('hidden');
        confirmPasswordGroup.classList.add('hidden');
        confirmPasswordInput.required = false;
    } else {
        // Switch to signup mode
        formTitle.textContent = 'Create Account';
        formSubtitle.textContent = 'Please fill in your details to create a new account';
        modeIndicator.textContent = 'New User Registration';
        submitButton.textContent = 'Create Account';
        toggleText.innerHTML = 'Already have an account? <a href="#" class="toggle-link" onclick="toggleFormMode()">Sign In</a>';
        
        // Show both password fields
        passwordGroup.classList.remove('hidden');
        confirmPasswordGroup.classList.remove('hidden');
        confirmPasswordInput.required = true;
    }
    
    // Clear form and reset validation
    clearFormAndResetValidation();
}

function handleFormSubmit(event) {
    event.preventDefault();
    
    // Get form data
    const formData = getFormData();
    
    // Validate form data
    if (!validateFormData(formData)) {
        return;
    }
    
    // Handle success based on mode
    if (isLoginMode) {
        handleLoginSuccess(formData);
    } else {
        handleSignupSuccess(formData);
    }
}

// Helper Functions
function getFormData() {
    return {
        firstName: document.getElementById('firstName').value,
        lastName: document.getElementById('lastName').value,
        email: document.getElementById('email').value,
        mobile: document.getElementById('mobile').value,
        password: document.getElementById('password').value,
        confirmPassword: document.getElementById('confirmPassword').value
    };
}

function validateFormData(data) {
    // Basic validation
    if (!data.firstName || !data.lastName || !data.email || !data.mobile || !data.password) {
        alert('Please fill in all required fields');
        return false;
    }
    
    // Email validation
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(data.email)) {
        alert('Please enter a valid email address');
        return false;
    }
    
    // Mobile number validation (10 digits)
    const mobileRegex = /^[0-9]{10}$/;
    if (!mobileRegex.test(data.mobile)) {
        alert('Please enter a valid 10-digit mobile number');
        return false;
    }

    // Password validation
    if (data.password.length < 6) {
        alert('Password must be at least 6 characters long');
        return false;
    }
    
    // Additional validation for signup mode
    if (!isLoginMode) {
        if (!data.confirmPassword) {
            alert('Please confirm your password');
            return false;
        }
        
        if (data.password !== data.confirmPassword) {
            alert('Passwords do not match');
            return false;
        }
    }
    
    return true;
}

function handleLoginSuccess(data) {
    // Store user data for dashboard
    localStorage.setItem('currentUser', JSON.stringify({
        firstName: data.firstName,
        lastName: data.lastName,
        email: data.email,
        mobile: data.mobile
    }));
    
    alert(`Welcome back ${data.firstName} ${data.lastName}!\n\nRedirecting to dashboard...`);
    console.log('Login Data:', {
        mode: 'login',
        firstName: data.firstName,
        lastName: data.lastName,
        email: data.email,
        mobile: data.mobile
    });
    
    // Redirect to dashboard after a short delay
    setTimeout(function() {
        window.location.href = '../pages/dashboard.html';
    }, 1500);
}

function handleSignupSuccess(data) {
    alert(`Account created successfully!\n\nWelcome ${data.firstName} ${data.lastName}!\n\nYour account details:\nEmail: ${data.email}\nMobile: ${data.mobile}`);
    console.log('Signup Data:', {
        mode: 'signup',
        firstName: data.firstName,
        lastName: data.lastName,
        email: data.email,
        mobile: data.mobile
    });
    
    // Switch to login mode after successful signup
    toggleFormMode();
    alert('You can now login with your new account!');
}

function clearFormAndResetValidation() {
    // Clear form
    document.getElementById('loginForm').reset();
    
    // Reset border colors
    const inputs = document.querySelectorAll('input');
    inputs.forEach(input => {
        input.style.borderColor = '#e1e5e9';
    });
}

// Input Formatting and Validation Event Listeners
function setupEventListeners() {
    // Mobile number formatting
    document.getElementById('mobile').addEventListener('input', function(e) {
        // Remove non-digits
        let value = e.target.value.replace(/\D/g, '');
        // Limit to 10 digits
        if (value.length > 10) {
            value = value.slice(0, 10);
        }
        e.target.value = value;
    });
    
    // Email validation feedback
    document.getElementById('email').addEventListener('blur', function(e) {
        const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
        if (e.target.value && !emailRegex.test(e.target.value)) {
            e.target.style.borderColor = '#e74c3c';
        } else {
            e.target.style.borderColor = '#e1e5e9';
        }
    });

    // Password strength indicator
    document.getElementById('password').addEventListener('input', function(e) {
        const password = e.target.value;
        if (password.length > 0 && password.length < 6) {
            e.target.style.borderColor = '#e74c3c';
        } else if (password.length >= 6) {
            e.target.style.borderColor = '#27ae60';
        } else {
            e.target.style.borderColor = '#e1e5e9';
        }
    });

    // Confirm password validation
    document.getElementById('confirmPassword').addEventListener('input', function(e) {
        const password = document.getElementById('password').value;
        const confirmPassword = e.target.value;
        
        if (confirmPassword.length > 0) {
            if (password === confirmPassword) {
                e.target.style.borderColor = '#27ae60';
            } else {
                e.target.style.borderColor = '#e74c3c';
            }
        } else {
            e.target.style.borderColor = '#e1e5e9';
        }
    });
}

// Initialize event listeners when DOM is loaded
document.addEventListener('DOMContentLoaded', function() {
    setupEventListeners();
});

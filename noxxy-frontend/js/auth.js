// Authentication JavaScript for Noxxy Frontend
const API_BASE_URL = 'http://localhost:8081/api';

// DOM Elements
const loginForm = document.getElementById('loginForm');
const registerForm = document.getElementById('registerForm');
const showRegisterLink = document.getElementById('showRegister');
const showLoginLink = document.getElementById('showLogin');

// Alert Modal Elements
const alertModal = document.getElementById('alertModal');
const alertTitle = document.getElementById('alertTitle');
const alertMessage = document.getElementById('alertMessage');
const alertIcon = document.getElementById('alertIcon');
const alertCloseBtn = document.getElementById('alertCloseBtn');

// State
let isLoading = false;

// Initialize GSAP Animations
document.addEventListener('DOMContentLoaded', () => {
    // Animate container entrance
    gsap.from('.auth-container', {
        duration: 1,
        y: 50,
        opacity: 0,
        ease: 'power3.out'
    });

    // Animate floating circles
    gsap.to('.circle-1', {
        y: '20px',
        duration: 4,
        repeat: -1,
        yoyo: true,
        ease: 'sine.inOut'
    });
    gsap.to('.circle-2', {
        y: '-30px',
        duration: 5,
        repeat: -1,
        yoyo: true,
        ease: 'sine.inOut',
        delay: 1
    });

    // Check for existing token
    if (localStorage.getItem('token')) {
        window.location.href = 'dashboard.html';
    }
});

// Form Switching Animations
showRegisterLink.addEventListener('click', (e) => {
    e.preventDefault();
    switchForm(loginForm, registerForm);
});

showLoginLink.addEventListener('click', (e) => {
    e.preventDefault();
    switchForm(registerForm, loginForm);
});

function switchForm(hideForm, showForm) {
    gsap.to(hideForm, {
        opacity: 0,
        x: -20,
        duration: 0.3,
        onComplete: () => {
            hideForm.classList.add('hidden');
            hideForm.classList.remove('active');

            showForm.classList.remove('hidden');
            showForm.classList.add('active');

            gsap.fromTo(showForm,
                { opacity: 0, x: 20 },
                { opacity: 1, x: 0, duration: 0.4, ease: 'power2.out' }
            );
        }
    });
}

// Custom Alert Function
function showAlert(title, message, type = 'info') {
    alertTitle.textContent = title;
    alertMessage.textContent = message;

    // Set icon based on type
    alertIcon.className = 'alert-icon ' + type;
    alertIcon.innerHTML = type === 'success' ? '✓' : type === 'error' ? '✕' : '!';

    alertModal.classList.add('active');

    // Animate modal entrance
    gsap.fromTo('.modal',
        { scale: 0.8, opacity: 0 },
        { scale: 1, opacity: 1, duration: 0.3, ease: 'back.out(1.7)' }
    );
}

alertCloseBtn.addEventListener('click', () => {
    gsap.to('.modal', {
        scale: 0.8,
        opacity: 0,
        duration: 0.2,
        onComplete: () => {
            alertModal.classList.remove('active');
        }
    });
});

// Helper to toggle loading state
function toggleLoading(form, loading) {
    isLoading = loading;
    const btn = form.querySelector('.btn-primary');
    const spinner = btn.querySelector('.loading-spinner');
    const text = btn.querySelector('.btn-text');

    if (loading) {
        btn.disabled = true;
        spinner.classList.remove('hidden');
        text.style.opacity = '0.7';
    } else {
        btn.disabled = false;
        spinner.classList.add('hidden');
        text.style.opacity = '1';
    }
}

// Login Handler
loginForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    if (isLoading) return;

    const username = document.getElementById('loginUsername').value.trim();
    const password = document.getElementById('loginPassword').value;

    if (!username || !password) {
        showAlert('Missing Information', 'Please fill in all fields', 'warning');
        return;
    }

    try {
        toggleLoading(loginForm, true);

        const response = await fetch(`${API_BASE_URL}/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || 'Login failed');
        }

        // Store token
        localStorage.setItem('token', data.accessToken);
        localStorage.setItem('username', username);

        showAlert('Welcome Back!', 'Login successful. Redirecting to dashboard...', 'success');

        setTimeout(() => {
            window.location.href = 'dashboard.html';
        }, 1500);

    } catch (error) {
        console.error('Login error:', error);
        showAlert('Login Failed', error.message || 'Please check your credentials and try again.', 'error');
    } finally {
        toggleLoading(loginForm, false);
    }
});

// Register Handler
registerForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    if (isLoading) return;

    const username = document.getElementById('registerUsername').value.trim();
    const email = document.getElementById('registerEmail').value.trim();
    const password = document.getElementById('registerPassword').value;

    if (!username || !email || !password) {
        showAlert('Missing Information', 'Please fill in all fields', 'warning');
        return;
    }

    if (password.length < 6) {
        showAlert('Weak Password', 'Password must be at least 6 characters long', 'warning');
        return;
    }

    try {
        toggleLoading(registerForm, true);

        const response = await fetch(`${API_BASE_URL}/auth/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, email, password })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || 'Registration failed');
        }

        localStorage.setItem('token', data.accessToken);
        localStorage.setItem('username', username);

        showAlert('Account Created', 'Welcome to Noxxy! Redirecting...', 'success');

        setTimeout(() => {
            window.location.href = 'dashboard.html';
        }, 1500);

    } catch (error) {
        console.error('Registration error:', error);
        showAlert('Registration Failed', error.message || 'Could not create account. Please try again.', 'error');
    } finally {
        toggleLoading(registerForm, false);
    }
});

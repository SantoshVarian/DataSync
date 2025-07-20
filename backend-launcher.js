const express = require('express');
const cors = require('cors');
const { spawn, exec } = require('child_process');
const path = require('path');
const http = require('http');

const app = express();
const PORT = 3001;

app.use(cors());
app.use(express.json());

let backendProcess = null;

// Check if backend is running
async function isBackendRunning() {
    return new Promise((resolve) => {
        const req = http.get('http://localhost:8080/api/health', (res) => {
            resolve(res.statusCode === 200);
        });
        
        req.on('error', () => {
            resolve(false);
        });
        
        req.setTimeout(3000, () => {
            req.destroy();
            resolve(false);
        });
    });
}

// Start backend endpoint
app.post('/start-backend', async (req, res) => {
    console.log('🔍 Received backend start request...');
    
    try {
        // Check if already running
        if (await isBackendRunning()) {
            console.log('✅ Backend is already running');
            return res.json({ success: true, message: 'Backend is already running' });
        }
        
        console.log('🚀 Starting backend...');
        
        // Change to backend directory
        const backendDir = path.join(__dirname, 'backend');
        
        // Kill any existing Java processes
        exec('taskkill /F /IM java.exe', { windowsHide: true }, (error) => {
            // Ignore errors - process might not exist
        });
        
        // Wait a moment for processes to terminate
        await new Promise(resolve => setTimeout(resolve, 2000));
        
        // Start the backend process
        const startCommand = path.join(backendDir, 'mvn-ssl-fix.bat');
        const args = ['spring-boot:run', '-Dspring.profiles.active=dev'];
        
        backendProcess = spawn('cmd', ['/c', startCommand, ...args], {
            cwd: backendDir,
            detached: false,
            stdio: 'pipe',
            windowsHide: true
        });
        
        if (backendProcess) {
            console.log('⚡ Backend process started with PID:', backendProcess.pid);
            
            // Wait for backend to be ready (up to 60 seconds)
            let attempts = 0;
            const maxAttempts = 30;
            
            const checkReady = async () => {
                if (attempts >= maxAttempts) {
                    return res.status(500).json({ 
                        success: false, 
                        message: 'Backend startup timeout' 
                    });
                }
                
                attempts++;
                
                if (await isBackendRunning()) {
                    console.log('✅ Backend is ready!');
                    return res.json({ 
                        success: true, 
                        message: 'Backend started successfully',
                        pid: backendProcess.pid
                    });
                }
                
                console.log(`⏳ Waiting for backend... attempt ${attempts}/${maxAttempts}`);
                setTimeout(checkReady, 2000);
            };
            
            // Start checking
            setTimeout(checkReady, 5000); // Wait 5 seconds before first check
            
        } else {
            throw new Error('Failed to start backend process');
        }
        
    } catch (error) {
        console.error('❌ Failed to start backend:', error);
        res.status(500).json({ 
            success: false, 
            message: `Failed to start backend: ${error.message}` 
        });
    }
});

// Stop backend endpoint
app.post('/stop-backend', (req, res) => {
    console.log('🛑 Received backend stop request...');
    
    try {
        if (backendProcess) {
            backendProcess.kill('SIGTERM');
            backendProcess = null;
        }
        
        // Also kill any Java processes
        exec('taskkill /F /IM java.exe', { windowsHide: true }, (error) => {
            // Ignore errors
        });
        
        res.json({ success: true, message: 'Backend stop signal sent' });
    } catch (error) {
        console.error('❌ Failed to stop backend:', error);
        res.status(500).json({ 
            success: false, 
            message: `Failed to stop backend: ${error.message}` 
        });
    }
});

// Backend status endpoint
app.get('/backend-status', async (req, res) => {
    const isRunning = await isBackendRunning();
    res.json({ 
        success: true, 
        isRunning: isRunning,
        pid: backendProcess ? backendProcess.pid : null
    });
});

// Health check endpoint
app.get('/health', (req, res) => {
    res.json({ success: true, message: 'Launcher service is running' });
});

app.listen(PORT, () => {
    console.log(`🚀 DataSyncerX Backend Launcher running on http://localhost:${PORT}`);
    console.log('Available endpoints:');
    console.log('  POST /start-backend - Start the backend');
    console.log('  POST /stop-backend - Stop the backend');
    console.log('  GET  /backend-status - Check backend status');
    console.log('  GET  /health - Launcher health check');
});

// Handle process termination
process.on('SIGTERM', () => {
    console.log('🛑 Shutting down launcher...');
    if (backendProcess) {
        backendProcess.kill('SIGTERM');
    }
    process.exit(0);
});

process.on('SIGINT', () => {
    console.log('🛑 Shutting down launcher...');
    if (backendProcess) {
        backendProcess.kill('SIGTERM');
    }
    process.exit(0);
});

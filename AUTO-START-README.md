# DataSyncerX Auto-Start Setup

This document explains how to set up automatic backend startup when accessing the DataSyncerX frontend.

## 🚀 Quick Start Options

### Option 1: Automatic Start (Recommended)
1. **Start the launcher service:**
   ```bash
   cd DataSyncerX
   node backend-launcher.js
   ```

2. **Access any frontend page:**
   - The backend will automatically start when you open any page
   - Frontend pages will show notifications about backend status

### Option 2: Manual Start Scripts
1. **Use the provided batch files:**
   - `start-all-services.bat` - Starts launcher and opens frontend
   - `start-backend-only.bat` - Starts only the backend

### Option 3: VS Code Tasks (Existing Method)
1. **Use VS Code Command Palette:**
   - `Ctrl+Shift+P` → "Tasks: Run Task"
   - Select "Maven: Compile and Run Spring Boot"

## 🔧 How Auto-Start Works

### Backend Launcher Service
- **Port:** 3001
- **Purpose:** Manages backend lifecycle
- **Endpoints:**
  - `GET /health` - Check launcher status
  - `POST /start-backend` - Start backend
  - `POST /stop-backend` - Stop backend
  - `GET /backend-status` - Check backend status

### Frontend Auto-Start Logic
1. **Health Check:** Frontend checks if backend is running (`localhost:8080/api/health`)
2. **Launcher Check:** If backend is down, try launcher service (`localhost:3001`)
3. **Auto-Start:** Use launcher to start backend automatically
4. **Fallback:** If launcher unavailable, show manual start instructions

### Notification System
- ✅ **Success:** Backend running and ready
- 🚀 **Info:** Starting backend, please wait
- ⚠️ **Warning:** Trying alternative methods
- ❌ **Error:** Manual intervention required

## 📁 File Structure

```
DataSyncerX/
├── backend-launcher.js           # Node.js launcher service
├── launcher-package.json         # Launcher dependencies
├── start-all-services.bat        # Complete setup script
├── start-backend-only.bat        # Backend-only start script
├── backend/
│   ├── auto-start-backend.ps1    # PowerShell auto-start script
│   └── mvn-ssl-fix.bat           # Maven SSL fix script
└── frontend/src/pages/
    ├── dv-etl-page.html          # Enhanced with auto-start
    ├── adf-page.html             # Enhanced with auto-start
    └── dashboard.html            # Standard page
```

## 🛠️ Setup Instructions

### Prerequisites
- Node.js installed
- Java and Maven configured
- VS Code with workspace open

### Installation
1. **Install launcher dependencies:**
   ```bash
   cd DataSyncerX
   npm install express cors
   ```

2. **Make scripts executable:**
   ```bash
   # Windows
   # No additional steps needed - .bat files are executable

   # Optional: Enable PowerShell script execution
   Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser
   ```

### Configuration
- **Backend Port:** 8080 (configurable in application.properties)
- **Launcher Port:** 3001 (configurable in backend-launcher.js)
- **Frontend Port:** 5500 (Live Server default)

## 🔍 Troubleshooting

### Backend Won't Start
1. **Check Java installation:** `java -version`
2. **Check Maven installation:** `mvn -version`
3. **Check port availability:** `netstat -an | findstr :8080`
4. **View launcher logs:** Check terminal running `backend-launcher.js`

### Launcher Service Issues
1. **Check Node.js:** `node -version`
2. **Install dependencies:** `npm install express cors`
3. **Check port availability:** `netstat -an | findstr :3001`

### Frontend Auto-Start Not Working
1. **Check browser console:** Look for error messages
2. **Check network requests:** Verify calls to localhost:3001 and localhost:8080
3. **Try manual start:** Use VS Code tasks as fallback

## 🎯 Usage Examples

### Starting Everything
```bash
# Terminal 1: Start launcher
cd DataSyncerX
node backend-launcher.js

# Terminal 2: Start frontend (if not using Live Server)
cd frontend
# Use Live Server extension or serve files via HTTP server
```

### Using Auto-Start in Development
1. Open VS Code workspace
2. Start launcher service in terminal
3. Access any frontend page - backend starts automatically
4. Develop and test with automatic backend management

### Production Deployment
- Use proper process managers (PM2, Windows Service, etc.)
- Configure environment-specific ports and URLs
- Set up health monitoring and automatic restarts

## 📊 Status Indicators

### Frontend Notifications
- **Green:** ✅ Backend running and ready
- **Blue:** 🚀 Backend starting, please wait
- **Yellow:** ⚠️ Trying alternative methods
- **Red:** ❌ Manual start required

### Health Check URLs
- **Backend Health:** http://localhost:8080/api/health
- **Launcher Health:** http://localhost:3001/health
- **Backend Status:** http://localhost:3001/backend-status

## 🔐 Security Considerations

- Launcher service runs on localhost only
- No authentication required for local development
- Production deployments should add proper security
- CORS configured for local origins only

## 🚀 Advanced Features

### Auto-Restart on Crash
The launcher service monitors the backend process and can be enhanced to restart on failures.

### Multiple Environment Support
Configure launcher to start different backend profiles (dev, qa, stg) based on parameters.

### Integration with Build Tools
Enhance to trigger builds before starting the backend for the latest code changes.

## 📞 Support

For issues or questions:
1. Check VS Code terminal for error messages
2. Verify all prerequisites are installed
3. Try manual start methods as fallback
4. Check this README for troubleshooting steps

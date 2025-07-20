# DataSyncerX - Data Operations Hub

A comprehensive web application for managing data operations including ETL processes, Azure Data Factory (ADF) pipelines, Power BI dataset refreshes, and Snowflake job management.

![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)
![Status](https://img.shields.io/badge/status-active-success.svg)

## 🚀 Features

### Core Functionality
- **User Authentication** - Secure login/registration system
- **Dashboard** - Centralized view of all data operations
- **Job History** - Track all triggered jobs with user attribution
- **Real-time Monitoring** - Live updates of job status and progress

### Data Operations
- **ETL Process Management** - Snowflake job triggering with 6-task workflow
- **Azure Data Factory** - ADF pipeline configuration and execution
- **Power BI Integration** - Dataset refresh and management
- **Task Management** - Suspend/resume individual or bulk tasks

### User Experience
- **Responsive Design** - Works on desktop and mobile devices
- **Real-time Updates** - Auto-refresh functionality
- **Intuitive Navigation** - User-friendly interface
- **Notifications** - Success/error notifications for all operations

## 📁 Project Structure

```
DataSyncerX/
├── frontend/                 # Frontend application
│   ├── src/
│   │   ├── components/       # Reusable components
│   │   │   └── LoginPage.HTML
│   │   ├── pages/           # Main application pages
│   │   │   ├── dashboard.html
│   │   │   ├── adf-page.html
│   │   │   ├── dv-etl-page.html
│   │   │   └── powerbi-page.html
│   │   ├── scripts/         # JavaScript files
│   │   │   ├── dashboard-script.js
│   │   │   ├── LoginPage.js
│   │   │   ├── adf-script.js
│   │   │   ├── dv-etl-script.js
│   │   │   └── powerbi-script.js
│   │   └── styles/          # CSS stylesheets
│   │       ├── dashboard-styles.css
│   │       ├── loginPage.css
│   │       └── operation-styles.css
│   ├── package.json
│   └── start-frontend.bat
├── backend/                  # Backend API
│   ├── src/
│   │   ├── routes/          # API routes
│   │   │   ├── authRoutes.js
│   │   │   ├── userRoutes.js
│   │   │   └── jobHistoryRoutes.js
│   │   ├── models/          # Data models
│   │   └── config/          # Configuration files
│   ├── server.js           # Main server file
│   ├── package.json
│   ├── .env               # Environment variables
│   └── start-backend.bat
├── docs/                   # Documentation
├── tests/                  # Test files
├── scripts/               # Utility scripts
├── package.json          # Root package.json
├── start-project.bat     # Main startup script
└── README.md
```

## 🛠️ Installation & Setup

### Prerequisites
- **Node.js** (v14 or higher) - [Download here](https://nodejs.org/)
- **npm** (comes with Node.js)
- **Web Browser** (Chrome, Firefox, Edge, Safari)

### Quick Start

1. **Clone/Download the project**
   ```bash
   # If using git
   git clone <repository-url>
   cd DataSyncerX
   ```

2. **Run the startup script**
   ```bash
   # Windows
   start-project.bat
   
   # Or manually install dependencies
   npm run install:all
   ```

3. **Start the application**
   - Option 1: Use the startup script (recommended)
   - Option 2: Start services individually

### Manual Setup

#### Backend Setup
```bash
cd backend
npm install
npm start
```

#### Frontend Setup
```bash
cd frontend
npm install
npm start
```

## 🚀 Usage

### Starting the Application

#### Option 1: Using Startup Script (Recommended)
1. Double-click `start-project.bat`
2. Choose option 1 for full application
3. Services will start automatically

#### Option 2: Manual Start
1. Start backend: `cd backend && npm start`
2. Start frontend: `cd frontend && npm start`
3. Open browser to `http://localhost:3001`

### Application Flow

1. **Login/Register**
   - Access via `http://localhost:3001/`
   - Use demo credentials: `admin@company.com` / `admin123`
   - Or create a new account

2. **Dashboard**
   - View job history with user attribution
   - Monitor running jobs
   - Access operation modules

3. **ETL Operations**
   - Configure Snowflake connection
   - Trigger jobs with 6-task workflow
   - Monitor and control individual tasks

4. **ADF & Power BI**
   - Configure data sources
   - Trigger pipelines/refreshes
   - Monitor execution status

## 🔧 Configuration

### Environment Variables (backend/.env)
```env
PORT=3001
NODE_ENV=development
API_BASE_URL=http://localhost:3001/api
FRONTEND_URL=http://localhost:3000
```

### Default Users
```javascript
// For testing purposes
{
  email: 'admin@company.com',
  password: 'admin123',
  name: 'Admin User'
}
```

## 📊 API Endpoints

### Authentication
- `POST /api/auth/login` - User login
- `POST /api/auth/register` - User registration
- `GET /api/auth/validate` - Token validation

### Job Management
- `GET /api/job-history` - Get all jobs
- `POST /api/job-history` - Create new job
- `PUT /api/job-history/:id` - Update job status
- `DELETE /api/job-history/:id` - Delete job

### User Management
- `GET /api/users/profile/:id` - Get user profile
- `PUT /api/users/profile/:id` - Update profile

### Health Check
- `GET /api/health` - System health status

## 🏗️ Architecture

### Frontend
- **Technology**: Vanilla HTML, CSS, JavaScript
- **Architecture**: Component-based with modular scripts
- **Communication**: REST API calls to backend
- **State Management**: localStorage for user sessions

### Backend
- **Technology**: Node.js with Express
- **Architecture**: RESTful API with route-based organization
- **Data Storage**: In-memory (development), expandable to databases
- **Middleware**: CORS, Helmet, Morgan for logging

## 🧪 Testing

### Manual Testing
1. Login functionality
2. Navigation between pages
3. Job triggering and monitoring
4. Task management (suspend/resume)
5. User profile management

### Automated Testing (Future)
```bash
npm test          # Run all tests
npm run test:frontend  # Frontend tests
npm run test:backend   # Backend tests
```

## 🚨 Troubleshooting

### Common Issues

1. **Port already in use**
   - Change PORT in backend/.env
   - Kill existing processes on ports 3000/3001

2. **Node.js not found**
   - Install Node.js from nodejs.org
   - Add to system PATH

3. **Permissions issues**
   - Run as administrator
   - Check file permissions

4. **Browser errors**
   - Check browser console for JavaScript errors
   - Ensure all files are properly served

### Error Messages

#### "Cannot find module"
```bash
cd backend
npm install
```

#### "Port 3001 is already in use"
```bash
# Kill process on port 3001
netstat -ano | findstr :3001
taskkill /PID <process-id> /F
```

#### "CORS policy error"
- Backend CORS is configured for localhost
- Check if backend is running

## 🔮 Future Enhancements

### Planned Features
- [ ] Database integration (MySQL/PostgreSQL)
- [ ] JWT authentication
- [ ] Real-time WebSocket updates
- [ ] Advanced job scheduling
- [ ] Email notifications
- [ ] User role management
- [ ] Audit logging
- [ ] API documentation (Swagger)
- [ ] Docker containerization
- [ ] Unit and integration tests

### Technical Improvements
- [ ] TypeScript migration
- [ ] React/Vue.js frontend
- [ ] Database ORM (Sequelize/Prisma)
- [ ] CI/CD pipeline
- [ ] Load balancing
- [ ] Caching layer
- [ ] Monitoring and alerting

## 🤝 Contributing

### Development Workflow
1. Fork the repository
2. Create feature branch
3. Make changes
4. Test thoroughly
5. Submit pull request

### Code Standards
- Use consistent indentation (2 spaces)
- Add comments for complex logic
- Follow REST API conventions
- Maintain existing file structure

## 📝 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 📧 Support

For support, please contact:
- Email: support@datasyncer-x.com
- Documentation: [Project Wiki]
- Issues: [GitHub Issues]

---

**Built with ❤️ for data professionals**

*DataSyncerX - Streamlining data operations since 2025*

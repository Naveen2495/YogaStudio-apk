import React, { useState, useEffect, Suspense } from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import Sidebar from './components/Sidebar';
import Topbar from './components/Topbar';
import MobileBottomNav from './components/MobileBottomNav';
import ErrorBoundary from './components/ErrorBoundary';
import { getLocalStorage, initializeFirebaseCache } from './lib/storageSync';

const Dashboard = React.lazy(() => import('./pages/Dashboard'));
const MemberDashboard = React.lazy(() => import('./pages/MemberDashboard'));
const Attendance = React.lazy(() => import('./pages/Attendance'));
const Membership = React.lazy(() => import('./pages/Membership'));
const Packages = React.lazy(() => import('./pages/Packages'));
const Classes = React.lazy(() => import('./pages/Classes'));
const ClassScheduling = React.lazy(() => import('./pages/ClassScheduling'));
const Login = React.lazy(() => import('./pages/Login'));
const Settings = React.lazy(() => import('./pages/Settings'));
const Leads = React.lazy(() => import('./pages/Leads'));
const BookFreeTrial = React.lazy(() => import('./pages/BookFreeTrial'));

const ProtectedRoute = ({ children, allowedRoles }: { children: React.ReactNode, allowedRoles?: string[] }) => {
  const [isAuthenticated, setIsAuthenticated] = React.useState<boolean | null>(null);
  const [userRole, setUserRole] = React.useState<string>('');

  React.useEffect(() => {
    const checkAuth = () => {
      try {
        const userStr = getLocalStorage('samyuktha_user', null);
        if (!userStr) {
          setIsAuthenticated(false);
          return;
        }

        const user = typeof userStr === 'string' ? JSON.parse(userStr) : userStr;
        if (!user.role) {
          setIsAuthenticated(false);
          return;
        }
        
        setUserRole(user.role);
        setIsAuthenticated(true);
      } catch {
        console.error('Auth check failed');
        setIsAuthenticated(false);
      }
    };

    checkAuth();
    window.addEventListener('storage', checkAuth);
    
    const handlePopState = () => {
      checkAuth();
    };
    
    window.addEventListener('popstate', handlePopState);
    
    return () => {
      window.removeEventListener('storage', checkAuth);
      window.removeEventListener('popstate', handlePopState);
    };
  }, []);

  if (isAuthenticated === null) {
    return (
      <div className="loading-container">
        <div className="spinner"></div>
        <p>Loading...</p>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && !allowedRoles.includes(userRole)) {
    return <Navigate to="/" replace />;
  }

  return <>{children}</>;
};

const AppLayout = ({ children, isCollapsed, setCollapsed }: { children: React.ReactNode, isCollapsed: boolean, setCollapsed: (val: boolean) => void }) => {
  const [userRole, setUserRole] = React.useState('');
  
  React.useEffect(() => {
    try {
      const userData = getLocalStorage('samyuktha_user', {});
      const u = typeof userData === 'string' ? JSON.parse(userData) : userData;
      setUserRole(u.role || '');
    } catch {
      // Ignore errors
    }
  }, []);

  return (
    <div className={`app-container ${isCollapsed ? 'sidebar-collapsed' : ''} ${userRole === 'member' ? 'member-mode' : ''}`}>
      {userRole !== 'member' && <Sidebar isCollapsed={isCollapsed} setCollapsed={setCollapsed} />}
      <main className="main-content" style={{marginLeft: userRole === 'member' ? 0 : undefined}}>
        <Topbar />
        {children}
      </main>
      <MobileBottomNav />
    </div>
  );
};

const DynamicDashboardRoute = () => {
  const [role, setRole] = React.useState<string | null>(null);

  React.useEffect(() => {
    const checkAuth = () => {
      try {
        const userData = getLocalStorage('samyuktha_user', {});
        const u = typeof userData === 'string' ? JSON.parse(userData) : userData;
        setRole(u.role || '');
      } catch {
        setRole('');
      }
    };

    checkAuth();
    window.addEventListener('storage', checkAuth);
    
    // Add popstate listener for back/forward navigation
    const handlePopState = () => {
      checkAuth();
    };
    
    window.addEventListener('popstate', handlePopState);
    
    return () => {
      window.removeEventListener('storage', checkAuth);
      window.removeEventListener('popstate', handlePopState);
    };
  }, []);

  if (role === null) {
    return <div className="loading-container">Loading...</div>;
  }

  if (role === 'member') return <MemberDashboard />;
  if (role === 'manager') return <Navigate to="/attendance" replace />;
  if (role === 'admin') return <Dashboard />;
  
  return <Navigate to="/login" replace />;
};

const App: React.FC = () => {
  const [isSidebarCollapsed, setIsSidebarCollapsed] = useState(false);

  useEffect(() => {
    const initFirebaseCache = async () => {
      try {
        await initializeFirebaseCache();
      } catch (error) {
        console.error('Failed to initialize Firebase cache:', error);
      }
    };

    void initFirebaseCache();
  }, []);

  return (
    <Router>
      <Suspense fallback={<div className="loading-container">Loading...</div>}>
        <ErrorBoundary>
        <Routes>
          <Route path="/login" element={<Login />} />
          {/* Public booking form — no auth required */}
          <Route path="/book-trial" element={<Suspense fallback={<div className="loading-container">Loading...</div>}><BookFreeTrial /></Suspense>} />
          {/* Redirect legacy protected link to the public trial page */}
          <Route path="/book-free-trial" element={<Navigate to="/book-trial" replace />} />
          
          <Route path="/" element={<ProtectedRoute><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><DynamicDashboardRoute /></AppLayout></ProtectedRoute>} />
          
          {/* Member Dashboard Route */}
          <Route path="/member-dashboard" element={<ProtectedRoute allowedRoles={['member']}><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><MemberDashboard /></AppLayout></ProtectedRoute>} />
          
          {/* Manager & Admin Routes */}
          <Route path="/attendance" element={<ProtectedRoute allowedRoles={['admin', 'manager']}><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><Attendance /></AppLayout></ProtectedRoute>} />
          <Route path="/membership" element={<ProtectedRoute allowedRoles={['admin', 'manager']}><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><Membership /></AppLayout></ProtectedRoute>} />
          <Route path="/leads" element={<ProtectedRoute allowedRoles={['admin', 'manager']}><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><Leads /></AppLayout></ProtectedRoute>} />
          
          {/* Strictly Admin Only */}
          <Route path="/class-scheduling" element={<ProtectedRoute allowedRoles={['admin']}><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><ClassScheduling /></AppLayout></ProtectedRoute>} />
          <Route path="/classes" element={<ProtectedRoute allowedRoles={['admin']}><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><Classes /></AppLayout></ProtectedRoute>} />
          <Route path="/packages" element={<ProtectedRoute allowedRoles={['admin']}><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><Packages /></AppLayout></ProtectedRoute>} />
          <Route path="/settings" element={<ProtectedRoute allowedRoles={['admin']}><AppLayout isCollapsed={isSidebarCollapsed} setCollapsed={setIsSidebarCollapsed}><Settings /></AppLayout></ProtectedRoute>} />
        </Routes>
        </ErrorBoundary>
      </Suspense>
    </Router>
  );
};

export default App;

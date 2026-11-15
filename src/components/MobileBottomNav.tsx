import React, { useState, useEffect } from 'react';
import { NavLink, useLocation, useNavigate } from 'react-router-dom';
import { 
  LayoutDashboard, CalendarCheck, Users, ClipboardList, BookOpen, 
  Menu, X, Package, Calendar, Settings, Shield, ChevronRight, 
  LogOut, KeyRound
} from 'lucide-react';
import ChangePasswordModal from './ChangePasswordModal';
import { getLocalStorage, removeLocalStorage } from '../lib/storageSync';
import './MobileBottomNav.css';

const MobileBottomNav: React.FC = () => {
  const location = useLocation();
  const navigate = useNavigate();
  const [user, setUser] = useState<{id?: string, name?: string, email?: string, role?: string, mobile?: string} | null>(null);
  const [userRole, setUserRole] = useState<string>('manager');
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [isPasswordModalOpen, setIsPasswordModalOpen] = useState(false);
  const [studioSettings, setStudioSettings] = useState(() => {
    const saved = getLocalStorage('samyuktha_settings', null);
    return saved ? (typeof saved === 'string' ? JSON.parse(saved) : saved) : { centerName: 'Samyuktha Yoga', logo: '' };
  });

  useEffect(() => {
    const checkAuthAndSettings = () => {
      try {
        const userStr = getLocalStorage('samyuktha_user', null);
        if (userStr) {
          const u = typeof userStr === 'string' ? JSON.parse(userStr) : userStr;
          if (u?.role) setUserRole(u.role);
          setUser(u);
        }
        const saved = getLocalStorage('samyuktha_settings', null);
        if (saved) setStudioSettings(typeof saved === 'string' ? JSON.parse(saved) : saved);
      } catch {
        // ignore
      }
    };

    checkAuthAndSettings();
    window.addEventListener('storage', checkAuthAndSettings);
    return () => window.removeEventListener('storage', checkAuthAndSettings);
  }, []);

  // Close menu when route changes
  useEffect(() => {
    setIsMenuOpen(false);
  }, [location.pathname]);

  const handleLogout = () => {
    removeLocalStorage('samyuktha_user');
    navigate('/login');
  };

  const getDisplayName = () => {
    if (!user) return 'Guest';
    if (user.name) return user.name;
    if (user.email) return user.email.split('@')[0];
    return 'User';
  };

  if (userRole === 'member') return null;

  return (
    <>
      <nav className="mobile-bottom-nav">
        {userRole === 'admin' && (
          <NavLink to="/" className={({ isActive }) => `mobile-nav-item ${isActive ? 'active' : ''}`}>
            <LayoutDashboard size={20} />
            <span>Dashboard</span>
          </NavLink>
        )}
        <NavLink to="/attendance" className={({ isActive }) => `mobile-nav-item ${isActive ? 'active' : ''}`}>
          <CalendarCheck size={20} />
          <span>Attendance</span>
        </NavLink>
        <NavLink to="/membership" className={({ isActive }) => `mobile-nav-item ${isActive ? 'active' : ''}`}>
          <Users size={20} />
          <span>Members</span>
        </NavLink>
        <NavLink to="/leads" className={({ isActive }) => `mobile-nav-item ${isActive ? 'active' : ''}`}>
          <ClipboardList size={20} />
          <span>Trials</span>
        </NavLink>
        <button 
          type="button" 
          className={`mobile-nav-item mobile-menu-btn ${isMenuOpen ? 'active' : ''}`}
          onClick={() => setIsMenuOpen(!isMenuOpen)}
        >
          <Menu size={20} />
          <span>More</span>
        </button>
      </nav>

      {isMenuOpen && (
        <div className="mobile-drawer-overlay" onClick={() => setIsMenuOpen(false)}>
          <div className="mobile-drawer-content" onClick={e => e.stopPropagation()}>
            <div className="mobile-drawer-header">
              <div className="mobile-drawer-brand">
                <img src={studioSettings.logo || '/brand-logo.png'} alt="Logo" className="drawer-logo-img" />
                <div>
                  <h3>{getDisplayName()}</h3>
                  <span className="drawer-role-badge">
                    <Shield size={10} /> {userRole.toUpperCase()}
                  </span>
                </div>
              </div>
              <button className="drawer-close-btn" onClick={() => setIsMenuOpen(false)}>
                <X size={22} />
              </button>
            </div>

            <div className="mobile-drawer-body">
              <div className="drawer-section-title">Studio Operations</div>
              
              {userRole === 'admin' && (
                <NavLink to="/" className={({ isActive }) => `drawer-nav-item ${isActive ? 'active' : ''}`}>
                  <LayoutDashboard size={18} />
                  <span>Dashboard</span>
                  <ChevronRight size={16} className="drawer-arrow" />
                </NavLink>
              )}

              <NavLink to="/attendance" className={({ isActive }) => `drawer-nav-item ${isActive ? 'active' : ''}`}>
                <CalendarCheck size={18} />
                <span>Attendance</span>
                <ChevronRight size={16} className="drawer-arrow" />
              </NavLink>

              <NavLink to="/membership" className={({ isActive }) => `drawer-nav-item ${isActive ? 'active' : ''}`}>
                <Users size={18} />
                <span>Members</span>
                <ChevronRight size={16} className="drawer-arrow" />
              </NavLink>

              <NavLink to="/leads" className={({ isActive }) => `drawer-nav-item ${isActive ? 'active' : ''}`}>
                <ClipboardList size={18} />
                <span>Trials</span>
                <ChevronRight size={16} className="drawer-arrow" />
              </NavLink>

              <NavLink to="/book-trial" className={({ isActive }) => `drawer-nav-item ${isActive ? 'active' : ''}`}>
                <BookOpen size={18} />
                <span>Book Trial</span>
                <ChevronRight size={16} className="drawer-arrow" />
              </NavLink>

              {userRole === 'admin' && (
                <>
                  <div className="drawer-section-title">Administration</div>
                  <NavLink to="/packages" className={({ isActive }) => `drawer-nav-item ${isActive ? 'active' : ''}`}>
                    <Package size={18} />
                    <span>Packages</span>
                    <ChevronRight size={16} className="drawer-arrow" />
                  </NavLink>
                  <NavLink to="/class-scheduling" className={({ isActive }) => `drawer-nav-item ${isActive ? 'active' : ''}`}>
                    <Calendar size={18} />
                    <span>Scheduling</span>
                    <ChevronRight size={16} className="drawer-arrow" />
                  </NavLink>
                  <NavLink to="/settings" className={({ isActive }) => `drawer-nav-item ${isActive ? 'active' : ''}`}>
                    <Settings size={18} />
                    <span>Settings</span>
                    <ChevronRight size={16} className="drawer-arrow" />
                  </NavLink>
                </>
              )}
              
              {(userRole === 'admin' || userRole === 'manager') && (
                <button className="drawer-nav-item" onClick={() => setIsPasswordModalOpen(true)}>
                  <KeyRound size={18} />
                  <span>Change Password</span>
                </button>
              )}
              
              <button className="drawer-nav-item logout-action" onClick={handleLogout}>
                <LogOut size={18} />
                <span>Log Out</span>
              </button>
            </div>
          </div>
        </div>
      )}
      
      <ChangePasswordModal
        isOpen={isPasswordModalOpen}
        onClose={() => setIsPasswordModalOpen(false)}
        userId={user?.id || ''}
      />
    </>
  );
};

export default MobileBottomNav;

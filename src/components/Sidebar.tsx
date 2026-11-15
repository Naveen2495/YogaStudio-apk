import React, { useState, useEffect } from 'react';
import { NavLink } from 'react-router-dom';
import { LayoutDashboard, Users, CalendarCheck, Package, ChevronLeft, ChevronRight, Settings, ClipboardList, Shield, Calendar, BookOpen } from 'lucide-react';
import './Sidebar.css';
import { getLocalStorage } from '../lib/storageSync';

interface SidebarProps {
  isCollapsed: boolean;
  setCollapsed: (val: boolean) => void;
}

const Sidebar: React.FC<SidebarProps> = ({ isCollapsed, setCollapsed }) => {
  const [studioSettings, setStudioSettings] = useState(() => {
    const saved = getLocalStorage('samyuktha_settings', null);
    return saved ? (typeof saved === 'string' ? JSON.parse(saved) : saved) : { centerName: 'Samyuktha Yoga', logo: '' };
  });

  const [userRole, setUserRole] = useState<'admin' | 'manager'>('manager');

  useEffect(() => {
    const handleStorageChange = () => {
      const saved = getLocalStorage('samyuktha_settings', null);
      if (saved) setStudioSettings(typeof saved === 'string' ? JSON.parse(saved) : saved);
    };

    const userStr = getLocalStorage('samyuktha_user', null);
    if (userStr) {
      try {
        const user = typeof userStr === 'string' ? JSON.parse(userStr) : userStr;
        if (user.role) setUserRole(user.role);
      } catch (e) {}
    }

    window.addEventListener('storage', handleStorageChange);
    window.addEventListener('supabase-storage-update', handleStorageChange);
    return () => {
      window.removeEventListener('storage', handleStorageChange);
      window.removeEventListener('supabase-storage-update', handleStorageChange);
    };
  }, []);

  const renderBrandName = () => {
    const name = studioSettings.centerName || 'Samyuktha Yoga';
    const slogan = studioSettings.slogan || 'Realign, transform and thrive';
    const firstWord = name.split(' ')[0];
    const rest = name.split(' ').slice(1).join(' ');
    
    return (
      <div style={{display: 'flex', flexDirection: 'column'}}>
        <h2>{firstWord} <br/><span className="text-gradient">{rest}</span></h2>
        <span style={{ fontSize: '0.64rem', color: '#8D9A5B', fontStyle: 'italic', marginTop: '0.12rem', letterSpacing: '0.01em', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis', maxWidth: '145px' }} title={slogan}>
          {slogan}
        </span>
        <span style={{ fontSize: '0.68rem', color: '#A8A29E', display: 'flex', alignItems: 'center', gap: '0.2rem', marginTop: '0.2rem', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
          <Shield size={10} /> {userRole} Access
        </span>
      </div>
    );
  };

  return (
    <aside className={`sidebar glass-panel ${isCollapsed ? 'collapsed' : ''}`}>
      <div className="sidebar-brand">
        <img src={studioSettings.logo || '/brand-logo.png'} alt="Logo" className="brand-logo-img" />
        {!isCollapsed && renderBrandName()}
      </div>
      
      <button 
        className="collapse-toggle" 
        onClick={() => setCollapsed(!isCollapsed)}
      >
        {isCollapsed ? <ChevronRight size={18} /> : <ChevronLeft size={18} />}
      </button>

      <nav className="sidebar-nav">
        {userRole === 'admin' && (
          <NavLink to="/" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`} title="Dashboard">
            <LayoutDashboard size={20} />
            {!isCollapsed && <span>Dashboard</span>}
          </NavLink>
        )}
        
        <NavLink to="/attendance" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`} title="Attendance">
          <CalendarCheck size={20} />
          {!isCollapsed && <span>Attendance</span>}
        </NavLink>
        <NavLink to="/membership" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`} title="Members">
          <Users size={20} />
          {!isCollapsed && <span>Members</span>}
        </NavLink>
        <NavLink to="/leads" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`} title="Trial Bookings">
          <ClipboardList size={20} />
          {!isCollapsed && <span>Trial Bookings</span>}
        </NavLink>
        <NavLink to="/book-trial" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`} title="Book Free Trial">
          <BookOpen size={20} />
          {!isCollapsed && <span>Book Free Trial</span>}
        </NavLink>
        
        {/* Strictly Admin Only */}
        {userRole === 'admin' && (
          <>
            <NavLink to="/packages" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`} title="Plans & Pricing">
              <Package size={20} />
              {!isCollapsed && <span>Plans & Pricing</span>}
            </NavLink>
            
            <NavLink to="/class-scheduling" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`} title="Class Scheduling">
              <Calendar size={20} />
              {!isCollapsed && <span>Class Scheduling</span>}
            </NavLink>
            <div className="nav-divider"></div>
            <NavLink to="/settings" className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`} title="Settings">
              <Settings size={20} />
              {!isCollapsed && <span>Settings</span>}
            </NavLink>
          </>
        )}
      </nav>
      
      <div className="sidebar-footer">
        {!isCollapsed && (
          <div className="status-indicator">
            <div className="status-dot"></div>
            <span>System Online</span>
          </div>
        )}
      </div>
    </aside>
  );
};

export default Sidebar;

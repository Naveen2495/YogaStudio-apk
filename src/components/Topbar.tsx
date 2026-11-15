import React, { useState, useEffect } from 'react';
import { Bell, Search, User, LogOut, KeyRound } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import ChangePasswordModal from './ChangePasswordModal';
import './Topbar.css';
import { getLocalStorage, removeLocalStorage } from '../lib/storageSync';

const Topbar: React.FC = () => {
  const navigate = useNavigate();
  const [user, setUser] = useState<{id?: string, name?: string, email?: string, role?: string, mobile?: string} | null>(null);
  const [isPasswordModalOpen, setIsPasswordModalOpen] = useState(false);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', 'light');
  }, []);

  useEffect(() => {
    const userStr = getLocalStorage('samyuktha_user', null);
    if (userStr) {
      try {
        const userData = typeof userStr === 'string' ? JSON.parse(userStr) : userStr;
        setUser(userData);
      } catch (e) {}
    }
  }, []);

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

  const getDisplayRole = () => {
    if (!user) return 'Visitor';
    if (user.role === 'admin') return 'Administrator';
    if (user.role === 'manager') return 'Studio Manager';
    if (user.role === 'member') return 'Member';
    return user.role;
  };


  return (
    <header className={`topbar ${user?.role === 'member' ? 'member-mode' : ''}`}>
      {/* Left Section: Logo/Brand */}
      <div className="topbar-left">
        <div className="brand-logo" style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
          <img
            src="/brand-logo.png"
            alt="Samyuktha Yoga"
            style={{ width: '36px', height: '32px', borderRadius: '8px', objectFit: 'cover' }}
          />
        </div>
      </div>

      {/* Center Section: Search or Member Welcome */}
      <div className="topbar-center">
        {user?.role !== 'member' && (
          <div className="search-container">
            <Search size={18} className="search-icon" />
            <input type="text" placeholder="Search members, classes..." className="search-input" />
          </div>
        )}
      </div>

      {/* Right Section: User Actions */}
      <div className="topbar-right">
        {user?.role !== 'member' && (
          <button className="notification-btn">
            <Bell size={20} />
            <span className="notification-indicator"></span>
          </button>
        )}
        
        <div className="user-profile-container">
          <div className="profile-avatar">
            <User size={20} />
          </div>
          <div className="profile-info">
            <span className="profile-name" style={{textTransform: 'capitalize'}}>{getDisplayName()}</span>
            <span className="profile-role">{getDisplayRole()}</span>
          </div>
        </div>

        {(user?.role === 'admin' || user?.role === 'manager') && (
          <button className="action-btn" onClick={() => setIsPasswordModalOpen(true)} title="Change Password">
            <KeyRound size={20} />
          </button>
        )}

        <button className="logout-btn" onClick={handleLogout} title="Log Out">
          <LogOut size={20} />
        </button>
      </div>

      <ChangePasswordModal
        isOpen={isPasswordModalOpen}
        onClose={() => setIsPasswordModalOpen(false)}
        userId={user?.id || ''}
      />
    </header>
  );
};

export default Topbar;

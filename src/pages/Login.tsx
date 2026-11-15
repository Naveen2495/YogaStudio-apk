import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import './Login.css';
import { fetchCollectionFromFirebase, getLocalStorage } from '../lib/storageSync';

interface User {
  id: string;
  email: string;
  password?: string;
  role: string;
  name: string;
}

const Login: React.FC = () => {
  const [identifier, setIdentifier] = useState('');
  const [credential, setCredential] = useState('');
  const [error, setError] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const navigate = useNavigate();

  const isEmail = (str: string): boolean => {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(str);
  };

  const cleanPhone = (phone: string): string => {
    return phone.replace(/\D/g, '').trim();
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsLoading(true);
    setError('');

    if (!identifier.trim() || !credential.trim()) {
      setError('Please enter both fields.');
      setIsLoading(false);
      return;
    }

    try {
      if (isEmail(identifier)) {
        // Staff login flow (email + password)

        // Fallback to localStorage users
        const storedUsers = localStorage.getItem('samyuktha_users');
        let users: User[] = [];
        if (storedUsers) {
          try {
            users = typeof storedUsers === 'string' ? JSON.parse(storedUsers) : storedUsers;
          } catch {
            users = [];
          }
        }

        // Default built-in credentials (used when no Firebase and no stored users)
        const defaultCredentials: Record<string, { role: string; name: string; id: string }> = {
          'admin@samyuktha.com:admin123': { id: 'admin', role: 'admin', name: 'Administrator' },
          'manager@samyuktha.com:manager123': { id: 'manager', role: 'manager', name: 'Manager' },
        };
        const credKey = `${identifier}:${credential}`;
        const defaultMatch = defaultCredentials[credKey];

        // Try stored users first (they carry a password field set when created)
        const matchedUser = users.find((u: User) => u.email === identifier && u.password === credential);

        if (matchedUser) {
          localStorage.setItem('samyuktha_user', JSON.stringify({
            id: matchedUser.id,
            email: matchedUser.email,
            role: matchedUser.role,
            name: matchedUser.name
          }));
          navigate('/');
        } else if (defaultMatch) {
          // Built-in default credentials matched
          localStorage.setItem('samyuktha_user', JSON.stringify({
            id: defaultMatch.id,
            email: identifier,
            role: defaultMatch.role,
            name: defaultMatch.name
          }));
          navigate('/');
        } else {
          setError('Login failed. Please check your credentials.');
        }
      } else {
        // Member login flow (name + phone)
        let members: any[] = [];
        
        // Load from storage (or seed data fallback)
        const membersData = getLocalStorage('samyuktha_members', []);
        if (Array.isArray(membersData) && membersData.length > 0) {
          members = membersData;
        }

        // If still empty in new browser, perform AJAX fetch from backend
        if (members.length === 0) {
          try {
            const fetched = await fetchCollectionFromFirebase('samyuktha_members', []);
            if (Array.isArray(fetched) && fetched.length > 0) {
              members = fetched;
            }
          } catch {
            // fallback handled
          }
        }

        if (members.length === 0) {
          setError('No members found in the system. Please contact staff.');
          setIsLoading(false);
          return;
        }

        const cleanPhoneNum = cleanPhone(credential);
        const cleanName = identifier.trim().toLowerCase();

        if (!cleanName || !cleanPhoneNum) {
          setError('Please enter both name and phone number.');
          setIsLoading(false);
          return;
        }

        const matchedMember = members.find((m: any) => {
          if (!m.name || !m.mobile) return false;
          
          const memberNameLower = m.name.trim().toLowerCase();
          const memberPhoneClean = cleanPhone(m.mobile);
          
          if (memberPhoneClean !== cleanPhoneNum) return false;
          
          return memberNameLower.includes(cleanName) || cleanName.includes(memberNameLower);
        });

        if (matchedMember) {
          localStorage.setItem('samyuktha_user', JSON.stringify({
            id: `member-${matchedMember.id}`,
            name: matchedMember.name,
            mobile: matchedMember.mobile,
            role: 'member'
          }));
          navigate('/');
        } else {
          const phoneLast4 = cleanPhoneNum.slice(-4);
          setError(`No member found with name "${identifier.trim()}" and phone ending in ${phoneLast4}. Please check your details or contact staff.`);
        }
      }
    } catch (err) {
      setError('An error occurred while accessing the system. Please try again.');
      console.error('Login error:', err);
    } finally {
      setIsLoading(false);
    }
  };

  const renderBrand = () => {
    const settings = localStorage.getItem('samyuktha_settings');
    let centerName = 'Samyuktha Yoga';
    let logo = '';
    
    if (settings) {
      try {
        const parsed = typeof settings === 'string' ? JSON.parse(settings) : settings;
        centerName = parsed.centerName || 'Samyuktha Yoga';
        logo = parsed.logo || '';
      } catch {}
    }

    const firstWord = centerName.split(' ')[0];
    const rest = centerName.split(' ').slice(1).join(' ');
    
    return (
      <div className="login-header">
        <div className="login-logo-wrap">
           {logo ? (
             <img src={logo} alt="Logo" className="login-logo-img" />
           ) : (
             <div className="brand-icon">ॐ</div>
           )}
        </div>
        <h2 className="login-brand-title">
          {firstWord} <span className="login-title-highlight">{rest}</span>
        </h2>
        <p style={{ fontSize: '0.86rem', color: '#8D9A5B', fontStyle: 'italic', margin: '4px 0 8px 0', fontWeight: 500, letterSpacing: '0.02em' }}>
          Realign, transform and thrive
        </p>
        <p className="login-subtitle">Members Login portal</p>
      </div>
    );
  };

  return (
    <div className="login-wrapper">
      <div className="login-card">
        {renderBrand()}
        
        <form onSubmit={handleLogin} className="login-form">
          {error && <div className="error-message">{error}</div>}
          
          <div className="form-group">
            <label>Registered Full Name</label>
            <div className="input-with-icon">
              <input
                type="text"
                className="input-field w-full"
                placeholder="Enter your full name or email address"
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
                required
                disabled={isLoading}
              />
            </div>
          </div>
          
          <div className="form-group">
            <label>Registered Phone Number</label>
            <div className="input-with-icon">
              <input
                type="password"
                className="input-field w-full"
                placeholder="Enter your phone number or password"
                value={credential}
                onChange={(e) => setCredential(e.target.value)}
                required
                disabled={isLoading}
              />
            </div>
          </div>
          
          <button type="submit" className="btn-primary w-full" disabled={isLoading}>
            {isLoading ? 'Verifying...' : 'Login to Studio Portal'}
          </button>
        </form>
      </div>
    </div>
  );
};

export default Login;
import React, { useState } from 'react';
import { 
  Save, Building2, Upload, Database, ExternalLink, CheckCircle2, 
  RefreshCw, Copy, Check, ChevronDown, ChevronUp, Layers, Users, 
  Trash2, Mail, Phone, Globe, DollarSign, Shield, AlertCircle, Sparkles
} from 'lucide-react';
import './Settings.css';
import { getLocalStorage, setLocalStorage, syncAllDataToSupabase, deleteDocFromFirebase } from '../lib/storageSync';
import { SUPABASE_PROJECT_ID, SUPABASE_URL } from '../lib/supabaseClient';

interface SettingsState {
  centerName: string;
  slogan?: string;
  email: string;
  phone: string;
  website: string;
  logo: string;
  currency: string;
}

const defaultSettings: SettingsState = {
  centerName: 'Samyuktha Yoga',
  slogan: 'Realign, transform and thrive',
  email: 'contact@samyukthayoga.com',
  phone: '+91 98765 43210',
  website: 'www.samyuktha-yoga.com',
  logo: '',
  currency: 'INR'
};

type SettingsTab = 'branding' | 'users' | 'database';

const Settings: React.FC = () => {
  const [activeTab, setActiveTab] = useState<SettingsTab>('branding');
  const [settings, setSettings] = useState<SettingsState>(() => {
    const saved = getLocalStorage<SettingsState | null>('samyuktha_settings', null);
    return saved ? { ...defaultSettings, ...saved } : defaultSettings;
  });

  const [message, setMessage] = useState({ type: '', text: '' });
  const [users, setUsers] = useState<any[]>(() => {
    const defaultUsers = [
      { id: 'admin', email: 'admin@samyuktha.com', password: 'admin123', role: 'admin', name: 'Administrator' },
      { id: 'manager', email: 'manager@samyuktha.com', password: 'manager123', role: 'manager', name: 'Manager' }
    ];

    const saved = getLocalStorage<any[]>('samyuktha_users', []);
    if (saved && saved.length > 0) {
      return saved;
    }

    setLocalStorage('samyuktha_users', defaultUsers);
    return defaultUsers;
  });
  const [newManager, setNewManager] = useState({ email: '', password: '', name: '' });
  const [isSyncingAll, setIsSyncingAll] = useState(false);
  const [syncStatus, setSyncStatus] = useState<string | null>(null);
  const [showSql, setShowSql] = useState(false);
  const [sqlCopied, setSqlCopied] = useState(false);

  const membersCount = (getLocalStorage<any[]>('samyuktha_members', [])).length;
  const leadsCount = (getLocalStorage<any[]>('samyuktha_leads', [])).length;
  const attendanceCount = (getLocalStorage<any[]>('samyuktha_attendance', [])).length;
  const packagesCount = (getLocalStorage<any[]>('samyuktha_packages', [])).length;

  const handleSyncAllData = async () => {
    setIsSyncingAll(true);
    setSyncStatus('Pushing all studio data to Supabase database...');
    try {
      const res = await syncAllDataToSupabase();
      if (res.success) {
        setSyncStatus(`✅ Successfully synced all data to Supabase! (${res.totalSynced} records updated)`);
      } else {
        setSyncStatus('⚠️ Tables need to be initialized in your Supabase project. Copy & run the SQL script below in your Supabase SQL Editor.');
      }
    } catch (err: any) {
      setSyncStatus(`❌ Sync failed: ${err?.message || 'Check connection'}`);
    } finally {
      setIsSyncingAll(false);
      setTimeout(() => setSyncStatus(null), 8000);
    }
  };

  const SCHEMA_SQL = `-- Run in: https://supabase.com/dashboard/project/${SUPABASE_PROJECT_ID}/sql

-- 1. Leads & Trial Bookings Table
CREATE TABLE IF NOT EXISTS public.leads (
    id BIGINT PRIMARY KEY,
    name TEXT,
    first_name TEXT,
    last_name TEXT,
    full_name TEXT,
    mobile TEXT NOT NULL,
    phone TEXT,
    gender TEXT,
    age TEXT,
    body_weight TEXT,
    health_conditions TEXT,
    health_condition_0 TEXT,
    health_condition_1 TEXT,
    trial_time TEXT,
    preferred_slot TEXT,
    time_slot TEXT,
    yoga_experience TEXT,
    trial_date TEXT,
    has_yoga_mat TEXT,
    booking_id TEXT,
    pass_number TEXT,
    status TEXT DEFAULT 'New',
    priority INTEGER DEFAULT 0,
    notes JSONB DEFAULT '[]',
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.leads ADD COLUMN IF NOT EXISTS priority INTEGER DEFAULT 0;
ALTER TABLE public.leads ADD COLUMN IF NOT EXISTS notes JSONB DEFAULT '[]';
ALTER TABLE public.leads ADD COLUMN IF NOT EXISTS data JSONB;

ALTER TABLE public.leads ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to leads" ON public.leads;
CREATE POLICY "Allow anon access to leads" ON public.leads FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 2. Members Table
CREATE TABLE IF NOT EXISTS public.members (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    first_name TEXT,
    last_name TEXT,
    mobile TEXT,
    phone TEXT,
    gender TEXT,
    age TEXT,
    plan TEXT,
    start_date TEXT,
    expires TEXT,
    status TEXT DEFAULT 'Active',
    body_weight TEXT,
    health_conditions TEXT,
    yoga_experience TEXT,
    preferred_slot TEXT,
    custom_message TEXT,
    photo TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.members ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to members" ON public.members;
CREATE POLICY "Allow anon access to members" ON public.members FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 3. Attendance Logs Table
CREATE TABLE IF NOT EXISTS public.attendance (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    date TEXT,
    time TEXT,
    type TEXT DEFAULT 'Member',
    class_type TEXT,
    method TEXT DEFAULT 'Manual',
    status TEXT DEFAULT 'Present',
    photo TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.attendance ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to attendance" ON public.attendance;
CREATE POLICY "Allow anon access to attendance" ON public.attendance FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 4. Packages Table
CREATE TABLE IF NOT EXISTS public.packages (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    price NUMERIC,
    duration TEXT,
    classes TEXT,
    status TEXT DEFAULT 'Active',
    features TEXT,
    description TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.packages ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to packages" ON public.packages;
CREATE POLICY "Allow anon access to packages" ON public.packages FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 5. Studio Settings Table
CREATE TABLE IF NOT EXISTS public.settings (
    id TEXT PRIMARY KEY DEFAULT 'studio_settings',
    center_name TEXT,
    email TEXT,
    phone TEXT,
    address TEXT,
    timings TEXT,
    website TEXT,
    data JSONB,
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.settings ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to settings" ON public.settings;
CREATE POLICY "Allow anon access to settings" ON public.settings FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 6. Classes Table
CREATE TABLE IF NOT EXISTS public.classes (
    id BIGINT PRIMARY KEY,
    name TEXT NOT NULL,
    instructor TEXT,
    time TEXT,
    duration TEXT,
    capacity INTEGER,
    days TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.classes ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to classes" ON public.classes;
CREATE POLICY "Allow anon access to classes" ON public.classes FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 7. Class Schedules Table
CREATE TABLE IF NOT EXISTS public.class_schedules (
    id BIGINT PRIMARY KEY,
    class_id BIGINT,
    date TEXT,
    time TEXT,
    instructor TEXT,
    data JSONB,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.class_schedules ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to class_schedules" ON public.class_schedules;
CREATE POLICY "Allow anon access to class_schedules" ON public.class_schedules FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);

-- 8. App Store (Unified Key-Value Document Backup Store)
CREATE TABLE IF NOT EXISTS public.app_store (
    key TEXT PRIMARY KEY,
    data JSONB NOT NULL,
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

ALTER TABLE public.app_store ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow anon access to app_store" ON public.app_store;
CREATE POLICY "Allow anon access to app_store" ON public.app_store FOR ALL TO anon, authenticated USING (true) WITH CHECK (true);`;

  const handleCopySql = () => {
    navigator.clipboard.writeText(SCHEMA_SQL);
    setSqlCopied(true);
    setTimeout(() => setSqlCopied(false), 3000);
  };

  const handleSave = (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    setLocalStorage('samyuktha_settings', settings);
    setMessage({ type: 'success', text: '✅ Configuration saved successfully!' });
    setTimeout(() => setMessage({ type: '', text: '' }), 4000);
  };

  const handleLogoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      const reader = new FileReader();
      reader.onloadend = () => setSettings({ ...settings, logo: reader.result as string });
      reader.readAsDataURL(file);
    }
  };

  const handleAddManager = (e: React.FormEvent | React.MouseEvent) => {
    e.preventDefault();

    if (!newManager.email || !newManager.password || !newManager.name) {
      setMessage({ type: 'warning', text: 'Please fill all fields for new manager.' });
      setTimeout(() => setMessage({ type: '', text: '' }), 3000);
      return;
    }
    // Check if email already exists
    if (users.some(u => u.email === newManager.email)) {
      setMessage({ type: 'warning', text: 'A user with this email already exists.' });
      setTimeout(() => setMessage({ type: '', text: '' }), 3000);
      return;
    }
    const newUser = {
      id: Date.now().toString(),
      email: newManager.email,
      password: newManager.password,
      role: 'manager',
      name: newManager.name
    };

    const addedName = newManager.name;
    setUsers(prevUsers => {
      const updatedUsers = [...prevUsers, newUser];
      setLocalStorage('samyuktha_users', updatedUsers);
      window.dispatchEvent(new Event('storage'));
      return updatedUsers;
    });
    setNewManager({ email: '', password: '', name: '' });
    setMessage({ type: 'success', text: `✅ Manager ${addedName} added successfully!` });
    setTimeout(() => setMessage({ type: '', text: '' }), 3000);
  };

  const handleDeleteUser = async (id: string) => {
    if (id === 'admin' || id === 'manager') {
      setMessage({ type: 'warning', text: 'Cannot delete default admin/manager accounts.' });
      setTimeout(() => setMessage({ type: '', text: '' }), 3000);
      return;
    }
    const updatedUsers = users.filter(u => u.id !== id);
    setUsers(updatedUsers);
    setLocalStorage('samyuktha_users', updatedUsers);
    await deleteDocFromFirebase('samyuktha_users', id);
    window.dispatchEvent(new Event('storage'));
    setMessage({ type: 'success', text: '✅ User removed successfully.' });
    setTimeout(() => setMessage({ type: '', text: '' }), 3000);
  };

  return (
    <div className="page-container settings-page-wrap">
      <div className="page-header settings-page-header">
        <div>
          <h1 className="page-title">Studio Settings</h1>
          <p className="page-subtitle">Configure studio branding, staff accounts, and cloud database.</p>
        </div>
        <div className="header-save-btn-desktop">
          <button type="button" className="btn-primary" onClick={() => handleSave()}>
            <Save size={16} /> Save All Changes
          </button>
        </div>
      </div>

      {/* Responsive Navigation Tabs */}
      <div className="settings-nav-tabs">
        <button 
          type="button"
          className={`settings-nav-pill ${activeTab === 'branding' ? 'active' : ''}`}
          onClick={() => setActiveTab('branding')}
        >
          <Building2 size={18} />
          <span>Branding & Studio</span>
        </button>

        <button 
          type="button"
          className={`settings-nav-pill ${activeTab === 'users' ? 'active' : ''}`}
          onClick={() => setActiveTab('users')}
        >
          <Users size={18} />
          <span>Team & Access</span>
          <span className="pill-badge">{users.length}</span>
        </button>

        <button 
          type="button"
          className={`settings-nav-pill ${activeTab === 'database' ? 'active' : ''}`}
          onClick={() => setActiveTab('database')}
        >
          <Database size={18} />
          <span>Cloud Database</span>
          <span className="pill-badge status-live">Live</span>
        </button>
      </div>

      {message.text && (
        <div className={`settings-alert ${message.type}`}>
          <AlertCircle size={18} />
          <span>{message.text}</span>
        </div>
      )}

      <div className="settings-card-container glass-panel">
        {/* ─── TAB 1: BRANDING & IDENTITY ─── */}
        {activeTab === 'branding' && (
          <form onSubmit={handleSave} className="settings-tab-pane">
            <div className="tab-pane-header">
              <h3>Branding & Studio Identity</h3>
              <p>Customize your centre's logo, public contact channels, and currency format.</p>
            </div>

            <div className="branding-form-content">
              {/* Logo Section */}
              <div className="logo-upload-box">
                <div className="logo-preview-frame">
                  {settings.logo ? (
                    <img src={settings.logo} alt="Studio Logo" />
                  ) : (
                    <div className="logo-placeholder-content">
                      <Building2 size={36} />
                      <span>No Logo Uploaded</span>
                    </div>
                  )}
                </div>
                <div className="logo-upload-meta">
                  <h4>Studio Logo</h4>
                  <p>Recommended 400x400 PNG or SVG with transparent background.</p>
                  <div className="logo-btn-row">
                    <label htmlFor="logo-upload-input" className="btn-secondary btn-sm logo-upload-label">
                      <Upload size={14} /> Upload New Logo
                    </label>
                    <input 
                      id="logo-upload-input" 
                      type="file" 
                      accept="image/*" 
                      onChange={handleLogoUpload} 
                      style={{ display: 'none' }} 
                    />
                    {settings.logo && (
                      <button 
                        type="button" 
                        className="btn-link text-danger btn-sm"
                        onClick={() => setSettings({ ...settings, logo: '' })}
                      >
                        Remove
                      </button>
                    )}
                  </div>
                </div>
              </div>

              {/* Form Input Fields */}
              <div className="form-fields-grid">
                <div className="form-group">
                  <label>Yoga Centre Name</label>
                  <div className="input-with-icon">
                    <Building2 size={16} className="input-icon" />
                    <input 
                      type="text" 
                      className="input-field" 
                      value={settings.centerName} 
                      onChange={e => setSettings({...settings, centerName: e.target.value})} 
                      placeholder="e.g. Samyuktha Yoga"
                    />
                  </div>
                </div>

                <div className="form-group">
                  <label>Studio Slogan / Tagline</label>
                  <div className="input-with-icon">
                    <Sparkles size={16} className="input-icon" />
                    <input 
                      type="text" 
                      className="input-field" 
                      value={settings.slogan || ''} 
                      onChange={e => setSettings({...settings, slogan: e.target.value})} 
                      placeholder="e.g. Realign, transform and thrive"
                    />
                  </div>
                </div>

                <div className="form-group">
                  <label>Official Email</label>
                  <div className="input-with-icon">
                    <Mail size={16} className="input-icon" />
                    <input 
                      type="email" 
                      className="input-field" 
                      value={settings.email} 
                      onChange={e => setSettings({...settings, email: e.target.value})} 
                      placeholder="contact@studio.com"
                    />
                  </div>
                </div>

                <div className="form-group">
                  <label>Phone Number</label>
                  <div className="input-with-icon">
                    <Phone size={16} className="input-icon" />
                    <input 
                      type="tel" 
                      className="input-field" 
                      value={settings.phone} 
                      onChange={e => setSettings({...settings, phone: e.target.value})} 
                      placeholder="+91 98765 43210"
                    />
                  </div>
                </div>

                <div className="form-group">
                  <label>Studio Website</label>
                  <div className="input-with-icon">
                    <Globe size={16} className="input-icon" />
                    <input 
                      type="text" 
                      className="input-field" 
                      value={settings.website} 
                      onChange={e => setSettings({...settings, website: e.target.value})} 
                      placeholder="www.samyuktha-yoga.com"
                    />
                  </div>
                </div>

                <div className="form-group">
                  <label>Billing Currency</label>
                  <div className="input-with-icon">
                    <DollarSign size={16} className="input-icon" />
                    <select 
                      className="input-field" 
                      value={settings.currency} 
                      onChange={e => setSettings({...settings, currency: e.target.value})}
                    >
                      <option value="INR">Indian Rupee (₹)</option>
                      <option value="USD">US Dollar ($)</option>
                      <option value="EUR">Euro (€)</option>
                      <option value="GBP">British Pound (£)</option>
                    </select>
                  </div>
                </div>
              </div>

              <div className="tab-actions-footer">
                <button type="submit" className="btn-primary w-full-mobile">
                  <Save size={16} /> Save Branding Settings
                </button>
              </div>
            </div>
          </form>
        )}

        {/* ─── TAB 2: USER MANAGEMENT ─── */}
        {activeTab === 'users' && (
          <div className="settings-tab-pane">
            <div className="tab-pane-header">
              <h3>Staff & User Management</h3>
              <p>Add and manage studio managers with restricted permission levels.</p>
            </div>

            {/* Add Manager Card */}
            <div className="settings-subcard">
              <div className="subcard-title-row">
                <div className="subcard-icon">
                  <Shield size={20} />
                </div>
                <div>
                  <h4>Create Manager Account</h4>
                  <p>Managers can view members, record check-ins, and schedule sessions.</p>
                </div>
              </div>

              <form onSubmit={handleAddManager} className="manager-create-form">
                <div className="form-row-responsive">
                  <div className="form-group flex-1">
                    <label>Manager Name</label>
                    <input
                      type="text"
                      className="input-field"
                      placeholder="e.g. Priya Sharma"
                      value={newManager.name}
                      onChange={e => setNewManager({...newManager, name: e.target.value})}
                    />
                  </div>

                  <div className="form-group flex-1">
                    <label>Login Email</label>
                    <input
                      type="email"
                      className="input-field"
                      placeholder="priya@samyuktha.com"
                      value={newManager.email}
                      onChange={e => setNewManager({...newManager, email: e.target.value})}
                    />
                  </div>

                  <div className="form-group flex-1">
                    <label>Password</label>
                    <input
                      type="password"
                      className="input-field"
                      placeholder="••••••••"
                      value={newManager.password}
                      onChange={e => setNewManager({...newManager, password: e.target.value})}
                    />
                  </div>
                </div>

                <div className="create-manager-btn-row">
                  <button type="submit" className="btn-primary btn-sm w-full-mobile">
                    <Users size={16} /> Add Manager
                  </button>
                </div>
              </form>
            </div>

            {/* Existing Users List */}
            <div className="existing-users-section">
              <div className="section-header-compact">
                <h4>Active Team Accounts ({users.length})</h4>
              </div>

              {/* Mobile-First Card View (< 768px) */}
              <div className="mobile-user-cards-list">
                {users.map(u => (
                  <div key={u.id} className="mobile-user-card">
                    <div className="user-card-top">
                      <div className="user-avatar-circle">
                        {(u.name || u.email || 'U').charAt(0).toUpperCase()}
                      </div>
                      <div className="user-card-meta">
                        <div className="user-card-name">{u.name || 'User'}</div>
                        <div className="user-card-email">{u.email}</div>
                      </div>
                      <span className={`role-badge ${u.role}`}>{u.role}</span>
                    </div>

                    <div className="user-card-bottom">
                      {u.id === 'admin' || u.id === 'manager' ? (
                        <span className="system-account-tag">System Account</span>
                      ) : (
                        <button
                          type="button"
                          className="btn-danger-link"
                          onClick={() => handleDeleteUser(u.id)}
                        >
                          <Trash2 size={14} /> Remove Account
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>

              {/* Desktop Table View (>= 768px) */}
              <div className="desktop-user-table-wrap">
                <table className="user-table">
                  <thead>
                    <tr>
                      <th>Name</th>
                      <th>Email</th>
                      <th>Role</th>
                      <th style={{ textAlign: 'right' }}>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {users.map(user => (
                      <tr key={user.id}>
                        <td>
                          <div className="user-table-name-cell">
                            <span className="table-avatar">{(user.name || 'U').charAt(0).toUpperCase()}</span>
                            <strong>{user.name}</strong>
                          </div>
                        </td>
                        <td>{user.email}</td>
                        <td>
                          <span className={`role-badge ${user.role}`}>{user.role}</span>
                        </td>
                        <td style={{ textAlign: 'right' }}>
                          {user.id !== 'admin' && user.id !== 'manager' ? (
                            <button
                              type="button"
                              className="btn-link text-danger"
                              onClick={() => handleDeleteUser(user.id)}
                            >
                              <Trash2 size={15} /> Delete
                            </button>
                          ) : (
                            <span className="text-muted text-xs">Default</span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* ─── TAB 3: CLOUD & DATABASE ─── */}
        {activeTab === 'database' && (
          <div className="settings-tab-pane">
            <div className="tab-pane-header">
              <h3>Supabase Cloud PostgreSQL Database</h3>
              <p>Real-time sync pipeline between browser storage and your remote PostgreSQL backend.</p>
            </div>

            <div className="settings-subcard">
              <div className="subcard-title-row">
                <div className="subcard-icon status-green">
                  <Database size={20} />
                </div>
                <div className="subcard-meta-text">
                  <div className="subcard-headline">
                    <h4>Connected to Supabase Project</h4>
                    <span className="badge badge-success">
                      <CheckCircle2 size={13} /> Connected
                    </span>
                  </div>
                  <p>All members, attendance check-ins, trial bookings, and packages sync seamlessly.</p>
                </div>
              </div>

              {/* Connection Specs */}
              <div className="form-row-responsive mt-3">
                <div className="form-group flex-1">
                  <label>Project ID</label>
                  <input type="text" className="input-field mono-text" value={SUPABASE_PROJECT_ID} readOnly />
                </div>
                <div className="form-group flex-2">
                  <label>API Endpoint</label>
                  <input type="text" className="input-field mono-text" value={SUPABASE_URL} readOnly />
                </div>
              </div>

              {/* 2x2 Metric Grid on Mobile */}
              <div className="sync-metrics-container">
                <label className="metrics-label">Data Ready for Synchronization:</label>
                <div className="sync-metrics-grid">
                  <div className="metric-tile">
                    <span className="metric-category">Members</span>
                    <span className="metric-number">{membersCount}</span>
                  </div>
                  <div className="metric-tile">
                    <span className="metric-category">Trial Bookings</span>
                    <span className="metric-number">{leadsCount}</span>
                  </div>
                  <div className="metric-tile">
                    <span className="metric-category">Attendance Logs</span>
                    <span className="metric-number">{attendanceCount}</span>
                  </div>
                  <div className="metric-tile">
                    <span className="metric-category">Packages</span>
                    <span className="metric-number">{packagesCount}</span>
                  </div>
                </div>
              </div>

              {syncStatus && (
                <div className={`sync-status-notification ${syncStatus.startsWith('✅') ? 'success' : syncStatus.startsWith('⚠️') ? 'warning' : 'danger'}`}>
                  {syncStatus}
                </div>
              )}

              {/* Action Buttons Responsive Grid */}
              <div className="database-actions-grid">
                <button
                  type="button"
                  className="btn-primary btn-sm sync-primary-btn"
                  onClick={handleSyncAllData}
                  disabled={isSyncingAll}
                >
                  <RefreshCw size={15} className={isSyncingAll ? 'spin' : ''} />
                  <span>{isSyncingAll ? 'Syncing All Data…' : 'Sync All Data Now'}</span>
                </button>

                <button
                  type="button"
                  className="btn-secondary btn-sm"
                  onClick={() => setShowSql(!showSql)}
                >
                  <Layers size={15} />
                  <span>{showSql ? 'Hide SQL Script' : 'Database Setup SQL'}</span>
                  {showSql ? <ChevronUp size={14} /> : <ChevronDown size={14} />}
                </button>

                <a
                  href={`https://supabase.com/dashboard/project/${SUPABASE_PROJECT_ID}/editor`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn-secondary btn-sm"
                >
                  <ExternalLink size={14} /> <span>Table Editor</span>
                </a>

                <a
                  href={`https://supabase.com/dashboard/project/${SUPABASE_PROJECT_ID}/sql`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn-secondary btn-sm"
                >
                  <ExternalLink size={14} /> <span>SQL Editor</span>
                </a>
              </div>

              {showSql && (
                <div className="sql-script-box">
                  <div className="sql-box-header">
                    <span className="sql-box-title">PostgreSQL Schema Definition</span>
                    <button
                      type="button"
                      className="btn-secondary btn-sm copy-sql-btn"
                      onClick={handleCopySql}
                    >
                      {sqlCopied ? <Check size={14} color="#10b981" /> : <Copy size={14} />}
                      <span>{sqlCopied ? 'Copied!' : 'Copy Script'}</span>
                    </button>
                  </div>
                  <pre className="sql-code-block">
{SCHEMA_SQL}
                  </pre>
                </div>
              )}
            </div>
          </div>
        )}
      </div>

      {/* Floating Save Button on Mobile for easy access */}
      <div className="mobile-floating-save-bar">
        <button type="button" className="btn-primary w-full" onClick={() => handleSave()}>
          <Save size={18} /> Save All Configuration
        </button>
      </div>
    </div>
  );
};

export default Settings;

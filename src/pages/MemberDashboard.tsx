import React, { useState, useEffect, useMemo } from 'react';
import {
  CalendarCheck, Activity, Clock,
  TrendingUp, BarChart3, Tag,
  ChevronRight, CheckCircle, Sparkles, Flame, User
} from 'lucide-react';
import {
  AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer
} from 'recharts';
import './MemberDashboard.css';
import MilestoneTracker from '../components/MilestoneTracker';
import { getLocalStorage, onFirebaseUpdate, fetchCollectionFromFirebase } from '../lib/storageSync';

const MemberDashboard: React.FC = () => {
  const [memberInfo, setMemberInfo] = useState<any>(null);
  const [attendanceLogs, setAttendanceLogs] = useState<any[]>([]);
  const [availablePackages, setAvailablePackages] = useState<any[]>([]);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    setTimeout(() => {
      setToastMessage(prev => (prev === msg ? null : prev));
    }, 3200);
  };

  const loadData = () => {
    const userData = getLocalStorage('samyuktha_user', {});
    const user = typeof userData === 'string' ? JSON.parse(userData) : userData;

    const membersDataRaw = getLocalStorage('samyuktha_members', []);
    const parsedMembers = typeof membersDataRaw === 'string' ? JSON.parse(membersDataRaw) : membersDataRaw;
    const membersData = Array.isArray(parsedMembers) ? parsedMembers : [];

    // Resolve member: match user if possible, otherwise use currently selected or fallback to first member
    let currentMember = null;
    if (user && (user.name || user.mobile)) {
      currentMember = membersData.find((m: any) =>
        m && (
          (user.id && String(m.id) === String(user.id)) ||
          (user.mobile && m.mobile === user.mobile) ||
          (user.name && m.name && m.name.trim().toLowerCase() === user.name.trim().toLowerCase())
        )
      );
    }

    // Fallback gracefully to first member if admin or not found
    if (!currentMember && membersData.length > 0) {
      currentMember = membersData[0];
    }

    setMemberInfo(currentMember || null);

    // Load attendance logs
    const attendanceDataRaw = getLocalStorage('samyuktha_attendance', []);
    const parsedAttendance = typeof attendanceDataRaw === 'string' ? JSON.parse(attendanceDataRaw) : attendanceDataRaw;
    const attendanceData = Array.isArray(parsedAttendance) ? parsedAttendance : [];
    
    const targetName = currentMember ? currentMember.name : (user?.name || '');
    const memberLogs = attendanceData
      .filter((log: any) => log && log.name && targetName && log.name.trim().toLowerCase() === targetName.trim().toLowerCase())
      .sort((a: any, b: any) => {
        const dateA = new Date(a.date + ' ' + (a.time || '00:00'));
        const dateB = new Date(b.date + ' ' + (b.time || '00:00'));
        return dateB.getTime() - dateA.getTime();
      });
    setAttendanceLogs(memberLogs);
  };

  useEffect(() => {
    loadData();

    // Async fetches to keep fresh with cloud
    fetchCollectionFromFirebase('samyuktha_members', []).then(loadData).catch(() => {});
    fetchCollectionFromFirebase('samyuktha_attendance', []).then(loadData).catch(() => {});
    fetchCollectionFromFirebase('samyuktha_packages', []).then(loadData).catch(() => {});

    window.addEventListener('storage', loadData);
    return () => window.removeEventListener('storage', loadData);
  }, []);

  useEffect(() => {
    const unsubscribe = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_members' || event.key === 'samyuktha_attendance' || event.key === 'samyuktha_packages') {
        loadData();
      }
    });
    return unsubscribe;
  }, []);

  useEffect(() => {
    const saved = getLocalStorage('samyuktha_packages', null);
    if (saved) {
      try {
        const packages = typeof saved === 'string' ? JSON.parse(saved) : saved;
        if (Array.isArray(packages)) setAvailablePackages(packages);
      } catch (e) {
        console.error('Failed to parse packages', e);
      }
    }
  }, []);

  // Compute Days until expiry
  const daysUntilExpiry = useMemo(() => {
    if (!memberInfo || !memberInfo.expires || memberInfo.expires.includes('Session') || memberInfo.expires === 'Unknown') return null;
    const expiryTime = new Date(memberInfo.expires).getTime();
    if (isNaN(expiryTime)) return null;
    const days = Math.ceil((expiryTime - new Date().getTime()) / (1000 * 60 * 60 * 24));
    return days;
  }, [memberInfo]);

  // Calculate Streak
  const currentStreak = useMemo(() => {
    if (!attendanceLogs || attendanceLogs.length === 0) return 0;
    const today = new Date();
    today.setHours(0, 0, 0, 0);

    const uniqueDays = Array.from(new Set(attendanceLogs.map(log => log.date))).sort().reverse();
    let streak = 0;
    const currentDate = new Date(today);

    for (const day of uniqueDays) {
      const logDate = new Date(day);
      logDate.setHours(0, 0, 0, 0);
      const diffDays = Math.round((currentDate.getTime() - logDate.getTime()) / (1000 * 60 * 60 * 24));

      if (diffDays === 0 || diffDays === 1) {
        streak++;
        currentDate.setTime(logDate.getTime() - 24 * 60 * 60 * 1000);
      } else {
        break;
      }
    }
    return streak;
  }, [attendanceLogs]);

  // Total Classes and Attendance Rate
  const totalClasses = attendanceLogs.length;
  const attendanceRate = totalClasses > 0 ? Math.min(100, Math.round((totalClasses / 30) * 100)) : 0;

  // Chart data from attendance logs (Last 7 days)
  const chartData = useMemo(() => {
    const days = [];
    for (let i = 6; i >= 0; i--) {
      const d = new Date();
      d.setDate(d.getDate() - i);
      const iso = d.toISOString().split('T')[0];
      const count = attendanceLogs.filter(log => log.date === iso).length;
      days.push({
        date: d.toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric' }),
        count,
        fullDate: iso
      });
    }
    return days;
  }, [attendanceLogs]);

  // Badges for MilestoneTracker
  const unlockedBadges = [
    totalClasses >= 10 ? '10_class' : '',
    totalClasses >= 50 ? 'half_century' : '',
    totalClasses >= 100 ? 'century' : '',
    currentStreak >= 3 ? 'fire' : '',
  ].filter(Boolean);

  if (!memberInfo) {
    return (
      <div className="member-dashboard-empty-state">
        <div className="empty-card-inner">
          <div className="empty-icon-wrap">
            <Sparkles size={36} color="#7C8B56" />
          </div>
          <h2>Welcome to Samyuktha Yoga</h2>
          <p>No active member profile is linked to your current session. If you are an administrator, please add a member in the Membership section to explore the portal.</p>
        </div>
      </div>
    );
  }

  return (
    <div className="member-portal-wrapper">
      {/* Toast Alert */}
      {toastMessage && (
        <div className="boutique-toast">
          <Sparkles size={16} />
          <span>{toastMessage}</span>
        </div>
      )}

      {/* Main Content Sections */}
      <main className="member-dashboard-main">
        {/* Member Welcome & Subscription Card (Full Top) */}
        {memberInfo?.name && (
          <div className="premium-welcome-card" style={{ marginBottom: '20px' }}>
            <div className="premium-welcome-content">
              <div className="premium-welcome-avatar">
                <User size={24} />
              </div>
              <div className="premium-welcome-details">
                <h3 className="premium-welcome-title">Welcome back, {memberInfo.name}!</h3>
                <div className="premium-subscription-status">
                  {daysUntilExpiry !== null && daysUntilExpiry !== undefined ? (
                    <div className="premium-subscription-info">
                      <span className="premium-subscription-label">Subscription</span>
                      <div className="premium-subscription-details">
                        <span className="premium-days-left">
                          {daysUntilExpiry > 0 ? `${daysUntilExpiry} days left` : 'Expired'}
                        </span>
                        {memberInfo.plan && <span className="premium-plan-name">• {memberInfo.plan}</span>}
                      </div>
                      {daysUntilExpiry !== null && (
                        <div className="premium-subscription-progress">
                          <div
                            className="premium-progress-fill"
                            style={{
                              width: `${Math.max(0, Math.min(100, (daysUntilExpiry / 30) * 100))}%`,
                              backgroundColor: daysUntilExpiry <= 7 ? 'var(--danger)' : 'var(--success)'
                            }}
                          ></div>
                        </div>
                      )}
                    </div>
                  ) : (
                    <div className="premium-no-subscription">
                      <span className="premium-subscription-label">No active subscription</span>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        )}

        {/* Metrics Cards */}
        <section className="glanceable-metrics-grid">
          {/* Card 1: Total Completed Classes */}
          <div className="metric-tile card-sage">
            <div className="metric-icon-wrap">
              <CalendarCheck size={22} />
            </div>
            <div className="metric-data">
              <span className="metric-val">{totalClasses}</span>
              <span className="metric-lbl">Total Sessions</span>
            </div>
            <div className="metric-foot">
              <TrendingUp size={14} />
              <span>On track for monthly goal</span>
            </div>
          </div>

          {/* Card 2: Sadhana Streak */}
          <div className="metric-tile card-terracotta">
            <div className="metric-icon-wrap fire-icon">
              <Flame size={22} />
            </div>
            <div className="metric-data">
              <span className="metric-val">{currentStreak} <span className="val-unit">Days</span></span>
              <span className="metric-lbl">Active Streak</span>
            </div>
            <div className="metric-foot">
              <span>🔥 {currentStreak >= 3 ? 'Powerful momentum!' : 'Practice consistently'}</span>
            </div>
          </div>

          {/* Card 3: Attendance Consistency */}
          <div className="metric-tile card-gold">
            <div className="metric-icon-wrap">
              <Activity size={22} />
            </div>
            <div className="metric-data">
              <span className="metric-val">{attendanceRate}%</span>
              <span className="metric-lbl">Consistency Rate</span>
            </div>
            <div className="metric-foot">
              <CheckCircle size={14} />
              <span>Last 30 days active</span>
            </div>
          </div>

          {/* Card 4: Membership Runway */}
          <div className="metric-tile card-stone">
            <div className="metric-icon-wrap">
              <Clock size={22} />
            </div>
            <div className="metric-data">
              <span className="metric-val">{daysUntilExpiry !== null ? daysUntilExpiry : 'Ongoing'}</span>
              <span className="metric-lbl">Days Remaining</span>
            </div>
            <div className="metric-foot">
              {daysUntilExpiry !== null && daysUntilExpiry <= 7 ? (
                <span style={{ color: '#DC2626', fontWeight: 600 }}>⚠️ Renewal recommended</span>
              ) : (
                <span>✓ All studio access active</span>
              )}
            </div>
          </div>
        </section>

        {/* Attendance: Chart & History */}
        <section id="attendance-section" className="attendance-analytics-row">
          {/* Left: Attendance Trend Chart */}
          <div className="boutique-card chart-container-card">
            <div className="card-headline-row">
              <div>
                <h3 className="card-title">
                  <BarChart3 size={18} color="#7C8B56" /> Weekly Attendance Trend
                </h3>
                <span className="card-subtitle">Daily practice distribution over the past 7 days</span>
              </div>
            </div>
            <div className="chart-wrapper">
              <ResponsiveContainer width="100%" height={260}>
                <AreaChart data={chartData} margin={{ top: 15, right: 15, left: -20, bottom: 0 }}>
                  <defs>
                    <linearGradient id="sageGradient" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="5%" stopColor="#7C8B56" stopOpacity={0.35} />
                      <stop offset="95%" stopColor="#7C8B56" stopOpacity={0.0} />
                    </linearGradient>
                  </defs>
                  <CartesianGrid strokeDasharray="3 3" stroke="#F0EDE7" vertical={false} />
                  <XAxis dataKey="date" stroke="#A8A29E" fontSize={12} tickLine={false} />
                  <YAxis stroke="#A8A29E" fontSize={12} allowDecimals={false} tickLine={false} axisLine={false} />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: '#FFFFFF',
                      border: '1px solid #E7E3DC',
                      borderRadius: '12px',
                      boxShadow: '0 8px 24px rgba(28, 25, 23, 0.12)',
                      padding: '10px 14px'
                    }}
                    formatter={(value: any) => [`${value} Class(es)`, 'Attendance']}
                  />
                  <Area
                    type="monotone"
                    dataKey="count"
                    stroke="#7C8B56"
                    strokeWidth={3}
                    fillOpacity={1}
                    fill="url(#sageGradient)"
                    activeDot={{ r: 6, fill: '#5F6E3B', stroke: '#FFFFFF', strokeWidth: 2 }}
                  />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          </div>

          {/* Right: Recent Attendance Records */}
          <div className="boutique-card attendance-history-card">
            <div className="card-headline-row">
              <div>
                <h3 className="card-title">
                  <CalendarCheck size={18} color="#7C8B56" /> Recent Check-Ins
                </h3>
                <span className="card-subtitle">Verified studio attendance on record</span>
              </div>
            </div>
            <div className="recent-log-list">
              {attendanceLogs.length > 0 ? (
                attendanceLogs.slice(0, 6).map((log, i) => (
                  <div key={log.id || i} className="log-row-item">
                    <div className="log-date-badge">
                      <span className="day-num">{new Date(log.date).getDate()}</span>
                      <span className="month-str">{new Date(log.date).toLocaleDateString('en-IN', { month: 'short' })}</span>
                    </div>
                    <div className="log-detail-col">
                      <span className="class-title">{log.classType || 'General Yoga Practice'}</span>
                      <span className="time-sub">
                        <Clock size={12} /> {log.time || 'Morning Session'}
                      </span>
                    </div>
                    <div className="log-status-pill">
                      <CheckCircle size={14} /> Attended
                    </div>
                  </div>
                ))
              ) : (
                <div className="empty-log-state">
                  <Activity size={28} color="#A8A29E" />
                  <p>No attendance recorded yet. Scan your digital key at the studio desk to mark check-in.</p>
                </div>
              )}
            </div>
          </div>
        </section>

        {/* Milestones: Yogic Journey & Achievements */}
        <section id="milestones-section" className="boutique-milestones-wrapper">
          <MilestoneTracker
            totalClasses={totalClasses}
            currentStreak={currentStreak}
            attendanceRate={attendanceRate}
            unlockedBadges={unlockedBadges}
          />
        </section>

        {/* Packages: Available Packages & Privileges */}
        <section id="packages-section" className="boutique-packages-section">
          <div className="section-head-bar">
            <div>
              <h3 className="section-title">
                <Tag size={20} color="#7C8B56" /> Sanctuary Membership Packages & Perks
              </h3>
              <span className="section-desc">Exclusive benefits, renewal rates & complimentary access</span>
            </div>
          </div>

          <div className="packages-boutique-grid">
            {availablePackages.length > 0 ? (
              availablePackages.map(pkg => (
                <div key={pkg.id} className="pkg-luxury-card">
                  <div className="pkg-head">
                    <h4 className="pkg-title">{pkg.name}</h4>
                    <div className="pkg-pricing">
                      {(() => {
                        const disc = pkg.discountedPrice || pkg.discounted_price;
                        if (disc && String(disc) !== String(pkg.price)) {
                          return (
                            <>
                              <span className="pkg-price-now">₹{disc}</span>
                              <span className="pkg-price-old">₹{pkg.price}</span>
                            </>
                          );
                        }
                        return <span className="pkg-price-now">₹{pkg.price || '4,500'}</span>;
                      })()}
                    </div>
                  </div>

                  <div className="pkg-meta-tags">
                    <span className="tag-pill">{pkg.type || 'Unlimited Sadhana'}</span>
                    <span className="tag-pill">{pkg.duration || 'Monthly'}</span>
                  </div>

                  {pkg.description && (
                    <div className="pkg-perks-list">
                      {pkg.description.split('\n').filter(Boolean).map((line: string, idx: number) => (
                        <div key={idx} className="perk-bullet">
                          <span className="bullet-leaf">🌿</span>
                          <span>{line.replace(/^[•\-]\s*/, '')}</span>
                        </div>
                      ))}
                    </div>
                  )}

                  <div className="pkg-card-foot">
                    <button
                      type="button"
                      className="pkg-action-btn"
                      onClick={() => showToast(`Inquiry sent for ${pkg.name}. The studio concierge will connect with you! 📞`)}
                    >
                      Inquire / Renew Plan
                      <ChevronRight size={15} />
                    </button>
                  </div>
                </div>
              ))
            ) : (
              <div className="empty-class-state">
                <p>Membership packages are currently managed directly by our studio concierge desk.</p>
              </div>
            )}
          </div>
        </section>
      </main>
    </div>
  );
};

export default MemberDashboard;

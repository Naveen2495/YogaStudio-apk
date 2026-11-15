import React, { useState, useEffect, useCallback } from 'react';
import { UserCheck, CalendarDays, TrendingUp, UserPlus, ClipboardList, Zap, RefreshCw } from 'lucide-react';
import './Dashboard.css';
import FinanceRevenue from './FinanceRevenue';
import { getLocalStorage, onFirebaseUpdate, fetchCollectionFromFirebase } from '../lib/storageSync';

// Helper function to parse trial dates in various formats
const parseTrialDate = (dateStr: string): Date | null => {
  if (!dateStr) return null;
  
  // Try parsing as ISO format (YYYY-MM-DD)
  const isoDate = new Date(dateStr);
  if (!isNaN(isoDate.getTime())) return isoDate;
  
  // Try parsing as DD-MMM-YYYY format (e.g., "26-Mar-2026")
  const parts = dateStr.split('-');
  if (parts.length === 3) {
    const day = parseInt(parts[0], 10);
    const monthStr = parts[1];
    const year = parseInt(parts[2], 10);
    
    const monthMap: Record<string, number> = {
      'Jan': 0, 'Feb': 1, 'Mar': 2, 'Apr': 3, 'May': 4, 'Jun': 5,
      'Jul': 6, 'Aug': 7, 'Sep': 8, 'Oct': 9, 'Nov': 10, 'Dec': 11
    };
    
    if (monthMap[monthStr] !== undefined) {
      return new Date(year, monthMap[monthStr], day);
    }
  }
  
  // Try parsing as DD/MM/YYYY or other common formats
  const fallback = new Date(dateStr);
  return isNaN(fallback.getTime()) ? null : fallback;
};

const Dashboard: React.FC = () => {
  const [stats, setStats] = useState({ attendance: 0, members: 0, trialsToday: 0, totalLeads: 0 });
  const [recentLogs, setRecentLogs] = useState<any[]>([]);
  const [upcomingTrials, setUpcomingTrials] = useState<any[]>([]);
  const [isRefreshing, setIsRefreshing] = useState(false);

  const loadStats = useCallback(() => {
    const attendanceRaw = getLocalStorage<any[]>('samyuktha_attendance', []);
    const membersRaw = getLocalStorage<any[]>('samyuktha_members', []);
    const leadsRaw = getLocalStorage<any[]>('samyuktha_leads', []);

    const attendance = Array.isArray(attendanceRaw) ? attendanceRaw : [];
    const members = Array.isArray(membersRaw) ? membersRaw : [];
    const leads = Array.isArray(leadsRaw) ? leadsRaw : [];

    const today = new Date();
    const todayStrIn = today.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }).replace(/ /g, '-');
    const todayStrIso = today.toISOString().split('T')[0];

    const attendanceToday = attendance.filter((log: any) => log.date === todayStrIso);
    const activeMembersCount = members.filter((m: any) => m.status === 'Active').length;
    const trialsTodayCount = Array.isArray(leads) ? leads.filter((l: any) =>
      l.trialDate === todayStrIn || l.trialDate === todayStrIso
    ).length : 0;

    setStats({
      attendance: attendanceToday.length,
      members: activeMembersCount,
      trialsToday: trialsTodayCount,
      totalLeads: Array.isArray(leads) ? leads.length : 0
    });

    const sortedAttendance = [...attendance].filter((log: any) => log.date === todayStrIso).reverse();
    setRecentLogs(sortedAttendance.slice(0, 5));

    if (Array.isArray(leads)) {
      const today = new Date();
      today.setHours(0, 0, 0, 0);
      
      const upcomingTrialsList = [...leads]
        .filter((l: any) => {
          if (!l.trialDate) return false;
          const trialDate = parseTrialDate(l.trialDate);
          if (!trialDate) return false;
          
          trialDate.setHours(0, 0, 0, 0);
          return trialDate >= today;
        })
        .sort((a, b) => {
          const dateA = parseTrialDate(a.trialDate);
          const dateB = parseTrialDate(b.trialDate);
          if (!dateA || !dateB) return 0;
          return dateA.getTime() - dateB.getTime();
        })
        .slice(0, 5);
      
      setUpcomingTrials(upcomingTrialsList);
    }
  }, []);

  const handleRefresh = useCallback(async () => {
    setIsRefreshing(true);
    try {
      await Promise.all([
        fetchCollectionFromFirebase('samyuktha_members', []),
        fetchCollectionFromFirebase('samyuktha_attendance', []),
        fetchCollectionFromFirebase('samyuktha_leads', []),
      ]);
    } catch {
      // ignore
    }
    loadStats();
    setTimeout(() => setIsRefreshing(false), 600);
  }, [loadStats]);

  useEffect(() => {
    // Initial active AJAX load on mount
    void handleRefresh();

    // Listen for Firebase data updates
    const unsubscribeFirebase = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_members' || event.key === 'samyuktha_attendance' || event.key === 'samyuktha_leads') {
        loadStats();
      }
    });

    // Listen for attendance changes from Attendance page (same-tab sync)
    const handleAttendanceChanged = () => loadStats();
    window.addEventListener('attendance-changed', handleAttendanceChanged);

    window.addEventListener('storage', loadStats);
    window.addEventListener('supabase-storage-update', loadStats);
    return () => {
      window.removeEventListener('storage', loadStats);
      window.removeEventListener('supabase-storage-update', loadStats);
      window.removeEventListener('attendance-changed', handleAttendanceChanged);
      unsubscribeFirebase();
    };
  }, [loadStats, handleRefresh]);

  return (
    <div className="page-container" style={{ paddingLeft: '20px', paddingRight: '20px', backgroundColor: '#f7f2ee' }}>
      <div className="page-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div>
          <h1
            className="page-title"
            style={{
              textAlign: 'center',
              fontWeight: 'bold',
              fontSize: '20.95px',
              marginLeft: '5px',
              marginRight: '5px',
              marginTop: '5px',
              marginBottom: '5px'
            }}
          >
            Studio Dashboard
          </h1>
          <p className="page-subtitle" style={{ textAlign: 'center' }}>
            Welcome back! Here is your studio overview for {new Date().toLocaleDateString('en-IN', { day: 'numeric', month: 'long', year: 'numeric' })}.
          </p>
        </div>
        <button
          className="btn-secondary"
          onClick={handleRefresh}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '0.4rem',
            whiteSpace: 'nowrap',
            height: '30px',
            fontSize: '12px',
            paddingTop: '0px',
            paddingBottom: '0px'
          }}
        >
          <RefreshCw size={14} className={isRefreshing ? 'spin' : ''} />
          Refresh
        </button>
      </div>

      <div className="grid-cards">
        <div className="dashboard-card glass-panel highlight-blue">
          <div className="card-header">
            <div className="card-icon" style={{ background: 'rgba(59, 130, 246, 0.15)', color: '#3B82F6' }}>
              <UserCheck size={24} />
            </div>
            <div className="card-trend positive">
              <TrendingUp size={16} />
              <span>Live</span>
            </div>
          </div>
          <div className="card-body">
            <h3>{stats.attendance}</h3>
            <p style={{ fontSize: '16px' }}>Member Attendance</p>
          </div>
        </div>

        <div className="dashboard-card glass-panel highlight-green">
          <div className="card-header">
            <div className="card-icon" style={{ background: 'rgba(34, 197, 94, 0.15)', color: '#22C55E' }}>
              <Zap size={24} />
            </div>
          </div>
          <div className="card-body">
            <h3>{stats.trialsToday}</h3>
            <p style={{ fontSize: '16px' }}>Trial Bookings Today</p>
          </div>
        </div>

        <div className="dashboard-card glass-panel highlight-purple">
          <div className="card-header">
            <div className="card-icon" style={{ background: 'rgba(168, 85, 247, 0.15)', color: '#A855F7' }}>
              <UserPlus size={24} />
            </div>
          </div>
          <div className="card-body">
            <h3>{stats.totalLeads}</h3>
            <p style={{ fontSize: '16px' }}>Total Leads (Database)</p>
          </div>
        </div>
      </div>

      <div className="dashboard-content dashboard-rearranged">
        <div className="recent-activity glass-panel">
          <div className="d-flex justify-between align-center border-bottom pb-3 mb-3">
            <h3 className="section-title" style={{ margin: 0 }}>Latest Check-ins</h3>
            <ClipboardList size={18} className="text-muted" />
          </div>
          <div className="activity-list">
            {recentLogs.length > 0 ? recentLogs.map((log: any) => (
              <div key={log.id} className="activity-item">
                <div className="activity-avatar">{log.name?.charAt(0) || 'U'}</div>
                <div className="activity-details">
                  <h4>{log.name}</h4>
                  <p className="text-muted text-xs">Arrived at {log.time}</p>
                </div>
                <div className="status-dot"></div>
              </div>
            )) : <p className="empty-msg">No activity recorded today.</p>}
          </div>
        </div>
        
        <div className="upcoming-classes glass-panel">
          <div className="d-flex justify-between align-center border-bottom pb-3 mb-3">
            <h3 className="section-title" style={{ margin: 0 }}>Upcoming Trials</h3>
            <CalendarDays size={18} className="text-muted" />
          </div>
          <div className="class-list">
            {upcomingTrials.length > 0 ? upcomingTrials.map((trial: any) => {
              const fullName = `${trial.firstName || ''} ${trial.lastName || ''}`.trim() || 'Unknown';
              const timing = trial.trialTime || trial.preferredTiming || 'TBD';
              const experience = trial.yogaExperience || trial.experienceLevel || 'TBD';
              return (
                <div key={trial.id} className="class-item trial-item">
                  <div className="class-time">{timing}</div>
                  <div className="class-info">
                    <h4>{fullName}</h4>
                    <p>Date: {trial.trialDate}</p>
                  </div>
                  <div className="trial-badge">{experience.split(' ')[0] || 'TBD'}</div>
                </div>
              );
            }) : (
              <div className="text-center py-5">
                <p className="empty-msg">No trials scheduled soon.</p>
              </div>
            )}
          </div>
        </div>
      </div>

      <FinanceRevenue />
    </div>
  );
};

export default Dashboard;

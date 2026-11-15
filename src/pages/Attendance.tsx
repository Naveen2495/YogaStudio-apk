import React, { useState, useEffect } from 'react';
import { Search, Download, Plus, X, Clock, CalendarCheck, Calendar, User, Sparkles, CheckCircle2, ArrowUp, ArrowDown } from 'lucide-react';
import { getUpcomingClasses } from '../lib/classUtils';
import { getLocalStorage, setLocalStorage, onFirebaseUpdate, fetchCollectionFromFirebase, deleteDocFromFirebase } from '../lib/storageSync';
import './Attendance.css';
import './Membership.css';

const defaultLogs: any[] = [];

type AttendanceFilter = 'Daily' | 'Weekly' | 'Monthly' | 'Quarterly' | 'Yearly';

const Attendance: React.FC = () => {
  const todayStr = new Date().toISOString().split('T')[0];
  const { yesterdayStr, twoDaysAgoStr } = React.useMemo(() => {
    const today = new Date();
    const yDate = new Date(today);
    yDate.setDate(today.getDate() - 1);
    const d2Date = new Date(today);
    d2Date.setDate(today.getDate() - 2);
    return {
      yesterdayStr: yDate.toISOString().split('T')[0],
      twoDaysAgoStr: d2Date.toISOString().split('T')[0]
    };
  }, []);

  const [date, setDate] = useState(todayStr);
  const [filterType, setFilterType] = useState<AttendanceFilter>('Daily');
  const [sortOrder, setSortOrder] = useState<'desc' | 'asc'>('desc');
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [manualDate, setManualDate] = useState(todayStr);
  const [manualTime, setManualTime] = useState(() => {
    const now = new Date();
    return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
  });
  const [newLog, setNewLog] = useState({ name: '', type: 'Member', classType: '' });
  const [selectedMembers, setSelectedMembers] = useState<any[]>([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [scheduledClasses, setScheduledClasses] = useState<any[]>([]);

  const [members, setMembers] = useState<any[]>(() => {
    const saved = getLocalStorage<any[]>('samyuktha_members', []);
    return Array.isArray(saved) ? saved : [];
  });
  const safeMembers = Array.isArray(members) ? members : [];
  const activeMembers = safeMembers.filter(m => m && m.status === 'Active');

  const [attendanceLogs, setAttendanceLogs] = useState<any[]>(() => {
    const saved = getLocalStorage<any[]>('samyuktha_attendance', defaultLogs);
    return Array.isArray(saved) ? saved : defaultLogs;
  });

  const [error, setError] = useState('');
  const isInitialMount = React.useRef(true);

  useEffect(() => {
    // Active on-mount fetch via AJAX
    fetchCollectionFromFirebase('samyuktha_members', []).then(data => {
      if (Array.isArray(data) && data.length > 0) {
        setMembers(prev => {
          return data.map((remoteItem: any) => {
            const localMatch = prev.find((p: any) => String(p.id) === String(remoteItem.id));
            if (!remoteItem.photo && localMatch?.photo) {
              return { ...remoteItem, photo: localMatch.photo };
            }
            return remoteItem;
          });
        });
      }
    }).catch(() => {});
    fetchCollectionFromFirebase('samyuktha_attendance', []).then(data => {
      if (Array.isArray(data) && data.length > 0) setAttendanceLogs(data);
    }).catch(() => {});
  }, []);

  useEffect(() => {
    const handleStorageChange = () => {
      const savedMembers = getLocalStorage<any[]>('samyuktha_members', []);
      if (Array.isArray(savedMembers)) setMembers(savedMembers);
      const savedAttendance = getLocalStorage<any[]>('samyuktha_attendance', defaultLogs);
      if (Array.isArray(savedAttendance)) setAttendanceLogs(savedAttendance);
    };

    // Listen for Firebase data updates
    const unsubscribeFirebase = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_members') {
        const incoming = Array.isArray(event.data) ? (event.data as any[]) : [];
        setMembers(prev => {
          return incoming.map((remoteItem: any) => {
            const localMatch = prev.find((p: any) => String(p.id) === String(remoteItem.id));
            if (!remoteItem.photo && localMatch?.photo) {
              return { ...remoteItem, photo: localMatch.photo };
            }
            return remoteItem;
          });
        });
      } else if (event.key === 'samyuktha_attendance') {
        setAttendanceLogs(Array.isArray(event.data) ? (event.data as any[]) : defaultLogs);
      }
    });

    window.addEventListener('storage', handleStorageChange);
    window.addEventListener('supabase-storage-update', handleStorageChange);
    
    return () => {
      window.removeEventListener('storage', handleStorageChange);
      window.removeEventListener('supabase-storage-update', handleStorageChange);
      unsubscribeFirebase();
    };
  }, []);

  useEffect(() => {
    if (isInitialMount.current) {
      isInitialMount.current = false;
      return;
    }
    setLocalStorage('samyuktha_attendance', attendanceLogs);
    window.dispatchEvent(new CustomEvent('attendance-changed'));
  }, [attendanceLogs]);

  // Auto-select class type when modal opens
  useEffect(() => {
    if (isModalOpen) {
      const classes = getUpcomingClasses();
      setScheduledClasses(classes);
      
      // Auto-select class type based on current day and time
      const now = new Date();
      const currentDay = now.toLocaleDateString('en-US', { weekday: 'long' });
      const currentTime = now.getHours() * 60 + now.getMinutes(); // minutes since midnight
      
      // Find classes happening now or soon
      const currentClass = classes.find(cls => {
        if (cls.day !== currentDay) return false;
        
        const [startHour, startMin] = cls.startTime.split(':').map(Number);
        const [endHour, endMin] = cls.endTime.split(':').map(Number);
        const startMinutes = startHour * 60 + startMin;
        const endMinutes = endHour * 60 + endMin;
        
        // Class is happening now (within 30 minutes before start to end)
        return currentTime >= startMinutes - 30 && currentTime <= endMinutes;
      });
      
      if (currentClass) {
        setNewLog(prev => ({ ...prev, classType: currentClass.classType }));
      } else if (classes.length > 0) {
        // Default to first class type if no current class
        setNewLog(prev => ({ ...prev, classType: classes[0].classType }));
      } else {
        setNewLog(prev => ({ ...prev, classType: '' }));
      }
    }
  }, [isModalOpen]);

  const handleOpenModal = (presetDate?: string) => {
    setError('');
    const targetDate = presetDate || date || todayStr;
    setManualDate(targetDate);
    const now = new Date();
    setManualTime(`${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`);
    setIsModalOpen(true);
  };

  const handleManualCheckIn = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    
    if (selectedMembers.length === 0 && !newLog.name) {
      setError('Please select at least one member or enter a name.');
      return;
    }

    const format12Hour = (time24: string) => {
      if (!time24) return new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
      const [hStr, mStr] = time24.split(':');
      let h = parseInt(hStr, 10);
      const m = mStr || '00';
      const ampm = h >= 12 ? 'PM' : 'AM';
      h = h % 12 || 12;
      return `${h}:${m} ${ampm}`;
    };

    const formattedTime = format12Hour(manualTime);
    const entryDate = manualDate || date || todayStr;
    const isPast = entryDate < todayStr;
    const entryMethod = isPast ? 'Past Date Entry' : 'Manual';

    const newEntries: any[] = [];
    const duplicateMembers: string[] = [];

    // Check for existing attendance for each selected member on the same date
    selectedMembers.forEach((m, idx) => {
      const alreadyAttended = attendanceLogs.some(log =>
        log.name === m.name && log.date === entryDate
      );
      if (alreadyAttended) {
        duplicateMembers.push(m.name);
      } else {
        newEntries.push({
          id: Date.now() + idx + Math.floor(Math.random() * 1000),
          name: m.name,
          photo: m.photo || null,
          type: 'Member',
          classType: newLog.classType || 'General Yoga',
          time: formattedTime,
          date: entryDate,
          status: 'Present',
          method: entryMethod
        });
      }
    });

    // Check for duplicate for manual name entry
    if (newLog.name) {
      const alreadyAttended = attendanceLogs.some(log =>
        log.name === newLog.name && log.date === entryDate
      );
      if (alreadyAttended) {
        duplicateMembers.push(newLog.name);
      } else {
        newEntries.push({
          id: Date.now() + selectedMembers.length + Math.floor(Math.random() * 1000) + 1,
          name: newLog.name,
          photo: null,
          type: newLog.type || 'Visitor',
          classType: newLog.classType || 'General Yoga',
          time: formattedTime,
          date: entryDate,
          status: 'Present',
          method: entryMethod
        });
      }
    }

    // If there are duplicates, show error but still add non-duplicate entries
    if (duplicateMembers.length > 0) {
      setError(`The following members already have attendance recorded for ${entryDate}: ${duplicateMembers.join(', ')}. They will not be added again.`);
    }

    // Only add non-duplicate entries
    if (newEntries.length > 0) {
      const updated = [...newEntries, ...attendanceLogs];
      setAttendanceLogs(updated);
      setLocalStorage('samyuktha_attendance', updated);
      window.dispatchEvent(new CustomEvent('attendance-changed'));
      // Automatically focus table view on the date logged
      setDate(entryDate);
    }

    // Close modal only if no duplicates or after showing error
    if (duplicateMembers.length === 0 || newEntries.length === 0) {
      setIsModalOpen(false);
      setNewLog({ name: '', type: 'Member', classType: '' });
      setSelectedMembers([]);
    }
  };

  const handleRemoveLog = async (id: number) => {
    const updated = attendanceLogs.filter(log => String(log.id) !== String(id));
    setAttendanceLogs(updated);
    setLocalStorage('samyuktha_attendance', updated);
    window.dispatchEvent(new CustomEvent('attendance-changed'));
    await deleteDocFromFirebase('samyuktha_attendance', id);
  };

  const filteredLogs = attendanceLogs.filter(log => {
    const logDate = new Date(log.date || date);
    const selectedDate = new Date(date);
    
    // Search match
    const searchMatch = (log.name || '').toLowerCase().includes(searchQuery.toLowerCase());
    if (!searchMatch) return false;

    if (filterType === 'Daily') {
      return (log.date || '') === date;
    } else if (filterType === 'Weekly') {
      const diff = (selectedDate.getTime() - logDate.getTime()) / (1000 * 3600 * 24);
      return diff >= 0 && diff <= 7;
    } else if (filterType === 'Monthly') {
      return logDate.getMonth() === selectedDate.getMonth() && logDate.getFullYear() === selectedDate.getFullYear();
    } else if (filterType === 'Quarterly') {
      const logQuarter = Math.floor(logDate.getMonth() / 3);
      const selQuarter = Math.floor(selectedDate.getMonth() / 3);
      return logQuarter === selQuarter && logDate.getFullYear() === selectedDate.getFullYear();
    } else if (filterType === 'Yearly') {
      return logDate.getFullYear() === selectedDate.getFullYear();
    }
    return true;
  });

  const parseDateTimeToMs = (dateStr?: string, timeStr?: string): number => {
    if (!dateStr) return 0;
    const baseDate = new Date(dateStr);
    if (isNaN(baseDate.getTime())) return 0;

    if (!timeStr) return baseDate.getTime();

    let hours = 0;
    let minutes = 0;
    const cleanTime = timeStr.trim();
    const is12Hour = /pm|am/i.test(cleanTime);
    
    if (is12Hour) {
      const parts = cleanTime.split(/[:\s]+/);
      hours = parseInt(parts[0], 10) || 0;
      minutes = parseInt(parts[1], 10) || 0;
      const ampm = (parts[2] || '').toLowerCase();
      if (ampm === 'pm' && hours < 12) hours += 12;
      if (ampm === 'am' && hours === 12) hours = 0;
    } else {
      const parts = cleanTime.split(':');
      hours = parseInt(parts[0], 10) || 0;
      minutes = parseInt(parts[1], 10) || 0;
    }

    baseDate.setHours(hours, minutes, 0, 0);
    return baseDate.getTime();
  };

  const sortedLogs = [...filteredLogs].sort((a, b) => {
    const timeA = parseDateTimeToMs(a.date, a.time);
    const timeB = parseDateTimeToMs(b.date, b.time);
    return sortOrder === 'desc' ? timeB - timeA : timeA - timeB;
  });

  const formatDisplayDate = (dStr: string) => {
    if (!dStr) return '';
    try {
      const parts = dStr.split('-');
      if (parts.length === 3) {
        const year = parseInt(parts[0], 10);
        const month = parseInt(parts[1], 10) - 1;
        const day = parseInt(parts[2], 10);
        const d = new Date(year, month, day);
        return d.toLocaleDateString('en-US', {
          weekday: 'short',
          day: '2-digit',
          month: 'short',
          year: 'numeric'
        });
      }
      return dStr;
    } catch {
      return dStr;
    }
  };

  const formatShortDate = (dStr: string) => {
    if (!dStr) return '';
    try {
      const parts = dStr.split('-');
      if (parts.length === 3) {
        const year = parseInt(parts[0], 10);
        const month = parseInt(parts[1], 10) - 1;
        const day = parseInt(parts[2], 10);
        const d = new Date(year, month, day);
        return d.toLocaleDateString('en-US', {
          day: '2-digit',
          month: 'short',
          year: 'numeric'
        });
      }
      return dStr;
    } catch {
      return dStr;
    }
  };

  const groupedLogs = React.useMemo(() => {
    const map = new Map<string, any[]>();
    for (const log of sortedLogs) {
      const d = log.date || date || todayStr;
      if (!map.has(d)) {
        map.set(d, []);
      }
      map.get(d)!.push(log);
    }
    return Array.from(map.entries());
  }, [sortedLogs, date, todayStr]);

  const handleExportCSV = () => {
    if (sortedLogs.length === 0) {
      alert('No attendance records found to export for this period.');
      return;
    }
    const headers = ['Member Name', 'Date', 'Time', 'Class Type', 'Type', 'Method', 'Status'];
    const rows = sortedLogs.map(log => [
      `"${(log.name || '').replace(/"/g, '""')}"`,
      `"${log.date || ''}"`,
      `"${log.time || ''}"`,
      `"${(log.classType || '').replace(/"/g, '""')}"`,
      `"${log.type || 'Member'}"`,
      `"${log.method || 'Manual'}"`,
      `"${log.status || 'Present'}"`
    ]);
    const csvContent = 'data:text/csv;charset=utf-8,' + [headers.join(','), ...rows.map(e => e.join(','))].join('\n');
    const encodedUri = encodeURI(csvContent);
    const link = document.createElement('a');
    link.setAttribute('href', encodedUri);
    link.setAttribute('download', `attendance_logs_${filterType.toLowerCase()}_${date}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <div className="page-container attendance-page">
      <div className="page-header d-flex justify-between align-center">
        <div className="page-header-text">
          <h1 className="page-title">Log attendance</h1>
          <p className="page-subtitle">Showing {sortedLogs.length} attendees for the selected period.</p>
        </div>
        <div className="header-actions">
          <button
            type="button"
            className="btn-secondary"
            onClick={handleExportCSV}
          >
            <Download size={16} /> Export
          </button>
          <button
            type="button"
            className="btn-primary"
            onClick={() => handleOpenModal(date || todayStr)}
          >
            <Plus size={16} /> Log Attendance
          </button>
        </div>
      </div>

      <div className="attendance-filters-row glass-panel">
        <div className="search-bar inline">
          <Search size={18} className="search-icon" />
          <input 
            type="text" 
            placeholder="Search by name..." 
            className="search-input" 
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
          />
        </div>
        
        <div className="attendance-filters-controls">
          <div className="filter-pill-container">
            {(['Daily', 'Weekly', 'Monthly', 'Quarterly', 'Yearly'] as AttendanceFilter[]).map(f => (
              <button 
                key={f} 
                type="button"
                className={`filter-pill ${filterType === f ? 'active' : ''}`}
                onClick={() => setFilterType(f)}
              >
                {f}
              </button>
            ))}
          </div>
          <div className="date-picker-group">
            <label htmlFor="ref-date-picker">Reference Date:</label>
            <input 
              id="ref-date-picker"
              type="date" 
              className="input-field" 
              value={date}
              onChange={(e) => setDate(e.target.value)}
            />
          </div>
        </div>
      </div>

      <div className="data-table-container glass-panel">
        <table className="data-table">
          <thead>
            <tr>
              <th>Member</th>
              <th 
                onClick={() => setSortOrder(prev => (prev === 'desc' ? 'asc' : 'desc'))}
                style={{ cursor: 'pointer', userSelect: 'none' }}
                title={`Sort by Date & Time (${sortOrder === 'desc' ? 'Descending (Newest first)' : 'Ascending (Oldest first)'})`}
              >
                <div style={{ display: 'inline-flex', alignItems: 'center', gap: '5px' }}>
                  <span>Date & Time</span>
                  {sortOrder === 'desc' ? (
                    <ArrowDown size={14} style={{ color: '#E65100', strokeWidth: 2.5 }} />
                  ) : (
                    <ArrowUp size={14} style={{ color: '#E65100', strokeWidth: 2.5 }} />
                  )}
                </div>
              </th>
              <th>Type</th>
              <th>Method</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {groupedLogs.map(([dateKey, groupLogs]) => (
              <React.Fragment key={dateKey}>
                <tr className="date-group-row">
                  <td colSpan={6} className="date-group-cell">
                    <div className="date-group-header">
                      <div className="date-group-info">
                        <Calendar size={15} className="date-group-icon" />
                        <span className="date-group-heading">{formatDisplayDate(dateKey)}</span>
                        {dateKey === todayStr && <span className="date-tag-today">Today</span>}
                        {dateKey === yesterdayStr && <span className="date-tag-yesterday">Yesterday</span>}
                      </div>
                      <span className="date-group-badge">
                        {groupLogs.length} {groupLogs.length === 1 ? 'Check-in' : 'Check-ins'}
                      </span>
                    </div>
                  </td>
                </tr>
                {groupLogs.map((log) => {
                  const memberPhoto = log.photo || members.find(m => m.name?.trim().toLowerCase() === log.name?.trim().toLowerCase())?.photo;
                  return (
                    <tr key={log.id} className="attendance-log-row">
                      <td>
                        <div className="member-cell">
                          <div className="member-avatar-xs">
                            {memberPhoto ? <img src={memberPhoto} alt={log.name} /> : (log.name?.charAt(0) || 'M').toUpperCase()}
                          </div>
                          <span className="member-name">{log.name}</span>
                        </div>
                      </td>

                      <td>
                        <div className="time-stack">
                          <span className="time-primary">{log.time || '—'}</span>
                          <span className="date-secondary">{formatShortDate(log.date || dateKey)}</span>
                        </div>
                      </td>
                      <td>
                        <span className={`badge badge-${log.type.toLowerCase().replace(/\s+/g, '-')}`}>
                          {log.type}
                        </span>
                      </td>
                      <td style={{ color: '#7C7267', fontSize: '0.9rem' }}>{log.method}</td>
                      <td>
                        <div className="status-present">
                          <CheckCircle2 size={16} />
                          <span>Present</span>
                        </div>
                      </td>
                      <td>
                        <button className="btn-remove" onClick={() => handleRemoveLog(log.id)}>Remove</button>
                      </td>
                    </tr>
                  );
                })}
              </React.Fragment>
            ))}
          </tbody>
        </table>
        {sortedLogs.length === 0 && (
          <div style={{ padding: '3.5rem', textAlign: 'center', color: 'var(--text-muted)' }}>
            No attendance logs found for this period.
          </div>
        )}
      </div>

      {isModalOpen && (
        <div className="member-sheet-overlay" onClick={() => setIsModalOpen(false)}>
          <div className="member-sheet-card" style={{ maxWidth: '640px', backgroundColor: '#FFFFFF', background: '#FFFFFF', opacity: 1 }} onClick={e => e.stopPropagation()}>
            <div className="member-drag-handle" />

            {/* Header */}
            <div className="member-sheet-header" style={{ backgroundColor: '#FFFFFF', background: '#FFFFFF' }}>
              <div className="member-header-row">
                <div className="member-profile-summary">
                  <div className="member-avatar-badge" style={{ background: 'linear-gradient(135deg, #E65100, #F57C00)', color: '#FFFFFF', overflow: 'hidden' }}>
                    {selectedMembers.length === 1 && selectedMembers[0].photo ? (
                      <img src={selectedMembers[0].photo} alt={selectedMembers[0].name} style={{ width: '100%', height: '100%', borderRadius: '14px', objectFit: 'cover' }} />
                    ) : (
                      <CalendarCheck size={20} />
                    )}
                  </div>
                  <div className="member-headline">
                    <h2 className="member-title-name">
                      {manualDate < todayStr ? 'Log Past Attendance' : 'Manual Check-In'}
                    </h2>
                    <div className="member-sub-meta">
                      {manualDate < todayStr
                        ? 'Record attendance for previous dates and classes'
                        : 'Check-in active members or record a new visitor discovery'}
                    </div>
                  </div>
                </div>

                <button
                  type="button"
                  className="member-close-icon-btn"
                  onClick={() => setIsModalOpen(false)}
                  title="Close"
                  aria-label="Close"
                >
                  <X size={18} />
                </button>
              </div>
            </div>

            <form onSubmit={handleManualCheckIn} style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0 }}>
              <div className="member-sheet-body" style={{ backgroundColor: '#FFFFFF', background: '#FFFFFF' }}>
                {error && (
                  <div className="error-message" style={{ margin: '0 0 1rem', padding: '0.75rem', background: '#FEF2F2', color: '#991B1B', borderRadius: '10px', border: '1px solid #FCA5A5', fontSize: '0.85rem' }}>
                    {error}
                  </div>
                )}

                {/* Section 1: Date & Time Picker */}
                <div className="member-section-card">
                  <div className="member-section-title">
                    <Clock size={14} /> Attendance Date & Class Time
                  </div>

                  <div className="member-grid-2">
                    <div className="member-field-group">
                      <label>Attendance Date *</label>
                      <input 
                        type="date" 
                        className="member-text-input" 
                        value={manualDate}
                        max={todayStr}
                        onChange={e => setManualDate(e.target.value)}
                        required
                      />
                    </div>
                    <div className="member-field-group">
                      <label>Class Time *</label>
                      <input 
                        type="time" 
                        className="member-text-input" 
                        value={manualTime}
                        onChange={e => setManualTime(e.target.value)}
                        required
                      />
                    </div>
                  </div>

                  {/* Quick Presets */}
                  <div style={{ display: 'flex', gap: '8px', alignItems: 'center', marginTop: '10px', flexWrap: 'wrap' }}>
                    <span style={{ fontSize: '0.78rem', color: '#78716C', fontWeight: 600 }}>Quick Presets:</span>
                    {[
                      { label: 'Today', dateVal: todayStr },
                      { label: 'Yesterday', dateVal: yesterdayStr },
                      { label: '2 Days Ago', dateVal: twoDaysAgoStr }
                    ].map(preset => (
                      <button
                        key={preset.label}
                        type="button"
                        className={`boutique-chip ${manualDate === preset.dateVal ? 'active' : ''}`}
                        onClick={() => setManualDate(preset.dateVal)}
                      >
                        {preset.label}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Section 2: Active Member Selection */}
                <div className="member-section-card">
                  <div className="member-section-title">
                    <User size={14} /> Select Active Members
                  </div>

                  <div className="member-selection-grid">
                    {activeMembers.map((m: any) => {
                      const isSelected = selectedMembers.some(sm => sm.id === m.id);
                      return (
                        <div 
                          key={m.id} 
                          className={`member-check-card ${isSelected ? 'selected' : ''}`}
                          onClick={() => {
                            if (isSelected) {
                              setSelectedMembers(selectedMembers.filter(sm => sm.id !== m.id));
                            } else {
                              setSelectedMembers([...selectedMembers, m]);
                            }
                          }}
                        >
                          <div className="member-avatar-md">
                            {m.photo ? <img src={m.photo} alt={m.name} /> : (m.name?.charAt(0) || 'M').toUpperCase()}
                          </div>
                          <span className="member-name-tag">{m.name}</span>
                        </div>
                      );
                    })}
                    {activeMembers.length === 0 && <span className="text-muted" style={{ fontSize: '0.84rem' }}>No active members found.</span>}
                  </div>
                </div>

                {/* Section 3: Manual Visitor Entry */}
                <div className="member-section-card">
                  <div className="member-section-title">
                    <Sparkles size={14} /> Manual Entry (New Discovery)
                  </div>

                  <div className="member-field-group mb-3">
                    <label>Visitor / Walk-In Name</label>
                    <input 
                      type="text" 
                      className="member-text-input" 
                      placeholder="e.g. Ramesh Kumar"
                      value={newLog.name}
                      onChange={e => setNewLog({...newLog, name: e.target.value})}
                    />
                  </div>

                  <div className="member-grid-2">
                    <div className="member-field-group">
                      <label>User Type</label>
                      <select className="member-text-input" value={newLog.type} onChange={e => setNewLog({...newLog, type: e.target.value})}>
                        <option value="Member">Member</option>
                        <option value="Drop-in">Drop-in</option>
                        <option value="Trial">Trial Class</option>
                      </select>
                    </div>
                    <div className="member-field-group">
                      <label>Class Type</label>
                      <select className="member-text-input" value={newLog.classType} onChange={e => setNewLog({...newLog, classType: e.target.value})}>
                        <option value="">Select Class</option>
                        {scheduledClasses.map((cls, idx) => (
                          <option key={idx} value={cls.classType}>{cls.classType}</option>
                        ))}
                      </select>
                    </div>
                  </div>
                </div>
              </div>

              {/* Footer */}
              <div className="member-sheet-footer" style={{ backgroundColor: '#FFFFFF', background: '#FFFFFF' }}>
                <button type="button" className="member-close-secondary-btn" onClick={() => setIsModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="member-primary-btn">
                  <CheckCircle2 size={16} /> Complete Check-In
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default Attendance;

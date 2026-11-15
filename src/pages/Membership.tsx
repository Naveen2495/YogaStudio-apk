import React, { useState, useEffect, useRef, useCallback } from 'react';
import { Search, Plus, Phone, Trash2, X, Pause, Play, Edit2, Upload, Camera, Clock, Calendar, List, Grid, Layout, CalendarCheck, CheckCircle2, User, Sparkles } from 'lucide-react';
import './Membership.css';
import { setLocalStorageAsync, getLocalStorage, getStorageStats, removeLocalStorage, onFirebaseUpdate, deleteDocFromFirebase, fetchCollectionFromFirebase, markMemberAsDeleted } from '../lib/storageSync';

// Helper function to parse trial dates in various formats (same as Dashboard.tsx)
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

interface MemberFormData {
  name: string;
  gender: string;
  age: string;
  mobile: string;
  plan: string;
  startDate: string;
  bodyWeight: string;
  healthConditions: string;
  yogaExperience: string;
  preferredSlot: string;
  customMessage: string;
  photo?: string;
  [key: string]: any; // Allow additional dynamic properties
}

const Membership: React.FC = () => {
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [isTrialPickerOpen, setIsTrialPickerOpen] = useState(false);
  const [isRenewModalOpen, setIsRenewModalOpen] = useState(false);
  const [isDeleteConfirmOpen, setIsDeleteConfirmOpen] = useState(false);
  const [memberToDelete, setMemberToDelete] = useState<any>(null);
  const [editingMemberId, setEditingMemberId] = useState<number | null>(null);
  const [renewingMember, setRenewingMember] = useState<any>(null);
  const [renewData, setRenewData] = useState({ plan: '', startDate: '' });
  
  // Attendance Log modal state
  const [isAttendanceModalOpen, setIsAttendanceModalOpen] = useState(false);
  const [attendanceMember, setAttendanceMember] = useState<any>(null);
  const [attendanceSearchQuery, setAttendanceSearchQuery] = useState('');
  const [allAttendance, setAllAttendance] = useState<any[]>(() => {
    const saved = getLocalStorage<any[]>('samyuktha_attendance', []);
    return Array.isArray(saved) ? saved : [];
  });
  
  const [newMember, setNewMember] = useState<MemberFormData>({
    name: '', gender: 'Female', age: '', mobile: '', plan: '',
    startDate: new Date().toISOString().split('T')[0],
    bodyWeight: '', healthConditions: '', yogaExperience: '',
    preferredSlot: '', customMessage: '', photo: ''
  });
  
  const [filterTab, setFilterTab] = useState('All Members');
  const [searchQuery, setSearchQuery] = useState('');
  const [viewMode, setViewMode] = useState<'grid' | 'list' | 'tiles'>('tiles');
  const [sortBy, setSortBy] = useState<'name' | 'expiry' | 'plan' | 'status'>('name');
  const [sortOrder, setSortOrder] = useState<'asc' | 'desc'>('asc');
  
  const [availablePackages, setAvailablePackages] = useState<any[]>(() => {
    const saved = getLocalStorage('samyuktha_packages', []);
    return Array.isArray(saved) ? saved : [];
  });

  const getEffectivePrice = (pkg: any) => {
    if (!pkg) return '';
    const discounted = pkg.discountedPrice ?? pkg.discounted_price ?? pkg.discount_price ?? pkg.offerPrice ?? pkg.finalPrice;
    if (discounted !== undefined && discounted !== null && discounted !== '' && !isNaN(Number(discounted)) && Number(discounted) > 0) {
      return String(discounted);
    }
    return pkg.price ? String(pkg.price) : '';
  };
  
  const [members, setMembers] = useState<any[]>(() => {
    const saved = getLocalStorage('samyuktha_members', []);
    return Array.isArray(saved) ? saved : [];
  });

  const [currentUser, setCurrentUser] = useState<any>(null);

  const [recentTrials, setRecentTrials] = useState<any[]>([]);
  const [trialSortOrder, setTrialSortOrder] = useState<'asc' | 'desc'>('desc'); // Default: newest first
  const [trialSearchQuery, setTrialSearchQuery] = useState('');

  // Refs to prevent circular state update loops
  const isInitialMount = useRef(true);
  const isSavingRef = useRef(false);
  const membersRef = useRef(members);

  // Keep membersRef in sync with state
  useEffect(() => {
    membersRef.current = members;
  }, [members]);

  // Save members to storage when state changes (skip initial mount to avoid circular writes)
  useEffect(() => {
    if (isInitialMount.current) {
      isInitialMount.current = false;
      return;
    }

    const safeMembers = Array.isArray(members) ? members : [];
    
    // Check if data actually changed to avoid redundant writes
    const saved = getLocalStorage<any[]>('samyuktha_members', []);
    const currentSerialized = JSON.stringify(safeMembers);
    const savedSerialized = JSON.stringify(saved);

    if (currentSerialized === savedSerialized) {
      console.log('[Membership] No changes detected, skipping storage save.');
      return;
    }

    console.log('[Membership] Saving members to storage with photos:', safeMembers.length, 'members');
    
    // Set flag to prevent syncData from re-reading data we just wrote
    isSavingRef.current = true;
    
    // Using setLocalStorageAsync to handle storage and cloud sync gracefully
    setLocalStorageAsync('samyuktha_members', safeMembers).then(success => {
      // Reset flag after a short delay to allow any storage events to propagate
      setTimeout(() => {
        isSavingRef.current = false;
      }, 200);

      if (!success) {
        console.error('[Membership] Failed to save members to storage. Data may be lost.');
        const stats = getStorageStats();
        console.log('[Membership] Storage stats:', stats);
      } else {
        console.log('[Membership] Successfully saved members to storage');
      }
    }).catch(err => {
      console.error('[Membership] Error saving members:', err);
      isSavingRef.current = false;
    });
  }, [members]);

  // Load current user for role-based permissions
  useEffect(() => {
    const loadCurrentUser = () => {
      const userStr = getLocalStorage('samyuktha_user', null);
      if (userStr) {
        try {
          setCurrentUser(typeof userStr === 'string' ? JSON.parse(userStr) : userStr);
        } catch (e) {
          console.error('Failed to parse user data', e);
        }
      }
    };
    loadCurrentUser();
    window.addEventListener('storage', loadCurrentUser);
    return () => window.removeEventListener('storage', loadCurrentUser);
  }, []);

  // Load trials and packages helper (does NOT touch members to avoid circular updates)
  const loadTrialsAndPackages = useCallback((sortOrder: 'asc' | 'desc') => {
    const savedPackages = getLocalStorage('samyuktha_packages', []);
    if (Array.isArray(savedPackages) && savedPackages.length > 0) setAvailablePackages(savedPackages);

    const savedLeads = getLocalStorage('samyuktha_leads', []);
    const safeLeads = Array.isArray(savedLeads) ? savedLeads : [];
    // Filter trials from the past 30 days
    const thirtyDaysAgo = new Date();
    thirtyDaysAgo.setDate(thirtyDaysAgo.getDate() - 30);
    
    const pastTrials = safeLeads.filter((l: any) => {
      if (!l.trialDate) return false;
      const d = parseTrialDate(l.trialDate);
      if (!d) return false;
      return d >= thirtyDaysAgo;
    });
    
    // Sort based on trialSortOrder state
    pastTrials.sort((a: any, b: any) => {
      const dateA = parseTrialDate(a.trialDate);
      const dateB = parseTrialDate(b.trialDate);
      if (!dateA || !dateB) return 0;
      const timeA = dateA.getTime();
      const timeB = dateB.getTime();
      if (sortOrder === 'desc') {
        return timeB - timeA; // Newest first
      } else {
        return timeA - timeB; // Oldest first
      }
    });
    
    setRecentTrials(pastTrials);
  }, []);

  useEffect(() => {
    const syncData = () => {
      // Skip if we just saved (prevent circular updates)
      if (isSavingRef.current) {
        console.log('[Membership] Skipping syncData - save in progress');
        return;
      }

      const savedMembers = getLocalStorage('samyuktha_members', []);
      if (Array.isArray(savedMembers)) {
        const currentSerialized = JSON.stringify(membersRef.current);
        const savedSerialized = JSON.stringify(savedMembers);
        if (currentSerialized !== savedSerialized) {
          console.log('[Membership] syncData: Updating members from storage.');
          setMembers(savedMembers);
        }
      }
      
      loadTrialsAndPackages(trialSortOrder);

      const savedAttendance = getLocalStorage<any[]>('samyuktha_attendance', []);
      if (Array.isArray(savedAttendance)) setAllAttendance(savedAttendance);

      // Check for prefill data from Leads page "Add as Member" action
      const prefill = getLocalStorage<any>('samyuktha_prefill_member', null);
      if (prefill) {
        removeLocalStorage('samyuktha_prefill_member');
        setNewMember(prev => ({
          ...prev,
          name: prefill.name || '',
          mobile: prefill.phone || '',
          gender: prefill.gender || 'Female',
          age: prefill.age || '',
          healthIssues: prefill.source || ''
        }));
        setEditingMemberId(null);
        setIsModalOpen(true);
      }
    };

    window.addEventListener('storage', syncData);
    syncData(); // Initial load
    
    // Only sync when needed, not on interval
    // Remove the setInterval to prevent race conditions
    return () => { window.removeEventListener('storage', syncData); };
  }, [trialSortOrder, loadTrialsAndPackages]);

  // On-demand AJAX fetch on mount to load fresh data from Firebase
  useEffect(() => {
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
    fetchCollectionFromFirebase('samyuktha_packages', []).then(data => {
      if (Array.isArray(data) && data.length > 0) setAvailablePackages(data);
    }).catch(() => {});
    fetchCollectionFromFirebase('samyuktha_leads', []).then(() => {
      loadTrialsAndPackages(trialSortOrder);
    }).catch(() => {});
    fetchCollectionFromFirebase('samyuktha_attendance', []).then(data => {
      if (Array.isArray(data) && data.length > 0) setAllAttendance(data);
    }).catch(() => {});
  }, [trialSortOrder, loadTrialsAndPackages]);

  useEffect(() => {
    const unsubscribe = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_members' && Array.isArray(event.data)) {
        setMembers(prev => {
          return (event.data as any[]).map((remoteItem: any) => {
            const localMatch = prev.find((p: any) => String(p.id) === String(remoteItem.id));
            if (!remoteItem.photo && localMatch?.photo) {
              return { ...remoteItem, photo: localMatch.photo };
            }
            return remoteItem;
          });
        });
      }
      if (event.key === 'samyuktha_packages' && Array.isArray(event.data)) {
        setAvailablePackages(event.data);
      }
      if (event.key === 'samyuktha_attendance' && Array.isArray(event.data)) {
        setAllAttendance(event.data);
      }
      if (event.key === 'samyuktha_leads' && Array.isArray(event.data)) {
        const thirtyDaysAgo = new Date();
        thirtyDaysAgo.setDate(thirtyDaysAgo.getDate() - 30);
        const pastTrials = event.data.filter((l: any) => {
          if (!l.trialDate) return false;
          const d = parseTrialDate(l.trialDate);
          return d && d >= thirtyDaysAgo;
        });
        pastTrials.sort((a: any, b: any) => {
          const dateA = parseTrialDate(a.trialDate);
          const dateB = parseTrialDate(b.trialDate);
          if (!dateA || !dateB) return 0;
          return trialSortOrder === 'desc' ? dateB.getTime() - dateA.getTime() : dateA.getTime() - dateB.getTime();
        });
        setRecentTrials(pastTrials);
      }
    });
    return unsubscribe;
  }, [trialSortOrder]);

  const handleFetchFromTrial = (trial: any) => {
    setEditingMemberId(null);
    
    // Combine health conditions from trial data
    const healthConditions: string[] = [];
    for (let i = 0; i <= 5; i++) {
      const condition = trial[`healthCondition${i}`] || trial[`healthCondition${i}`];
      if (condition && condition.trim()) {
        healthConditions.push(condition.trim());
      }
    }
    // Also check other possible health fields
    if (trial.healthIssues && trial.healthIssues.trim()) healthConditions.push(trial.healthIssues.trim());
    if (trial.healthConditions && trial.healthConditions.trim()) healthConditions.push(trial.healthConditions.trim());
    
    const combinedHealthConditions = healthConditions.length > 0
      ? healthConditions.join(', ')
      : '';
    
    // Create base member object with new fields
    const baseMember: any = {
      name: trial.firstName ? `${trial.firstName} ${trial.lastName}` : trial.fullName || '',
      mobile: trial.mobile || '',
      gender: trial.gender || 'Female',
      age: trial.age || '',
      plan: '',
      startDate: new Date().toISOString().split('T')[0],
      bodyWeight: trial.bodyWeight || trial.weight || '',
      healthConditions: combinedHealthConditions,
      yogaExperience: trial.yogaExperience || trial.experienceLevel || '',
      preferredSlot: trial.trialTime || trial.preferredTime || '',
      customMessage: `Imported from trial on ${trial.trialDate || ''}`
    };
    
    // Add all other trial fields to the member object (for backward compatibility)
    Object.keys(trial).forEach(key => {
      if (!['id', 'createdAt', 'updatedAt', 'source'].includes(key) &&
          trial[key] !== undefined && trial[key] !== '') {
        // Only add if not already in baseMember
        if (!(key in baseMember)) {
          baseMember[key] = trial[key];
        }
      }
    });
    
    setNewMember(baseMember);
    setIsTrialPickerOpen(false);
    setIsModalOpen(true);
  };

  const compressPhotoFile = (file: File): Promise<string> => {
    return new Promise((resolve) => {
      const reader = new FileReader();
      reader.onload = (e) => {
        const img = new Image();
        img.onload = () => {
          const maxWidth = 800;
          const maxHeight = 800;
          let width = img.width;
          let height = img.height;

          if (width > maxWidth || height > maxHeight) {
            if (width > height) {
              height = Math.round((height * maxWidth) / width);
              width = maxWidth;
            } else {
              width = Math.round((width * maxHeight) / height);
              height = maxHeight;
            }
          }

          const canvas = document.createElement('canvas');
          canvas.width = width;
          canvas.height = height;
          const ctx = canvas.getContext('2d');
          if (!ctx) {
            resolve(e.target?.result as string || '');
            return;
          }

          ctx.drawImage(img, 0, 0, width, height);

          let quality = 0.75;
          let dataUrl = canvas.toDataURL('image/jpeg', quality);

          // Guarantee output image size is well under 400 KB
          while (dataUrl.length > 400 * 1024 * 1.33 && quality > 0.2) {
            quality -= 0.1;
            dataUrl = canvas.toDataURL('image/jpeg', quality);
          }

          resolve(dataUrl);
        };
        img.onerror = () => resolve(e.target?.result as string || '');
        img.src = e.target?.result as string;
      };
      reader.onerror = () => resolve('');
      reader.readAsDataURL(file);
    });
  };

  const handlePhotoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      try {
        const compressedDataUrl = await compressPhotoFile(file);
        if (compressedDataUrl) {
          setNewMember(prev => ({ ...prev, photo: compressedDataUrl }));
        }
      } catch (err) {
        console.error('Photo compression error:', err);
      }
      e.target.value = '';
    }
  };

  const handleOpenAdd = () => {
    setEditingMemberId(null);
    setNewMember({
      name: '', gender: 'Female', age: '', mobile: '', plan: '',
      startDate: new Date().toISOString().split('T')[0],
      bodyWeight: '', healthConditions: '', yogaExperience: '',
      preferredSlot: '', customMessage: '', photo: ''
    });
    setIsModalOpen(true);
  };

  const handleOpenEdit = (member: any) => {
    setEditingMemberId(member.id);
    setNewMember({
      name: member.name, gender: member.gender, age: member.age, mobile: member.mobile, plan: member.plan,
      startDate: member.startDate,
      bodyWeight: member.bodyWeight || '', healthConditions: member.healthConditions || member.healthIssues || '',
      yogaExperience: member.yogaExperience || '', preferredSlot: member.preferredSlot || '',
      customMessage: member.customMessage || '', photo: member.photo || ''
    });
    setIsModalOpen(true);
  };

  const calculateExpiry = (startDate: string, planName: string) => {
    const selectedPkg = availablePackages.find(p => p.name === planName);
    if (!selectedPkg || !selectedPkg.duration) return 'Unknown';
    const sessionTypes = ['Drop in session', 'Free Trial Session', 'Class Pack'];
    if (sessionTypes.includes(selectedPkg.type)) return selectedPkg.duration;
    const start = new Date(startDate);
    const parts = selectedPkg.duration.split(' ');
    const num = parseInt(parts[0]) || 1;
    const unit = parts[1]?.toLowerCase() || '';
    if (unit.includes('month')) start.setMonth(start.getMonth() + num);
    else if (unit.includes('year')) start.setFullYear(start.getFullYear() + num);
    else if (unit.includes('week')) start.setDate(start.getDate() + (num * 7));
    else if (unit.includes('day')) start.setDate(start.getDate() + num);
    return start.toISOString().split('T')[0];
  };

  const handleSaveMember = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newMember.name || !newMember.mobile || !newMember.plan) return;
    const expiresText = calculateExpiry(newMember.startDate, newMember.plan);
    
    let updatedMembers: any[];
    if (editingMemberId) {
      updatedMembers = members.map(m => m.id === editingMemberId ? { ...m, ...newMember, expires: expiresText } : m);
    } else {
      const newMemberObj = { 
        id: Date.now(), 
        ...newMember, 
        status: 'Active', 
        expires: expiresText 
      };
      updatedMembers = [newMemberObj, ...members];
    }

    setMembers(updatedMembers);
    membersRef.current = updatedMembers;

    // Immediately persist to storage and cloud (including member photo)
    isSavingRef.current = true;
    setLocalStorageAsync('samyuktha_members', updatedMembers).then(() => {
      setTimeout(() => {
        isSavingRef.current = false;
      }, 300);
    }).catch(() => {
      isSavingRef.current = false;
    });

    setIsModalOpen(false);
    setEditingMemberId(null);
    setNewMember({
      name: '', gender: 'Female', age: '', mobile: '', plan: '',
      startDate: new Date().toISOString().split('T')[0],
      bodyWeight: '', healthConditions: '', yogaExperience: '',
      preferredSlot: '', customMessage: '', photo: ''
    });
  };

  const handleRenewMember = (e: React.FormEvent) => {
    e.preventDefault();
    if (!renewData.plan || !renewingMember) return;
    const expiresText = calculateExpiry(renewData.startDate, renewData.plan);
    const updatedMembers = members.map(m => m.id === renewingMember.id ? { 
      ...m, plan: renewData.plan, startDate: renewData.startDate, expires: expiresText, status: 'Active' 
    } : m);

    setMembers(updatedMembers);
    membersRef.current = updatedMembers;

    isSavingRef.current = true;
    setLocalStorageAsync('samyuktha_members', updatedMembers).then(() => {
      setTimeout(() => {
        isSavingRef.current = false;
      }, 300);
    }).catch(() => {
      isSavingRef.current = false;
    });

    setIsRenewModalOpen(false);
    setRenewingMember(null);
  };

  // Calculate days until expiry
  const getDaysUntilExpiry = React.useCallback((expires: string) => {
    if (!expires || expires.includes('Session') || expires === 'Unknown') return null;
    const expiryDate = new Date(expires);
    if (isNaN(expiryDate.getTime())) return null;
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    expiryDate.setHours(0, 0, 0, 0);
    const diffTime = expiryDate.getTime() - today.getTime();
    return Math.ceil(diffTime / (1000 * 60 * 60 * 24));
  }, []);

  const isMemberExpired = React.useCallback((member: any): boolean => {
    if (!member) return false;
    if (member.status === 'Expired') return true;
    if (!member.expires || member.expires.includes('Session') || member.expires === 'Unknown') return false;
    const days = getDaysUntilExpiry(member.expires);
    return days !== null && days <= 0;
  }, [getDaysUntilExpiry]);

  const isMemberExpiringSoon = React.useCallback((member: any): boolean => {
    if (!member) return false;
    if (member.status === 'Paused') return false;
    if (isMemberExpired(member)) return false;
    if (!member.expires || member.expires.includes('Session') || member.expires === 'Unknown') return false;
    const days = getDaysUntilExpiry(member.expires);
    return days !== null && days >= 0 && days <= 14;
  }, [getDaysUntilExpiry, isMemberExpired]);

  const safeMembers = React.useMemo(() => (Array.isArray(members) ? members : []), [members]);

  const tabCounts = React.useMemo(() => {
    let all = 0, active = 0, paused = 0, expiring = 0, expired = 0;
    for (const member of safeMembers) {
      if (!member) continue;
      all++;
      const isExp = isMemberExpired(member);
      if (isExp) {
        expired++;
      } else if (member.status === 'Paused') {
        paused++;
      } else if ((member.status ?? 'Active') === 'Active') {
        active++;
        if (isMemberExpiringSoon(member)) {
          expiring++;
        }
      }
    }
    return { 'All Members': all, 'Active': active, 'Expiring Soon': expiring, 'Expired': expired, 'Paused': paused };
  }, [safeMembers, isMemberExpired, isMemberExpiringSoon]);

  const filteredMembers = safeMembers.filter(member => {
    if (!member) return false;
    const name = member.name ?? '';
    const mobile = member.mobile ?? '';
    const searchMatch = name.toLowerCase().includes(searchQuery.toLowerCase()) || mobile.includes(searchQuery);
    if (!searchMatch) return false;
    if (filterTab === 'Active') return (member.status ?? 'Active') === 'Active' && !isMemberExpired(member);
    if (filterTab === 'Paused') return member.status === 'Paused';
    if (filterTab === 'Expiring Soon') return isMemberExpiringSoon(member);
    if (filterTab === 'Expired') return isMemberExpired(member);
    return true;
  });

  // Sort members based on sortBy and sortOrder
  const sortedMembers = [...filteredMembers].sort((a, b) => {
    let aValue, bValue;
    
    switch (sortBy) {
      case 'name':
        aValue = (a.name ?? '').toLowerCase();
        bValue = (b.name ?? '').toLowerCase();
        break;
      case 'expiry':
        aValue = getDaysUntilExpiry(a.expires) ?? Infinity;
        bValue = getDaysUntilExpiry(b.expires) ?? Infinity;
        break;
      case 'plan':
        aValue = a.plan?.toLowerCase() || '';
        bValue = b.plan?.toLowerCase() || '';
        break;
      case 'status':
        aValue = a.status?.toLowerCase() || '';
        bValue = b.status?.toLowerCase() || '';
        break;
      default:
        return 0;
    }
    
    if (sortOrder === 'asc') {
      return aValue < bValue ? -1 : aValue > bValue ? 1 : 0;
    } else {
      return aValue > bValue ? -1 : aValue < bValue ? 1 : 0;
    }
  });

  const formatDate = (dateString: string) => {
    if (!dateString || dateString.includes('Session') || dateString === 'Unknown') return dateString || 'Unknown';
    const d = new Date(dateString);
    return isNaN(d.getTime()) ? dateString : d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  };

  // Toggle sort order
  const handleSort = (field: 'name' | 'expiry' | 'plan' | 'status') => {
    if (sortBy === field) {
      setSortOrder(sortOrder === 'asc' ? 'desc' : 'asc');
    } else {
      setSortBy(field);
      setSortOrder('asc');
    }
  };

  // Role-based permission checks
  const isManager = currentUser?.role === 'manager';
  const canEdit = !isManager; // Managers cannot edit
  const canDelete = !isManager; // Managers cannot delete
  const canTogglePause = !isManager; // Managers cannot pause/unpause

  // Attendance log viewing
  const handleViewAttendance = (member: any) => {
    setAttendanceMember(member);
    setAttendanceSearchQuery('');
    setIsAttendanceModalOpen(true);
  };

  const memberAttendanceLogs = attendanceMember ? allAttendance.filter(item => {
    const logName = (item.name || '').trim().toLowerCase();
    const targetName = (attendanceMember.name || '').trim().toLowerCase();
    return logName === targetName;
  }).sort((a, b) => {
    const dateA = new Date(`${a.date || ''} ${a.time || ''}`).getTime();
    const dateB = new Date(`${b.date || ''} ${b.time || ''}`).getTime();
    if (!isNaN(dateA) && !isNaN(dateB)) return dateB - dateA;
    return (b.date || '').localeCompare(a.date || '');
  }) : [];

  const filteredMemberLogs = memberAttendanceLogs.filter(log => {
    if (!attendanceSearchQuery) return true;
    const q = attendanceSearchQuery.toLowerCase();
    return (
      (log.date || '').toLowerCase().includes(q) ||
      (log.classType || '').toLowerCase().includes(q) ||
      (log.method || '').toLowerCase().includes(q) ||
      (log.status || '').toLowerCase().includes(q) ||
      (log.time || '').toLowerCase().includes(q)
    );
  });

  const now = new Date();
  const currentYear = now.getFullYear();
  const currentMonth = now.getMonth();
  const currentMonthName = now.toLocaleString('en-US', { month: 'short' });
  const oneWeekAgo = new Date();
  oneWeekAgo.setDate(oneWeekAgo.getDate() - 7);

  const thisMonthAttendanceCount = memberAttendanceLogs.filter(log => {
    if (!log.date) return false;
    const d = new Date(log.date);
    return !isNaN(d.getTime()) && d.getFullYear() === currentYear && d.getMonth() === currentMonth;
  }).length;

  const thisWeekAttendanceCount = memberAttendanceLogs.filter(log => {
    if (!log.date) return false;
    const d = new Date(log.date);
    return !isNaN(d.getTime()) && d >= oneWeekAgo && d <= now;
  }).length;

  const latestAttendanceLog = memberAttendanceLogs[0];
  const latestSessionText = latestAttendanceLog ? (latestAttendanceLog.date ? formatDate(latestAttendanceLog.date) : 'Recently') : 'None';
  const latestSessionSub = latestAttendanceLog ? `${latestAttendanceLog.time || ''} · ${latestAttendanceLog.method || 'Manual'}` : 'No check-in yet';

  return (
    <div
      className="page-container"
      style={{
        paddingLeft: '25px',
        paddingRight: '25px',
        paddingTop: '16px',
        paddingBottom: '20px'
      }}
    >
      <div className="page-header d-flex justify-between align-center flex-wrap-mobile">
        <div className="header-title-section">
          <h1 className="page-title">Members</h1>
          <p className="page-subtitle">Manage member profiles, payments, and subscriptions.</p>
        </div>
        <div className="d-flex gap-2 actions-section-mobile">
          <button
            className="btn-secondary"
            onClick={() => setIsTrialPickerOpen(true)}
          >
            <Clock size={18} /> Import
          </button>
          <button
            className="btn-primary"
            onClick={handleOpenAdd}
          >
            <Plus size={18} /> New Member
          </button>
        </div>
      </div>

      <div className="membership-controls">
        <div className="controls-container">
          {/* Left Section: Search and Filters */}
          <div className="controls-left">
            <div className="search-section">
              <div className="search-bar enhanced">
                <Search size={20} className="search-icon" />
                <input
                  type="text"
                  placeholder="Search members by name, phone, or plan..."
                  className="search-input"
                  value={searchQuery}
                  onChange={e => setSearchQuery(e.target.value)}
                />
              </div>
              <div
                className="member-count-badge enhanced"
                style={{
                  fontSize: '20px',
                  paddingLeft: '15.75px',
                  paddingRight: '15.75px',
                  paddingTop: '7.2px',
                  paddingBottom: '7.2px',
                  width: '120px'
                }}
              >
                <span className="count" style={{ fontSize: '20px' }}>{sortedMembers.length}</span>
                <span className="label" style={{ fontSize: '15px' }}>members</span>
              </div>
            </div>
            
            <div className="filter-tabs">
              {[
                { id: 'All Members', label: 'All Members', shortLabel: 'All' },
                { id: 'Active', label: 'Active', shortLabel: 'Active' },
                { id: 'Expiring Soon', label: 'Expiring Soon', shortLabel: 'Expiring' },
                { id: 'Expired', label: 'Expired', shortLabel: 'Expired' },
                { id: 'Paused', label: 'Paused', shortLabel: 'Paused' }
              ].map(tab => {
                const count = tabCounts[tab.id as keyof typeof tabCounts] ?? 0;
                const isActive = filterTab === tab.id;
                return (
                  <button
                    key={tab.id}
                    className={`filter-tab ${isActive ? 'active' : ''} ${tab.id === 'Expired' && isActive ? 'active-expired' : ''}`}
                    onClick={() => setFilterTab(tab.id)}
                    type="button"
                  >
                    <span className="tab-label-full">{tab.label}</span>
                    <span className="tab-label-short">{tab.shortLabel}</span>
                    <span className="tab-count-badge">{count}</span>
                  </button>
                );
              })}
            </div>
          </div>
          
          {/* Right Section: Sort and View Controls */}
          <div className="controls-right">
            <div className="sort-section">
              <span className="section-label">Sort by:</span>
              <div className="sort-options">
                {(['name', 'expiry', 'plan', 'status'] as const).map(field => (
                  <button
                    key={field}
                    className={`sort-option ${sortBy === field ? 'active' : ''}`}
                    onClick={() => handleSort(field)}
                    title={`Sort by ${field} ${sortBy === field ? (sortOrder === 'asc' ? '↑' : '↓') : ''}`}
                  >
                    <span className="option-text">{field.charAt(0).toUpperCase() + field.slice(1)}</span>
                    {sortBy === field && (
                      <span className="sort-indicator">{sortOrder === 'asc' ? '↑' : '↓'}</span>
                    )}
                  </button>
                ))}
              </div>
            </div>
            
            <div className="view-section">
              <span className="section-label">View:</span>
              <div className="view-options">
                <button className={`view-option ${viewMode === 'list' ? 'active' : ''}`} onClick={() => setViewMode('list')} title="List View">
                  <List size={18} />
                  <span className="view-label">List</span>
                </button>
                <button className={`view-option ${viewMode === 'grid' ? 'active' : ''}`} onClick={() => setViewMode('grid')} title="Grid View">
                  <Grid size={18} />
                  <span className="view-label">Grid</span>
                </button>
                <button className={`view-option ${viewMode === 'tiles' ? 'active' : ''}`} onClick={() => setViewMode('tiles')} title="Tiles View">
                  <Layout size={18} />
                  <span className="view-label">Tiles</span>
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      {viewMode === 'grid' && (
        <div className="members-grid">
          {sortedMembers.map(member => {
            const mName = member.name ?? '';
            const mStatus = isMemberExpired(member) ? 'Expired' : (member.status ?? 'Active');
            const daysUntilExpiry = getDaysUntilExpiry(member.expires);
            return (
              <div key={member.id} className="member-card glass-panel" style={{opacity: mStatus === 'Paused' ? 0.75 : 1}}>
                <div className="card-top d-flex justify-between align-start">
                  <div className="member-avatar-lg">
                    {member.photo ? <img src={member.photo} alt={mName} className="member-photo-img" /> : (mName.charAt(0) || '?')}
                  </div>
                  <div className="d-flex gap-2">
                    {canEdit && (
                      <button className="icon-btn-small" onClick={() => handleOpenEdit(member)}><Edit2 size={16} /></button>
                    )}
                    {canTogglePause && (
                      <button className="icon-btn-small" onClick={() => setMembers(members.map(m => m.id === member.id ? { ...m, status: m.status === 'Paused' ? 'Active' : 'Paused' } : m))}>
                        {mStatus === 'Paused' ? <Play size={16} /> : <Pause size={16} />}
                      </button>
                    )}
                    {canDelete && (
                      <button className="icon-btn-small text-danger" onClick={() => { setMemberToDelete(member); setIsDeleteConfirmOpen(true); }}><Trash2 size={16} /></button>
                    )}
                  </div>
                </div>
                <div className="member-info">
                  <h3>{mName}</h3>
                  <p className="email-text"><Phone size={12} /> {member.mobile}</p>
                  <div className="plan-infobox">
                    <span className="plan-name">{member.plan}</span>
                    <span className={`status-badge ${mStatus.toLowerCase()}`}>{mStatus}</span>
                    {daysUntilExpiry !== null && daysUntilExpiry <= 14 && daysUntilExpiry >= 0 && (
                      <div className="expiry-warning">
                        <span className="warning-text">Expires in {daysUntilExpiry} day{daysUntilExpiry !== 1 ? 's' : ''}</span>
                      </div>
                    )}
                  </div>
                </div>
                <div className="card-footer d-flex justify-between align-center">
                  <div className="expiry-info">
                    <span className="label">Valid Until</span>
                    <span className="value">{formatDate(member.expires)}</span>
                    {daysUntilExpiry !== null && (
                      <span className="days-left">{daysUntilExpiry > 0 ? `${daysUntilExpiry} days left` : 'Expired'}</span>
                    )}
                  </div>
                  <div className="d-flex align-center gap-2">
                    <button 
                      type="button" 
                      className="btn-attendance" 
                      onClick={() => handleViewAttendance(member)} 
                      title="View member attendance log"
                    >
                      <CalendarCheck size={14} /> Attendance
                    </button>
                    <button className="btn-link" onClick={() => { setRenewingMember(member); setRenewData({ plan: member.plan, startDate: new Date().toISOString().split('T')[0] }); setIsRenewModalOpen(true); }}>Renew</button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {viewMode === 'list' && (
        <div className="members-list">
          <div className="list-header glass-panel">
            <div className="list-col sortable" onClick={() => handleSort('name')}>
              Name {sortBy === 'name' && <span className="sort-indicator">{sortOrder === 'asc' ? '↑' : '↓'}</span>}
            </div>
            <div className="list-col">Contact</div>
            <div className="list-col sortable" onClick={() => handleSort('plan')}>
              Plan {sortBy === 'plan' && <span className="sort-indicator">{sortOrder === 'asc' ? '↑' : '↓'}</span>}
            </div>
            <div className="list-col sortable" onClick={() => handleSort('status')}>
              Status {sortBy === 'status' && <span className="sort-indicator">{sortOrder === 'asc' ? '↑' : '↓'}</span>}
            </div>
            <div className="list-col sortable" onClick={() => handleSort('expiry')}>
              Expiry {sortBy === 'expiry' && <span className="sort-indicator">{sortOrder === 'asc' ? '↑' : '↓'}</span>}
            </div>
            <div className="list-col">Actions</div>
          </div>
          {sortedMembers.map(member => {
            const mName = member.name ?? '';
            const mStatus = isMemberExpired(member) ? 'Expired' : (member.status ?? 'Active');
            const daysUntilExpiry = getDaysUntilExpiry(member.expires);
            return (
              <div key={member.id} className="list-item glass-panel" style={{opacity: mStatus === 'Paused' ? 0.75 : 1}}>
                <div className="list-col">
                  <div className="d-flex align-center gap-3">
                    <div className="member-avatar-sm">
                      {member.photo ? <img src={member.photo} alt={mName} className="member-photo-img" /> : (mName.charAt(0) || '?')}
                    </div>
                    <div>
                      <span className="member-name">{mName}</span>
                      {member.age && <div className="member-age">Age: {member.age}</div>}
                    </div>
                  </div>
                </div>
                <div className="list-col">
                  <span className="contact-info"><Phone size={12} /> {member.mobile}</span>
                  {member.gender && <div className="member-gender">{member.gender}</div>}
                </div>
                <div className="list-col">
                  <span className="plan-name">{member.plan}</span>
                </div>
                <div className="list-col">
                  <span className={`status-badge ${mStatus.toLowerCase()}`}>{mStatus}</span>
                  {daysUntilExpiry !== null && daysUntilExpiry <= 7 && daysUntilExpiry >= 0 && (
                    <div className="expiry-warning-small">Expires in {daysUntilExpiry}d</div>
                  )}
                </div>
                <div className="list-col">
                  <span className="expiry-date">{formatDate(member.expires)}</span>
                  {daysUntilExpiry !== null && (
                    <div className="days-left-small">{daysUntilExpiry > 0 ? `${daysUntilExpiry} days left` : 'Expired'}</div>
                  )}
                </div>
                <div className="list-col">
                  <div className="d-flex align-center gap-2 flex-wrap">
                    {canEdit && (
                      <button className="icon-btn-small" onClick={() => handleOpenEdit(member)} title="Edit Member"><Edit2 size={14} /></button>
                    )}
                    {canTogglePause && (
                      <button className="icon-btn-small" onClick={() => setMembers(members.map(m => m.id === member.id ? { ...m, status: m.status === 'Paused' ? 'Active' : 'Paused' } : m))} title={member.status === 'Paused' ? 'Resume Membership' : 'Pause Membership'}>
                        {member.status === 'Paused' ? <Play size={14} /> : <Pause size={14} />}
                      </button>
                    )}
                    {canDelete && (
                      <button className="icon-btn-small text-danger" onClick={() => { setMemberToDelete(member); setIsDeleteConfirmOpen(true); }} title="Delete Member"><Trash2 size={14} /></button>
                    )}
                    <button 
                      type="button" 
                      className="btn-attendance-sm" 
                      onClick={() => handleViewAttendance(member)} 
                      title="View member attendance log"
                    >
                      <CalendarCheck size={13} /> Attendance
                    </button>
                    <button className="btn-link" onClick={() => { setRenewingMember(member); setRenewData({ plan: member.plan, startDate: new Date().toISOString().split('T')[0] }); setIsRenewModalOpen(true); }}>Renew</button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {viewMode === 'tiles' && (
        <div className="members-tiles">
          {sortedMembers.map(member => {
            const mName = member.name ?? '';
            const mStatus = isMemberExpired(member) ? 'Expired' : (member.status ?? 'Active');
            const daysUntilExpiry = getDaysUntilExpiry(member.expires);
            return (
              <div key={member.id} className="tile-card glass-panel" style={{ opacity: mStatus === 'Paused' ? 0.75 : 1 }}>
                {/* Top Section: Bigger Photo + Details */}
                <div className="tile-top-section">
                  <div className="tile-photo-container">
                    {member.photo ? (
                      <img src={member.photo} alt={mName} className="tile-photo-img" />
                    ) : (
                      <div className="tile-photo-placeholder">
                        {(mName.charAt(0) || '?').toUpperCase()}
                      </div>
                    )}
                  </div>

                  <div className="tile-info-block">
                    <div className="tile-name-row">
                      <h4 className="tile-member-name" title={mName}>{mName}</h4>
                      {canEdit && (
                        <button className="icon-btn-small" onClick={() => handleOpenEdit(member)} title="Edit Member">
                          <Edit2 size={13} />
                        </button>
                      )}
                    </div>

                    <div className="tile-contact-meta">
                      <span className="tile-subtitle"><Phone size={11} /> {member.mobile}</span>
                      {member.age && <span className="tile-age-badge">Age: {member.age}</span>}
                    </div>

                    {/* Adjusted Plan and Status */}
                    <div className="tile-plan-status-group">
                      <div className="tile-data-item">
                        <span className="tile-item-label">Plan:</span>
                        <span className="tile-plan-text" title={member.plan}>{member.plan || 'No Plan'}</span>
                      </div>
                      <div className="tile-data-item">
                        <span className="tile-item-label">Status:</span>
                        <span className={`status-badge ${mStatus.toLowerCase()}`}>{mStatus}</span>
                      </div>
                    </div>
                  </div>
                </div>

                {/* Expiry Bar */}
                <div className="tile-expiry-bar">
                  <div className="d-flex align-center gap-2">
                    <span className="tile-label">Expires:</span>
                    <span className="tile-value-date">{formatDate(member.expires)}</span>
                  </div>
                  {daysUntilExpiry !== null && (
                    <span className="tile-days">{daysUntilExpiry > 0 ? `${daysUntilExpiry}d left` : 'Expired'}</span>
                  )}
                </div>

                {/* Footer Actions */}
                <div className="tile-footer d-flex justify-between align-center">
                  <div className="d-flex align-center gap-2">
                    <button 
                      type="button" 
                      className="btn-attendance-sm" 
                      onClick={() => handleViewAttendance(member)} 
                      title="View member attendance log"
                    >
                      <CalendarCheck size={12} /> Attendance
                    </button>
                    <button 
                      type="button"
                      className="btn-link" 
                      onClick={() => { 
                        setRenewingMember(member); 
                        setRenewData({ plan: member.plan, startDate: new Date().toISOString().split('T')[0] }); 
                        setIsRenewModalOpen(true); 
                      }}
                    >
                      Renew
                    </button>
                  </div>
                  {canTogglePause && (
                    <button 
                      type="button"
                      className="icon-btn-small" 
                      onClick={() => setMembers(members.map(m => m.id === member.id ? { ...m, status: m.status === 'Paused' ? 'Active' : 'Paused' } : m))}
                      title={member.status === 'Paused' ? 'Resume member' : 'Pause member'}
                    >
                      {member.status === 'Paused' ? <Play size={12} /> : <Pause size={12} />}
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Trial Session Picker Modal */}
      {isTrialPickerOpen && (
        <div className="member-sheet-overlay" onClick={() => setIsTrialPickerOpen(false)}>
          <div className="member-sheet-card" style={{ maxWidth: '620px' }} onClick={e => e.stopPropagation()}>
            <div className="member-drag-handle" />
            <div className="member-sheet-header">
              <div className="member-header-row">
                <div className="member-profile-summary">
                  <div className="member-avatar-badge" style={{ background: 'linear-gradient(135deg, #D97706 0%, #B45309 100%)' }}>
                    <Clock size={20} />
                  </div>
                  <div className="member-headline">
                    <h2 className="member-title-name">Select Trial Session Booking</h2>
                    <div className="member-sub-meta">Tap any prospect to import their details into a new membership</div>
                  </div>
                </div>
                <button className="member-close-icon-btn" onClick={() => setIsTrialPickerOpen(false)} title="Close">
                  <X size={18} />
                </button>
              </div>
            </div>
            <div className="member-sheet-body" style={{ padding: '16px' }}>
              {/* Premium Search & Filter Header block */}
              <div style={{ marginBottom: '16px', display: 'flex', flexDirection: 'column', gap: '12px' }}>
                <div style={{ position: 'relative', width: '100%' }}>
                  <Search size={18} style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: '#8D9A5B' }} />
                  <input
                    type="text"
                    placeholder="Search prospects by name, mobile, date, time..."
                    value={trialSearchQuery}
                    onChange={e => setTrialSearchQuery(e.target.value)}
                    style={{
                      width: '100%',
                      padding: '10px 40px 10px 38px',
                      fontSize: '0.9rem',
                      borderRadius: '12px',
                      border: '1px solid #E5E0D8',
                      backgroundColor: '#FAF8F5',
                      outline: 'none',
                      transition: 'all 0.15s ease',
                      boxSizing: 'border-box'
                    }}
                    className="focus-ring"
                  />
                  {trialSearchQuery && (
                    <button
                      onClick={() => setTrialSearchQuery('')}
                      style={{
                        position: 'absolute',
                        right: '12px',
                        top: '50%',
                        transform: 'translateY(-50%)',
                        background: 'none',
                        border: 'none',
                        color: '#78716C',
                        cursor: 'pointer',
                        padding: '4px'
                      }}
                    >
                      <X size={15} />
                    </button>
                  )}
                </div>

                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '8px' }}>
                  <span style={{ fontSize: '0.82rem', color: '#78716C', fontWeight: 500 }}>
                    {trialSearchQuery ? `Found ${recentTrials.filter(t => {
                      const q = trialSearchQuery.trim().toLowerCase();
                      const name = `${t.firstName || ''} ${t.lastName || ''} ${t.fullName || ''}`.toLowerCase();
                      const phone = String(t.mobile || '').toLowerCase();
                      const date = String(t.trialDate || '').toLowerCase();
                      const time = String(t.trialTime || '').toLowerCase();
                      return name.includes(q) || phone.includes(q) || date.includes(q) || time.includes(q);
                    }).length} matching prospects` : 'Recent trial bookings (past 30 days)'}
                  </span>
                  <div style={{ display: 'flex', gap: '6px' }}>
                    <button
                      type="button"
                      className={`boutique-chip ${trialSortOrder === 'desc' ? 'active' : ''}`}
                      onClick={() => setTrialSortOrder('desc')}
                      style={{ fontSize: '0.74rem', padding: '4px 10px' }}
                    >
                      Newest First
                    </button>
                    <button
                      type="button"
                      className={`boutique-chip ${trialSortOrder === 'asc' ? 'active' : ''}`}
                      onClick={() => setTrialSortOrder('asc')}
                      style={{ fontSize: '0.74rem', padding: '4px 10px' }}
                    >
                      Oldest First
                    </button>
                  </div>
                </div>
              </div>

              <div className="trial-list-view" style={{ maxHeight: '50vh', overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: '10px' }}>
                {recentTrials.filter(t => {
                  const q = trialSearchQuery.trim().toLowerCase();
                  if (!q) return true;
                  const name = `${t.firstName || ''} ${t.lastName || ''} ${t.fullName || ''}`.toLowerCase();
                  const phone = String(t.mobile || '').toLowerCase();
                  const date = String(t.trialDate || '').toLowerCase();
                  const time = String(t.trialTime || '').toLowerCase();
                  return name.includes(q) || phone.includes(q) || date.includes(q) || time.includes(q);
                }).length > 0 ? recentTrials.filter(t => {
                  const q = trialSearchQuery.trim().toLowerCase();
                  if (!q) return true;
                  const name = `${t.firstName || ''} ${t.lastName || ''} ${t.fullName || ''}`.toLowerCase();
                  const phone = String(t.mobile || '').toLowerCase();
                  const date = String(t.trialDate || '').toLowerCase();
                  const time = String(t.trialTime || '').toLowerCase();
                  return name.includes(q) || phone.includes(q) || date.includes(q) || time.includes(q);
                }).map(trial => {
                  const hasPriority = (trial.priority || 0) > 0;
                  return (
                    <div
                      key={trial.id}
                      className="trial-list-item glass-panel"
                      onClick={() => handleFetchFromTrial(trial)}
                      style={{
                        cursor: 'pointer',
                        transition: 'all 0.15s ease',
                        borderLeft: hasPriority ? '4px solid #D97706' : '1px solid var(--surface-border)',
                        padding: '12px 14px'
                      }}
                    >
                      <div className="d-flex align-center gap-3" style={{ minWidth: 0, flex: 1 }}>
                        <div className="trial-avatar">{(trial.firstName || trial.fullName || 'T').charAt(0)}</div>
                        <div className="trial-main" style={{ minWidth: 0, flex: 1 }}>
                          <h4 style={{ margin: '0 0 4px 0', fontSize: '0.98rem', fontWeight: 600, color: '#1C1917' }}>
                            {trial.firstName ? `${trial.firstName} ${trial.lastName}` : trial.fullName}
                          </h4>
                          <div style={{ display: 'flex', flexDirection: 'column', gap: '4px' }}>
                            <span className="text-muted" style={{ display: 'flex', alignItems: 'center', gap: '4px', fontSize: '0.82rem' }}>
                              <Phone size={12} /> {trial.mobile}
                            </span>
                            {/* Badges row */}
                            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px', marginTop: '2px' }}>
                              <span style={{
                                fontSize: '0.72rem',
                                padding: '2px 6px',
                                borderRadius: '4px',
                                backgroundColor: trial.status === 'Trial Completed' ? '#DCFCE7' : '#FEF3C7',
                                color: trial.status === 'Trial Completed' ? '#15803D' : '#B45309',
                                fontWeight: 600
                              }}>
                                {trial.status || 'Pending'}
                              </span>
                              {trial.trialTime && (
                                <span style={{
                                  fontSize: '0.72rem',
                                  padding: '2px 6px',
                                  borderRadius: '4px',
                                  backgroundColor: '#E0F2FE',
                                  color: '#0369A1',
                                  fontWeight: 600,
                                  display: 'flex',
                                  alignItems: 'center',
                                  gap: '3px'
                                }}>
                                  <Clock size={10} /> {trial.trialTime}
                                </span>
                              )}
                            </div>
                          </div>
                        </div>
                      </div>
                      <div className="trial-date-badge" style={{ flexShrink: 0 }}>
                        <Calendar size={14} />
                        <span>{trial.trialDate}</span>
                      </div>
                    </div>
                  );
                }) : (
                  <div className="text-center py-5 text-muted">
                    No matching trial bookings found.
                  </div>
                )}
              </div>
            </div>
            <div className="member-sheet-footer">
              <button type="button" className="member-close-secondary-btn" onClick={() => setIsTrialPickerOpen(false)}>
                Cancel
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Luxury Boutique Member Edit/Add Card Modal */}
      {isModalOpen && (
        <div className="member-sheet-overlay" onClick={() => setIsModalOpen(false)}>
          <div className="member-sheet-card" onClick={e => e.stopPropagation()}>
            <div className="member-drag-handle" />

            {/* Luxury Header */}
            <div className="member-sheet-header">
              <div className="member-header-row">
                <div className="member-profile-summary">
                  <div className="member-avatar-badge">
                    {newMember.photo ? (
                      <img src={newMember.photo} alt="Avatar" style={{ width: '100%', height: '100%', borderRadius: '14px', objectFit: 'cover' }} />
                    ) : (
                      (newMember.name?.trim().charAt(0) || 'M').toUpperCase()
                    )}
                  </div>
                  <div className="member-headline">
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                      <h2 className="member-title-name">{editingMemberId ? 'Edit Member Profile' : 'Add New Member'}</h2>
                      {!editingMemberId && (
                        <button
                          type="button"
                          className="member-import-chip"
                          onClick={() => {
                            setIsModalOpen(false);
                            setIsTrialPickerOpen(true);
                          }}
                          title="Click to import details from recent trial session bookings"
                        >
                          <Clock size={12} /> Import from Trial
                        </button>
                      )}
                    </div>
                    <div className="member-sub-meta">
                      {editingMemberId
                        ? 'Update subscription duration, timing, or contact details'
                        : 'Register a student with personalized plan & session schedule'}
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

            <form onSubmit={handleSaveMember} style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0 }}>
              <div className="member-sheet-body">
                {/* Section 1: Identity & Photo */}
                <div className="member-section-card">
                  <div className="member-section-title">
                    <User size={14} /> Student Profile & Identity
                  </div>

                  {/* Photo Upload Row */}
                  <div className="member-photo-section">
                    <div className="member-photo-circle">
                      {newMember.photo ? (
                        <img src={newMember.photo} alt="Preview" className="member-photo-img" />
                      ) : (
                        <Camera size={22} />
                      )}
                    </div>
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontSize: '0.82rem', fontWeight: 600, color: '#1C1917', marginBottom: '4px' }}>
                        Member Profile Photo
                      </div>
                      <div className="member-photo-actions">
                        {/* File Upload (Gallery / Storage) */}
                        <label htmlFor="photo-upload-input" className="member-upload-btn" title="Choose photo from gallery or files">
                          <Upload size={14} /> Upload Photo
                        </label>
                        <input
                          id="photo-upload-input"
                          type="file"
                          accept="image/*"
                          onChange={handlePhotoUpload}
                          style={{ display: 'none' }}
                        />

                        {/* Direct Native Phone Camera Capture */}
                        <label htmlFor="camera-capture-input" className="member-upload-btn camera-direct-btn" title="Snap photo using phone camera">
                          <Camera size={14} /> Take Photo
                        </label>
                        <input
                          id="camera-capture-input"
                          type="file"
                          accept="image/*"
                          capture="user"
                          onChange={handlePhotoUpload}
                          style={{ display: 'none' }}
                        />

                        {newMember.photo && (
                          <button
                            type="button"
                            className="member-remove-photo-btn"
                            onClick={() => setNewMember({ ...newMember, photo: '' })}
                          >
                            Remove
                          </button>
                        )}
                      </div>
                    </div>
                  </div>

                  <div className="member-grid-2 mb-3">
                    <div className="member-field-group">
                      <label>Full Name *</label>
                      <input
                        type="text"
                        className="member-text-input"
                        value={newMember.name}
                        onChange={e => setNewMember({ ...newMember, name: e.target.value })}
                        placeholder="e.g. Ananya Rao"
                        required
                      />
                    </div>
                    <div className="member-field-group">
                      <label>Mobile Number *</label>
                      <div style={{ display: 'flex', gap: '6px', alignItems: 'center' }}>
                        <div style={{
                          padding: '0 10px',
                          height: '42px',
                          display: 'flex',
                          alignItems: 'center',
                          gap: '4px',
                          borderRadius: '12px',
                          background: '#F9F8F6',
                          border: '1px solid #E7E3DC',
                          fontSize: '0.82rem',
                          fontWeight: 600,
                          color: '#57534E',
                          flexShrink: 0
                        }}>
                          <span>🇮🇳</span> +91
                        </div>
                        <input
                          type="tel"
                          className="member-text-input"
                          value={newMember.mobile}
                          onChange={e => setNewMember({ ...newMember, mobile: e.target.value })}
                          placeholder="10-digit mobile number"
                          required
                          style={{ flex: 1 }}
                        />
                      </div>
                    </div>
                  </div>

                  <div className="member-grid-2 mb-3">
                    <div className="member-field-group">
                      <label>Gender</label>
                      <div className="boutique-chip-group">
                        {['Female', 'Male', 'Other'].map(g => (
                          <button
                            key={g}
                            type="button"
                            className={`boutique-chip ${newMember.gender === g ? 'active' : ''}`}
                            onClick={() => setNewMember({ ...newMember, gender: g })}
                          >
                            {g}
                          </button>
                        ))}
                      </div>
                    </div>
                    <div className="member-grid-2">
                      <div className="member-field-group">
                        <label>Age *</label>
                        <input
                          type="number"
                          className="member-text-input"
                          value={newMember.age}
                          onChange={e => setNewMember({ ...newMember, age: e.target.value })}
                          placeholder="e.g. 29"
                          required
                        />
                      </div>
                      <div className="member-field-group">
                        <label>Body Weight (kg)</label>
                        <input
                          type="number"
                          className="member-text-input"
                          value={newMember.bodyWeight}
                          onChange={e => setNewMember({ ...newMember, bodyWeight: e.target.value })}
                          placeholder="e.g. 62"
                        />
                      </div>
                    </div>
                  </div>
                </div>

                {/* Section 2: Membership Plan & Schedule */}
                <div className="member-section-card">
                  <div className="member-section-title">
                    <CalendarCheck size={14} /> Plan & Schedule
                  </div>

                  <div className="member-grid-2 mb-3">
                    <div className="member-field-group">
                      <label>Membership Plan *</label>
                      <select
                        className="member-select-input"
                        value={newMember.plan}
                        onChange={e => setNewMember({ ...newMember, plan: e.target.value })}
                        required
                      >
                        <option value="" disabled>Select a Plan</option>
                        {availablePackages.map(pkg => (
                          <option key={pkg.id} value={pkg.name}>
                            {pkg.name} — {pkg.duration} {getEffectivePrice(pkg) ? `(₹${getEffectivePrice(pkg)})` : ''}
                          </option>
                        ))}
                      </select>
                      {newMember.plan && (() => {
                        const sel = availablePackages.find(p => p.name === newMember.plan);
                        if (!sel) return null;
                        const effPrice = getEffectivePrice(sel);
                        return (
                          <div style={{ fontSize: '0.76rem', color: '#7C8B56', fontWeight: 600, marginTop: '4px' }}>
                            ✓ {sel.duration} validity {effPrice ? `· Fee: ₹${effPrice}` : ''}
                          </div>
                        );
                      })()}
                    </div>

                    <div className="member-field-group">
                      <label>Starting Date *</label>
                      <input
                        type="date"
                        className="member-text-input"
                        value={newMember.startDate}
                        onChange={e => setNewMember({ ...newMember, startDate: e.target.value })}
                        required
                      />
                      {/* Fast Date Selection Chips */}
                      <div className="boutique-chip-group" style={{ marginTop: '6px' }}>
                        {(() => {
                          const today = new Date();
                          const formatDate = (d: Date) => d.toISOString().split('T')[0];
                          const tomorrow = new Date(today);
                          tomorrow.setDate(today.getDate() + 1);

                          const firstNextMonth = new Date(today.getFullYear(), today.getMonth() + 1, 1);

                          const options = [
                            { label: 'Today', date: formatDate(today) },
                            { label: 'Tomorrow', date: formatDate(tomorrow) },
                            { label: '1st Next Mo', date: formatDate(firstNextMonth) },
                          ];

                          return options.map(opt => (
                            <button
                              key={opt.label}
                              type="button"
                              className={`boutique-chip ${newMember.startDate === opt.date ? 'active' : ''}`}
                              onClick={() => setNewMember({ ...newMember, startDate: opt.date })}
                              style={{ fontSize: '0.72rem', padding: '4px 8px' }}
                            >
                              {opt.label}
                            </button>
                          ));
                        })()}
                      </div>
                    </div>
                  </div>

                  {/* Dynamic Expiry Preview Banner */}
                  {newMember.startDate && newMember.plan && (() => {
                    const sel = availablePackages.find(p => p.name === newMember.plan);
                    if (!sel) return null;
                    const d = new Date(newMember.startDate);
                    const dur = (sel.duration || '').toLowerCase();
                    if (dur.includes('year') || dur.includes('12 month')) {
                      d.setFullYear(d.getFullYear() + 1);
                    } else if (dur.includes('6 month')) {
                      d.setMonth(d.getMonth() + 6);
                    } else if (dur.includes('3 month') || dur.includes('quarter')) {
                      d.setMonth(d.getMonth() + 3);
                    } else {
                      d.setMonth(d.getMonth() + 1);
                    }
                    const formattedExpiry = d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
                    return (
                      <div style={{
                        background: 'linear-gradient(135deg, #F4F7EE 0%, #EEF2E6 100%)',
                        border: '1px solid #D6DFC3',
                        borderRadius: '12px',
                        padding: '10px 14px',
                        marginBottom: '12px',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                        gap: '10px',
                        fontSize: '0.8rem'
                      }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                          <span style={{ fontSize: '1.1rem' }}>🗓️</span>
                          <div>
                            <span style={{ color: '#44403C', fontWeight: 600 }}>Estimated Membership Expiry: </span>
                            <strong style={{ color: '#5F6E3B', fontWeight: 700 }}>{formattedExpiry}</strong>
                          </div>
                        </div>
                        {getEffectivePrice(sel) && (
                          <div style={{ background: '#7C8B56', color: '#FFF', padding: '3px 8px', borderRadius: '6px', fontSize: '0.75rem', fontWeight: 700 }}>
                            ₹{getEffectivePrice(sel)}
                          </div>
                        )}
                      </div>
                    );
                  })()}

                  <div className="member-field-group">
                    <label>Preferred Yoga Session Timing</label>
                    <div className="boutique-chip-group">
                      {[
                        'Morning (6-8 AM)',
                        'Morning (8-10 AM)',
                        'Afternoon (4-6 PM)',
                        'Evening (6-8 PM)'
                      ].map(slot => (
                        <button
                          key={slot}
                          type="button"
                          className={`boutique-chip ${newMember.preferredSlot === slot ? 'active' : ''}`}
                          onClick={() => setNewMember({ ...newMember, preferredSlot: slot })}
                        >
                          <Clock size={11} /> {slot}
                        </button>
                      ))}
                    </div>
                  </div>
                </div>

                {/* Section 3: Practice & Health */}
                <div className="member-section-card">
                  <div className="member-section-title">
                    <Sparkles size={14} /> Practice Experience & Health
                  </div>

                  <div className="member-field-group mb-3">
                    <label>Yoga Experience</label>
                    <div className="boutique-chip-group">
                      {['Beginner', 'Intermediate', 'Advanced'].map(exp => (
                        <button
                          key={exp}
                          type="button"
                          className={`boutique-chip ${newMember.yogaExperience === exp ? 'active' : ''}`}
                          onClick={() => setNewMember({ ...newMember, yogaExperience: exp })}
                        >
                          {exp}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="member-field-group mb-3">
                    <label>Health Conditions / Focus Areas (Tap tags to add)</label>
                    <div className="boutique-chip-group" style={{ marginBottom: '8px' }}>
                      {['Lower Back Pain', 'Flexibility & Posture', 'Stress & Anxiety', 'Weight Loss', 'Hypertension', 'PCOS / Thyroid', 'Prenatal Care'].map(tag => {
                        const current = newMember.healthConditions || '';
                        const isSelected = current.toLowerCase().includes(tag.toLowerCase());
                        return (
                          <button
                            key={tag}
                            type="button"
                            className={`boutique-chip ${isSelected ? 'active' : ''}`}
                            onClick={() => {
                              if (isSelected) {
                                const updated = current.split(',').map(s => s.trim()).filter(s => s.toLowerCase() !== tag.toLowerCase()).join(', ');
                                setNewMember({ ...newMember, healthConditions: updated });
                              } else {
                                const updated = current.trim() ? `${current.trim()}, ${tag}` : tag;
                                setNewMember({ ...newMember, healthConditions: updated });
                              }
                            }}
                            style={{ fontSize: '0.74rem' }}
                          >
                            {isSelected ? '✓ ' : '+ '}{tag}
                          </button>
                        );
                      })}
                    </div>
                    <textarea
                      className="member-textarea-input"
                      value={newMember.healthConditions}
                      onChange={e => setNewMember({ ...newMember, healthConditions: e.target.value })}
                      placeholder="e.g. Lower back pain, Hypertension, Posture correction"
                    />
                  </div>

                  <div className="member-field-group">
                    <label>Special Instructions / Notes</label>
                    <textarea
                      className="member-textarea-input"
                      value={newMember.customMessage}
                      onChange={e => setNewMember({ ...newMember, customMessage: e.target.value })}
                      placeholder="Any additional notes or custom message"
                    />
                  </div>
                </div>
              </div>

              {/* Sticky Footer */}
              <div className="member-sheet-footer">
                <button
                  type="button"
                  className="member-close-secondary-btn"
                  onClick={() => setIsModalOpen(false)}
                >
                  Cancel
                </button>
                <button type="submit" className="member-primary-btn">
                  <Plus size={16} /> {editingMemberId ? 'Update Member Profile' : 'Confirm & Save Member'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {isRenewModalOpen && renewingMember && (
        <div className="member-sheet-overlay" onClick={() => setIsRenewModalOpen(false)}>
          <div className="member-sheet-card" style={{ maxWidth: '520px' }} onClick={e => e.stopPropagation()}>
            <div className="member-drag-handle" />
            <div className="member-sheet-header">
              <div className="member-header-row">
                <div className="member-profile-summary">
                  <div className="member-avatar-badge" style={{ background: 'linear-gradient(135deg, #10B981 0%, #059669 100%)' }}>
                    <CalendarCheck size={20} />
                  </div>
                  <div className="member-headline">
                    <h2 className="member-title-name">Renew Membership</h2>
                    <div className="member-sub-meta">Extend subscription plan & validity</div>
                  </div>
                </div>
                <button className="member-close-icon-btn" onClick={() => setIsRenewModalOpen(false)} title="Close">
                  <X size={18} />
                </button>
              </div>
            </div>
            <form onSubmit={handleRenewMember} style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0 }}>
              <div className="member-sheet-body" style={{ padding: '16px 20px' }}>
                <div style={{
                  padding: '12px 16px',
                  background: 'linear-gradient(135deg, #F4F7EE 0%, #EEF2E6 100%)',
                  borderRadius: '14px',
                  border: '1px solid #D6DFC3',
                  marginBottom: '16px'
                }}>
                  <div style={{ fontWeight: 700, color: '#1C1917', fontSize: '1.05rem' }}>{renewingMember.name}</div>
                  <div style={{ fontSize: '0.82rem', color: '#78716C', marginTop: '2px' }}>
                    Current Expiry: <strong style={{ color: '#C2410C' }}>{formatDate(renewingMember.expires)}</strong> • {renewingMember.plan}
                  </div>
                </div>

                <div className="member-field-group mb-3">
                  <label>Select New Plan *</label>
                  <select
                    className="member-select-input"
                    value={renewData.plan}
                    onChange={e => setRenewData({...renewData, plan: e.target.value})}
                    required
                  >
                    <option value="" disabled>Select a Plan</option>
                    {availablePackages.map(pkg => (
                      <option key={pkg.id} value={pkg.name}>
                        {pkg.name} — {pkg.duration} {getEffectivePrice(pkg) ? `(₹${getEffectivePrice(pkg)})` : ''}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="member-field-group mb-3">
                  <label>Start Date *</label>
                  <input
                    type="date"
                    className="member-text-input"
                    value={renewData.startDate}
                    onChange={e => setRenewData({...renewData, startDate: e.target.value})}
                    required
                  />
                </div>
              </div>
              <div className="member-sheet-footer">
                <button type="button" className="member-close-secondary-btn" onClick={() => setIsRenewModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="member-primary-btn">
                  <CheckCircle2 size={16} /> Confirm Renewal
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {isDeleteConfirmOpen && memberToDelete && (
        <div className="member-sheet-overlay" onClick={() => setIsDeleteConfirmOpen(false)}>
          <div className="member-sheet-card" style={{ maxWidth: '440px' }} onClick={e => e.stopPropagation()}>
            <div className="member-drag-handle" />
            <div className="member-sheet-header">
              <div className="member-header-row">
                <div className="member-profile-summary">
                  <div className="member-avatar-badge" style={{ background: 'linear-gradient(135deg, #EF4444 0%, #DC2626 100%)' }}>
                    <Trash2 size={20} />
                  </div>
                  <div className="member-headline">
                    <h2 className="member-title-name">Delete Member</h2>
                    <div className="member-sub-meta">Permanent removal from studio records</div>
                  </div>
                </div>
                <button className="member-close-icon-btn" onClick={() => setIsDeleteConfirmOpen(false)} title="Close">
                  <X size={18} />
                </button>
              </div>
            </div>
            <div className="member-sheet-body" style={{ padding: '20px', textAlign: 'center' }}>
              <div style={{ fontSize: '1rem', color: '#1C1917', marginBottom: '8px' }}>
                Are you sure you want to delete <strong>{memberToDelete.name}</strong>?
              </div>
              <p style={{ fontSize: '0.84rem', color: '#78716C', margin: 0 }}>
                This will remove their profile, active plan, and sync tombstones to cloud database. This action cannot be undone.
              </p>
            </div>
            <div className="member-sheet-footer" style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '10px' }}>
              <button type="button" className="member-close-secondary-btn" onClick={() => setIsDeleteConfirmOpen(false)}>
                Cancel
              </button>
              <button 
                type="button"
                style={{
                  background: 'linear-gradient(135deg, #EF4444 0%, #DC2626 100%)',
                  color: '#FFFFFF',
                  border: 'none',
                  borderRadius: '12px',
                  padding: '12px 18px',
                  fontWeight: 600,
                  fontSize: '0.9rem',
                  cursor: 'pointer',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: '6px'
                }}
                onClick={async () => { 
                  const targetMember = memberToDelete;
                  if (!targetMember) return;
                  const deletedId = targetMember.id; 
                  const updatedMembers = members.filter(m => String(m.id) !== String(deletedId));
                  markMemberAsDeleted(deletedId);
                  setMembers(updatedMembers); 
                  setIsDeleteConfirmOpen(false); 
                  setMemberToDelete(null); 
                  await deleteDocFromFirebase('samyuktha_members', deletedId, {
                    mobile: targetMember.mobile || (targetMember as any).phone
                  }); 
                  await setLocalStorageAsync('samyuktha_members', updatedMembers);
                }}
              >
                <Trash2 size={16} /> Delete Member
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Member Attendance Log Modal */}
      {isAttendanceModalOpen && attendanceMember && (
        <div className="modal-overlay" onClick={() => setIsAttendanceModalOpen(false)}>
          <div 
            className="modal-content attendance-modal-content" 
            style={{ maxWidth: '750px', width: '92%', maxHeight: '88vh', display: 'flex', flexDirection: 'column' }} 
            onClick={e => e.stopPropagation()}
          >
            <div className="modal-header">
              <div className="d-flex align-center gap-3">
                <div className="member-avatar-md">
                  {attendanceMember.photo ? (
                    <img src={attendanceMember.photo} alt={attendanceMember.name} />
                  ) : (
                    (attendanceMember.name || '?').charAt(0)
                  )}
                </div>
                <div>
                  <h2 className="modal-title" style={{ margin: 0, fontSize: '1.25rem' }}>
                    {attendanceMember.name} — Attendance Log
                  </h2>
                  <div className="d-flex align-center gap-2 mt-1 flex-wrap">
                    <span className="badge badge-member">{attendanceMember.plan}</span>
                    <span className="text-muted" style={{ fontSize: '0.82rem', display: 'inline-flex', alignItems: 'center', gap: '3px' }}>
                      <Phone size={12} />
                      {attendanceMember.mobile}
                    </span>
                    <span className={`status-badge ${(attendanceMember.status || 'Active').toLowerCase()}`}>
                      {attendanceMember.status || 'Active'}
                    </span>
                  </div>
                </div>
              </div>
              <button className="close-btn" onClick={() => setIsAttendanceModalOpen(false)} aria-label="Close">
                <X size={24} />
              </button>
            </div>

            {/* Quick Stats Grid */}
            <div className="attendance-modal-stats">
              <div className="att-stat-card">
                <span className="att-stat-label">Total Attended</span>
                <strong className="att-stat-num">{memberAttendanceLogs.length}</strong>
                <span className="att-stat-desc">Sessions on record</span>
              </div>
              <div className="att-stat-card">
                <span className="att-stat-label">This Month</span>
                <strong className="att-stat-num">{thisMonthAttendanceCount}</strong>
                <span className="att-stat-desc">{currentMonthName} {currentYear}</span>
              </div>
              <div className="att-stat-card">
                <span className="att-stat-label">This Week</span>
                <strong className="att-stat-num">{thisWeekAttendanceCount}</strong>
                <span className="att-stat-desc">Past 7 days</span>
              </div>
              <div className="att-stat-card">
                <span className="att-stat-label">Last Check-in</span>
                <strong className="att-stat-num-sm">{latestSessionText}</strong>
                <span className="att-stat-desc">{latestSessionSub}</span>
              </div>
            </div>

            {/* Search / Filter Row */}
            <div className="d-flex justify-between align-center gap-2 my-3 flex-wrap">
              <div className="search-bar inline" style={{ width: '100%', maxWidth: '320px', marginBottom: 0 }}>
                <Search size={16} className="search-icon" />
                <input 
                  type="text" 
                  placeholder="Filter by date, class, method..." 
                  className="search-input" 
                  value={attendanceSearchQuery}
                  onChange={e => setAttendanceSearchQuery(e.target.value)}
                  style={{ fontSize: '0.85rem', padding: '0.5rem 0.75rem 0.5rem 2.2rem' }}
                />
              </div>
              <span className="text-muted" style={{ fontSize: '0.82rem', whiteSpace: 'nowrap' }}>
                Showing {filteredMemberLogs.length} of {memberAttendanceLogs.length} entries
              </span>
            </div>

            {/* Logs List Table */}
            <div className="attendance-log-scroll">
              {filteredMemberLogs.length > 0 ? (
                <table className="attendance-table-modal">
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Time</th>
                      <th>Class Type</th>
                      <th>Method</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredMemberLogs.map((log, idx) => (
                      <tr key={log.id || idx}>
                        <td>
                          <div className="d-flex align-center gap-2">
                            <Calendar size={13} className="text-muted" />
                            <span style={{ fontWeight: 600 }}>{formatDate(log.date)}</span>
                          </div>
                        </td>
                        <td>
                          <div className="d-flex align-center gap-1 text-muted" style={{ fontSize: '0.85rem' }}>
                            <Clock size={13} />
                            <span>{log.time || '--:--'}</span>
                          </div>
                        </td>
                        <td>
                          <span className="class-pill">{log.classType || 'General Yoga Session'}</span>
                        </td>
                        <td>
                          <span className={`method-badge ${(log.method || 'Manual').toLowerCase()}`}>
                            {log.method || 'Manual'}
                          </span>
                        </td>
                        <td>
                          <span className="status-present">
                            <CheckCircle2 size={14} />
                            <span>{log.status || 'Present'}</span>
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              ) : (
                <div className="empty-attendance-box">
                  <CalendarCheck size={40} className="empty-icon" />
                  <h4>No Attendance Logs Found</h4>
                  <p>
                    {attendanceSearchQuery
                      ? `No records match "${attendanceSearchQuery}".`
                      : `No attendance has been logged yet for ${attendanceMember.name}.`}
                  </p>
                </div>
              )}
            </div>

            <div className="modal-actions" style={{ marginTop: '1.25rem' }}>
              <button type="button" className="btn-secondary" onClick={() => setIsAttendanceModalOpen(false)}>
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default Membership;

import React, { useState, useEffect } from 'react';
import { Search, Calendar, UserPlus, X, Activity, Dumbbell, Trash2, Plus, Star, Edit2, Check, MessageSquare, AlertCircle, Clock, User, DollarSign, Download } from 'lucide-react';
import { ZOHO_LEADS } from '../data/zohoLeads';
import { 
  getLocalStorage, 
  setLocalStorage, 
  setLocalStorageAsync,
  onFirebaseUpdate, 
  fetchCollectionFromFirebase,
  deleteDocFromFirebase,
  getDeletedLeadIds,
  markLeadAsDeleted,
  getDeletedNoteIds,
  markNoteAsDeleted,
  sanitizeLeadsData
} from '../lib/storageSync';
import './Leads.css';

type TrialStatus = 'Pending' | 'Trial Completed' | 'Trial Postponed' | 'Membership Purchased';

export interface FollowUpNote {
  id: string;
  category: 'General' | 'Progress' | 'Concern' | 'Payment' | 'Trial' | 'Schedule';
  text: string;
  timestamp: string; // ISO string
  followUpDate?: string; // Optional future date
  completed: boolean;
}

export interface Lead {
  id: number;
  firstName: string;
  lastName: string;
  mobile: string;
  gender: string;
  age: string;
  bodyWeight: string;
  healthCondition0: string;
  healthCondition1: string;
  trialTime: string;
  yogaExperience: string;
  trialDate: string;
  status?: TrialStatus | '';
  priority?: number; // 0 to 5
  notes?: FollowUpNote[];
  bookingId?: string;
  booking_id?: string;
  passNumber?: string;
  pass_number?: string;
  [key: string]: any;
}

type FilterPeriod = 'week' | 'month' | 'quarter' | 'year' | 'all';
type SortOrder = 'asc' | 'desc';

const LEAD_NOTES_BACKUP_KEY = 'samyuktha_lead_notes_backup';

function getNotesBackupMap(): Record<string, FollowUpNote[]> {
  try {
    return getLocalStorage<Record<string, FollowUpNote[]>>(LEAD_NOTES_BACKUP_KEY, {});
  } catch {
    return {};
  }
}

function getNotesBackup(leadId: string | number): FollowUpNote[] {
  const map = getNotesBackupMap();
  const deletedNoteIds = getDeletedNoteIds();
  const notes = Array.isArray(map[String(leadId)]) ? map[String(leadId)] : [];
  return notes.filter(n => !deletedNoteIds.has(String(n.id)));
}

function saveNotesBackup(leadId: string | number, notes: FollowUpNote[]): void {
  try {
    const map = getNotesBackupMap();
    const deletedNoteIds = getDeletedNoteIds();
    map[String(leadId)] = notes.filter(n => !deletedNoteIds.has(String(n.id)));
    setLocalStorage(LEAD_NOTES_BACKUP_KEY, map);
  } catch {
    // ignore
  }
}

function removeNotesBackup(leadId: string | number): void {
  try {
    const map = getNotesBackupMap();
    delete map[String(leadId)];
    setLocalStorage(LEAD_NOTES_BACKUP_KEY, map);
  } catch {
    // ignore
  }
}

const Leads: React.FC = () => {
  const [filterPeriod, setFilterPeriod] = useState<FilterPeriod>('all');
  const [filterPriority, setFilterPriority] = useState<string>('all');
  const [sortBy, setSortBy] = useState<'date' | 'priority'>('date');
  const [sortOrder, setSortOrder] = useState<SortOrder>('desc');
  const [searchQuery, setSearchQuery] = useState('');
  
  const [selectedLead, setSelectedLead] = useState<Lead | null>(null);
  const [leadToDelete, setLeadToDelete] = useState<Lead | null>(null);
  const [addMemberSuccess, setAddMemberSuccess] = useState(false);
  const [noteSuccessMessage, setNoteSuccessMessage] = useState(false);
  
  const [isAddingLead, setIsAddingLead] = useState(false);
  const [newLead, setNewLead] = useState<Partial<Lead>>({ status: 'Pending', priority: 0 });

  const [activeTab, setActiveTab] = useState<'profile' | 'timeline'>('profile');
  const [newNote, setNewNote] = useState<Partial<FollowUpNote>>({ category: 'General', text: '', followUpDate: '' });
  
  const [leads, setLeads] = useState<Lead[]>(() => {
    const saved = getLocalStorage<Lead[]>('samyuktha_leads', []);
    const baseList = Array.isArray(saved) && saved.length > 0 ? saved : ZOHO_LEADS;
    const existingMobiles = new Set(
      baseList.map(l => (l.mobile ? String(l.mobile).replace(/\D/g, '').slice(-10) : ''))
    );
    const missing = ZOHO_LEADS.filter(zl => {
      const mob = zl.mobile ? String(zl.mobile).replace(/\D/g, '').slice(-10) : '';
      return mob && !existingMobiles.has(mob);
    });
    const combined = missing.length > 0 ? [...baseList, ...missing] : baseList;
    const sanitized = sanitizeLeadsData(combined) as Lead[];
    const notesBackup = getNotesBackupMap();
    const deletedNoteIds = getDeletedNoteIds();
    return sanitized.map(l => {
      const bNotes = (notesBackup[String(l.id)] || []).filter(n => !deletedNoteIds.has(String(n.id)));
      const lNotes = (Array.isArray(l.notes) ? l.notes : []).filter(n => !deletedNoteIds.has(String(n.id)));
      const effective = lNotes.length > 0 ? lNotes : bNotes;
      return { ...l, notes: effective };
    });
  });

  useEffect(() => {
    // Automatically ensure all Zoho form leads are saved in localStorage
    const saved = getLocalStorage<Lead[]>('samyuktha_leads', []);
    const baseList = Array.isArray(saved) && saved.length > 0 ? saved : [];
    const existingMobiles = new Set(
      baseList.map(l => (l.mobile ? String(l.mobile).replace(/\D/g, '').slice(-10) : ''))
    );
    const missing = ZOHO_LEADS.filter(zl => {
      const mob = zl.mobile ? String(zl.mobile).replace(/\D/g, '').slice(-10) : '';
      return mob && !existingMobiles.has(mob);
    });
    if (missing.length > 0 || baseList.length === 0) {
      const merged = [...baseList, ...missing];
      const sanitized = sanitizeLeadsData(merged) as Lead[];
      setLeads(sanitized);
      setLocalStorageAsync('samyuktha_leads', sanitized);
      window.dispatchEvent(new Event('storage'));
    }
  }, []);

  useEffect(() => {
    fetchCollectionFromFirebase('samyuktha_leads', []).then(data => {
      if (Array.isArray(data) && data.length > 0) {
        const sanitized = sanitizeLeadsData(data) as Lead[];
        const notesBackup = getNotesBackupMap();
        const deletedNoteIds = getDeletedNoteIds();
        const enriched = sanitized.map(remoteLead => {
          const bNotes = (notesBackup[String(remoteLead.id)] || []).filter(n => !deletedNoteIds.has(String(n.id)));
          const currentNotes = (Array.isArray(remoteLead.notes) ? remoteLead.notes : []).filter(n => !deletedNoteIds.has(String(n.id)));
          const effective = currentNotes.length > 0 ? currentNotes : bNotes;
          return { ...remoteLead, notes: effective };
        });

        // Ensure remote fetch preserves Zoho leads
        const existingMobiles = new Set(
          enriched.map(l => (l.mobile ? String(l.mobile).replace(/\D/g, '').slice(-10) : ''))
        );
        const missing = ZOHO_LEADS.filter(zl => {
          const mob = zl.mobile ? String(zl.mobile).replace(/\D/g, '').slice(-10) : '';
          return mob && !existingMobiles.has(mob);
        });
        const combined = missing.length > 0 ? [...enriched, ...missing] : enriched;

        setLeads(combined);
      }
    }).catch(() => {});
  }, []);

  useEffect(() => {
    const unsubscribe = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_leads' && Array.isArray(event.data)) {
        const sanitized = sanitizeLeadsData(event.data) as Lead[];
        const notesBackup = getNotesBackupMap();
        const deletedNoteIds = getDeletedNoteIds();
        const enriched = sanitized.map(remoteLead => {
          const bNotes = (notesBackup[String(remoteLead.id)] || []).filter(n => !deletedNoteIds.has(String(n.id)));
          const currentNotes = (Array.isArray(remoteLead.notes) ? remoteLead.notes : []).filter(n => !deletedNoteIds.has(String(n.id)));
          const effective = currentNotes.length > 0 ? currentNotes : bNotes;
          return { ...remoteLead, notes: effective };
        });
        setLeads(enriched);

        setSelectedLead(prev => {
          if (!prev) return null;
          const deletedLeadIds = getDeletedLeadIds();
          if (deletedLeadIds.has(String(prev.id))) return null;
          const matching = enriched.find(l => String(l.id) === String(prev.id));
          return matching || prev;
        });
      }
    });
    return unsubscribe;
  }, []);

  const saveLeads = (updatedLeads: Lead[]) => {
    const sanitized = sanitizeLeadsData(updatedLeads) as Lead[];
    setLeads(sanitized);
    setLocalStorageAsync('samyuktha_leads', sanitized);
    window.dispatchEvent(new Event('storage'));
  };

  const handleAddLeadSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newLead.firstName || !newLead.mobile) return;
    
    const lead: Lead = {
      id: Date.now(),
      firstName: newLead.firstName || '',
      lastName: newLead.lastName || '',
      mobile: newLead.mobile || '',
      gender: newLead.gender || 'Female',
      age: newLead.age || '',
      bodyWeight: newLead.bodyWeight || '',
      healthCondition0: newLead.healthCondition0 || '',
      healthCondition1: newLead.healthCondition1 || '',
      trialTime: newLead.trialTime || '07:00 AM - 08:00 AM',
      yogaExperience: newLead.yogaExperience || 'Beginner',
      trialDate: newLead.trialDate || '',
      status: 'Pending',
      priority: newLead.priority || 0,
      notes: []
    };

    saveLeads([...leads, lead]);
    setIsAddingLead(false);
    setNewLead({ status: 'Pending', priority: 0 });
  };

  const handleUpdateLeadField = (leadId: number | string, field: keyof Lead, value: any) => {
    if (field === 'notes' && Array.isArray(value)) {
      saveNotesBackup(leadId, value);
    }

    const exists = leads.some(l => String(l.id) === String(leadId));
    let updated: Lead[];
    if (exists) {
      updated = leads.map(l => String(l.id) === String(leadId) ? { ...l, [field]: value } : l);
    } else if (selectedLead && String(selectedLead.id) === String(leadId)) {
      updated = [{ ...selectedLead, [field]: value }, ...leads];
    } else {
      updated = leads;
    }

    setLeads(updated);
    setLocalStorageAsync('samyuktha_leads', updated);
    window.dispatchEvent(new Event('storage'));

    setSelectedLead(prev => {
      if (prev && String(prev.id) === String(leadId)) {
        return { ...prev, [field]: value };
      }
      return prev;
    });
  };

  const handleAddNote = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedLead || !newNote.text?.trim()) return;

    const note: FollowUpNote = {
      id: Date.now().toString(),
      category: (newNote.category as any) || 'General',
      text: newNote.text.trim(),
      timestamp: new Date().toISOString(),
      followUpDate: newNote.followUpDate || undefined,
      completed: false
    };

    const currentNotes = Array.isArray(selectedLead.notes) && selectedLead.notes.length > 0 
      ? selectedLead.notes 
      : getNotesBackup(selectedLead.id);
    const updatedNotes = [note, ...currentNotes];
    
    saveNotesBackup(selectedLead.id, updatedNotes);
    handleUpdateLeadField(selectedLead.id, 'notes', updatedNotes);
    setNewNote({ category: 'General', text: '', followUpDate: '' });
    
    setNoteSuccessMessage(true);
    setTimeout(() => setNoteSuccessMessage(false), 2500);
  };

  const handleToggleNoteComplete = (noteId: string) => {
    if (!selectedLead) return;
    const currentNotes = Array.isArray(selectedLead.notes) && selectedLead.notes.length > 0 
      ? selectedLead.notes 
      : getNotesBackup(selectedLead.id);
    const updatedNotes = currentNotes.map(n => n.id === noteId ? { ...n, completed: !n.completed } : n);
    saveNotesBackup(selectedLead.id, updatedNotes);
    handleUpdateLeadField(selectedLead.id, 'notes', updatedNotes);
  };

  const handleDeleteNote = (noteId: string) => {
    if (!selectedLead) return;
    markNoteAsDeleted(noteId);
    const currentNotes = Array.isArray(selectedLead.notes) && selectedLead.notes.length > 0 
      ? selectedLead.notes 
      : getNotesBackup(selectedLead.id);
    const updatedNotes = currentNotes.filter(n => String(n.id) !== String(noteId));
    saveNotesBackup(selectedLead.id, updatedNotes);
    handleUpdateLeadField(selectedLead.id, 'notes', updatedNotes);
  };

  const handleOpenLead = (lead: Lead) => {
    const deletedNoteIds = getDeletedNoteIds();
    const backupNotes = (getNotesBackup(lead.id) || []).filter(n => !deletedNoteIds.has(String(n.id)));
    const rawNotes = (Array.isArray(lead.notes) ? lead.notes : []).filter(n => !deletedNoteIds.has(String(n.id)));
    const effectiveNotes = rawNotes.length > 0 ? rawNotes : backupNotes;
    setSelectedLead({ ...lead, notes: effectiveNotes });
    setActiveTab('profile');
  };

  const handleAddAsMember = async (lead: Lead) => {
    // 1. Fetch current members to avoid duplicates & compute updated members list
    const currentMembers = getLocalStorage<any[]>('samyuktha_members', []);
    const cleanLeadMobile = (lead.mobile || '').replace(/\D/g, '');
    const alreadyExists = currentMembers.find(m => {
      const mMobile = (m.mobile || m.phone || '').replace(/\D/g, '');
      return cleanLeadMobile && mMobile === cleanLeadMobile;
    });

    // 2. Fetch available packages to select default active plan
    const savedPackages = getLocalStorage<any[]>('samyuktha_packages', []);
    const defaultPackage = savedPackages.length > 0 ? savedPackages[0] : null;
    const planName = defaultPackage?.name || 'Monthly Unlimited';
    const startDate = new Date().toISOString().split('T')[0];

    // Compute expiration date (1 month default)
    const expDate = new Date();
    expDate.setMonth(expDate.getMonth() + 1);
    const expires = expDate.toISOString().split('T')[0];

    let updatedMembers: any[];
    if (alreadyExists) {
      updatedMembers = currentMembers.map(m => m.id === alreadyExists.id ? {
        ...m,
        status: 'Active',
        plan: m.plan || planName,
        expires: m.expires || expires,
        startDate: m.startDate || startDate
      } : m);
    } else {
      const newMemberObj = {
        id: Date.now(),
        name: `${lead.firstName || ''} ${lead.lastName || ''}`.trim() || 'New Member',
        firstName: lead.firstName || '',
        lastName: lead.lastName || '',
        mobile: lead.mobile || '',
        phone: lead.mobile || '',
        gender: lead.gender || 'Female',
        age: lead.age ? String(lead.age) : '',
        plan: planName,
        startDate: startDate,
        expires: expires,
        status: 'Active',
        bodyWeight: lead.bodyWeight ? String(lead.bodyWeight) : '',
        healthConditions: [lead.healthCondition0, lead.healthCondition1, lead.healthConditions].filter(Boolean).join(', '),
        yogaExperience: lead.yogaExperience || '',
        preferredSlot: lead.preferredSlot || lead.trialTime || lead.timeSlot || '',
        customMessage: `Converted from Trial Lead (Booking ID: ${lead.bookingId || (lead as any).booking_id || 'Direct'})`,
        photo: ''
      };
      updatedMembers = [newMemberObj, ...currentMembers];
    }

    // Persist members immediately to localStorage and Supabase Cloud
    await setLocalStorageAsync('samyuktha_members', updatedMembers);

    // Update lead status to 'Membership Purchased'
    handleUpdateLeadField(lead.id, 'status', 'Membership Purchased');

    // Keep prefill in sync so Membership page recognizes it if visited
    const prefill = {
      name: `${lead.firstName || ''} ${lead.lastName || ''}`.trim() || lead.name || 'New Member',
      phone: lead.mobile || lead.phone || '',
      email: '',
      gender: lead.gender || 'Female',
      age: lead.age ? String(lead.age) : '',
      plan: planName,
      source: `Trial Lead | Trial Date: ${lead.trialDate || 'N/A'} | Exp: ${lead.yogaExperience || 'General'}`,
      joinDate: startDate
    };
    setLocalStorage('samyuktha_prefill_member', prefill);
    window.dispatchEvent(new Event('storage'));

    setAddMemberSuccess(true);
    setTimeout(() => setAddMemberSuccess(false), 3500);
  };

  const handleDeleteLead = async (leadId: number | string) => {
    const lead = leads.find(l => String(l.id) === String(leadId)) || selectedLead || leadToDelete;
    const bookingId = lead?.bookingId || (lead as any)?.booking_id;
    const passNumber = lead?.passNumber || (lead as any)?.pass_number;
    const mobile = lead?.mobile || (lead as any)?.phone;

    markLeadAsDeleted(leadId, bookingId, passNumber);
    removeNotesBackup(leadId);
    if (bookingId) removeNotesBackup(bookingId);
    if (passNumber) removeNotesBackup(passNumber);

    const extraMeta = {
      bookingId: bookingId ? String(bookingId) : undefined,
      passNumber: passNumber ? String(passNumber) : undefined,
      mobile: mobile ? String(mobile) : undefined
    };

    await deleteDocFromFirebase('samyuktha_leads', leadId, extraMeta);

    setLeads(prevLeads => {
      const updated = prevLeads.filter(l => {
        if (String(l.id) === String(leadId)) return false;
        if (bookingId && String(l.bookingId || (l as any).booking_id) === String(bookingId)) return false;
        if (passNumber && String(l.passNumber || (l as any).pass_number) === String(passNumber)) return false;
        return true;
      });
      setLocalStorageAsync('samyuktha_leads', updated);
      window.dispatchEvent(new Event('storage'));
      return updated;
    });

    if (selectedLead && (
      String(selectedLead.id) === String(leadId) ||
      (bookingId && String(selectedLead.bookingId || (selectedLead as any).booking_id) === String(bookingId))
    )) {
      setSelectedLead(null);
    }
    if (leadToDelete && String(leadToDelete.id) === String(leadId)) setLeadToDelete(null);
  };

  const parseLeadDate = (dateStr: string): number => {
    if (!dateStr) return Number.MAX_SAFE_INTEGER;
    const isoDate = new Date(dateStr);
    if (!isNaN(isoDate.getTime())) return isoDate.getTime();
    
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
        return new Date(year, monthMap[monthStr], day).getTime();
      }
    }
    return Number.MAX_SAFE_INTEGER;
  };

  const isDateInPeriod = (dateStr: string, period: FilterPeriod) => {
    if (!dateStr) return period === 'all';
    const timestamp = parseLeadDate(dateStr);
    if (timestamp === Number.MAX_SAFE_INTEGER) return false;
    
    const d = new Date(timestamp);
    const now = new Date();
    const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const diffDays = (d.getTime() - startOfToday.getTime()) / (1000 * 3600 * 24);

    if (period === 'all') return true;
    if (period === 'week') return Math.abs(diffDays) <= 7;
    if (period === 'month') return Math.abs(diffDays) <= 30;
    if (period === 'quarter') return Math.abs(diffDays) <= 90;
    if (period === 'year') return Math.abs(diffDays) <= 365;
    return false;
  };

  const filteredLeads = leads
    .filter(l => {
      if (!l) return false;
      const firstName = l.firstName || l.first_name || '';
      const lastName = l.lastName || l.last_name || '';
      const fullName = l.name || `${firstName} ${lastName}`.trim();
      const mobile = String(l.mobile || l.phone || '');

      const nameMatch = `${firstName} ${lastName} ${fullName}`.toLowerCase().includes(searchQuery.toLowerCase());
      const mobileMatch = mobile.includes(searchQuery);
      if (!nameMatch && !mobileMatch) return false;

      if (!isDateInPeriod(l.trialDate, filterPeriod)) return false;

      const p = Number(l.priority || 0);
      if (filterPriority === '5') return p === 5;
      if (filterPriority === '4plus') return p >= 4;
      if (filterPriority === '3plus') return p >= 3;
      if (filterPriority === '1to2') return p >= 1 && p <= 2;
      if (filterPriority === '0') return p === 0;

      return true;
    })
    .sort((a, b) => {
      if (sortBy === 'priority') {
        const diff = Number(b?.priority || 0) - Number(a?.priority || 0);
        if (diff !== 0) return sortOrder === 'asc' ? -diff : diff;
      }
      const dateA = parseLeadDate(a?.trialDate);
      const dateB = parseLeadDate(b?.trialDate);
      if (dateA === dateB) return Number(a?.id || 0) - Number(b?.id || 0);
      return sortOrder === 'asc' ? dateA - dateB : dateB - dateA;
    });

  const groupedLeads = filteredLeads.reduce((acc, lead) => {
    let group = 'No Trial Date';
    if (lead.trialDate) {
      const ts = parseLeadDate(lead.trialDate);
      if (ts !== Number.MAX_SAFE_INTEGER) {
        const d = new Date(ts);
        group = d.toLocaleString('default', { month: 'long', year: 'numeric' });
      }
    }
    if (!acc[group]) acc[group] = [];
    acc[group].push(lead);
    return acc;
  }, {} as Record<string, Lead[]>);

  const getLeadStatusClass = (status?: string) => {
    switch (status) {
      case 'Trial Completed': return 'status-completed';
      case 'Trial Postponed': return 'status-postponed';
      case 'Membership Purchased': return 'status-purchased';
      case 'Pending':
      default: return 'status-pending';
    }
  };

  const renderPriorityStars = (
    priority: number = 0, 
    isInteractive: boolean = false, 
    onChange?: (val: number) => void,
    size?: number
  ) => {
    const starSize = size || (isInteractive ? 16 : 14);
    return (
      <div 
        className="d-flex align-center" 
        style={{ gap: '3px', display: 'inline-flex' }}
        onClick={e => isInteractive && e.stopPropagation()}
      >
        {[1, 2, 3, 4, 5].map(star => (
          <button
            key={star}
            type="button"
            className="lead-star-btn"
            style={{
              background: 'none',
              border: 'none',
              padding: '1px',
              cursor: isInteractive ? 'pointer' : 'default',
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center',
              borderRadius: '4px'
            }}
            title={isInteractive ? `Rate ${star} star${star > 1 ? 's' : ''} (Click to toggle)` : `${priority} stars`}
            onClick={(e) => {
              if (isInteractive && onChange) {
                e.stopPropagation();
                onChange(star);
              }
            }}
          >
            <Star
              size={starSize}
              fill={star <= priority ? '#F59E0B' : 'transparent'}
              color={star <= priority ? '#F59E0B' : '#CBD5E1'}
              style={{ transition: 'transform 0.15s ease, fill 0.15s ease' }}
            />
          </button>
        ))}
      </div>
    );
  };

  const renderNoteIcon = (category: string) => {
    switch(category) {
      case 'General': return <MessageSquare size={16} />;
      case 'Progress': return <Activity size={16} />;
      case 'Concern': return <AlertCircle size={16} />;
      case 'Payment': return <DollarSign size={16} />;
      case 'Trial': return <Dumbbell size={16} />;
      case 'Schedule': return <Calendar size={16} />;
      default: return <MessageSquare size={16} />;
    }
  };

  const handleExportCSV = () => {
    if (filteredLeads.length === 0) {
      alert('No trial bookings found to export for the selected filters.');
      return;
    }

    const headers = [
      'Booking ID / Pass No',
      'First Name',
      'Last Name',
      'Full Name',
      'Mobile Number',
      'Gender',
      'Age',
      'Body Weight (kg)',
      'Yoga Experience',
      'Preferred Slot',
      'Trial Date',
      'Priority Rating',
      'Status',
      'Health Conditions',
      'Has Yoga Mat',
      'Created At'
    ];

    const rows = filteredLeads.map(l => {
      const firstName = l.firstName || l.first_name || '';
      const lastName = l.lastName || l.last_name || '';
      const fullName = l.name || `${firstName} ${lastName}`.trim() || 'Lead';
      const healthStr = Array.isArray(l.healthConditions)
        ? l.healthConditions.join('; ')
        : (l.healthConditions || '');

      return [
        `"${(l.bookingId || l.passNumber || `SY-${l.id}`).replace(/"/g, '""')}"`,
        `"${firstName.replace(/"/g, '""')}"`,
        `"${lastName.replace(/"/g, '""')}"`,
        `"${fullName.replace(/"/g, '""')}"`,
        `"${(l.mobile || l.phone || '').replace(/"/g, '""')}"`,
        `"${(l.gender || '').replace(/"/g, '""')}"`,
        `"${l.age || ''}"`,
        `"${l.bodyWeight || ''}"`,
        `"${(l.yogaExperience || '').replace(/"/g, '""')}"`,
        `"${(l.preferredSlot || l.trialTime || '').replace(/"/g, '""')}"`,
        `"${(l.trialDate || '').replace(/"/g, '""')}"`,
        `"${l.priority || 0} Stars"`,
        `"${(l.status || 'Pending').replace(/"/g, '""')}"`,
        `"${healthStr.replace(/"/g, '""')}"`,
        `"${(l.hasYogaMat || '').replace(/"/g, '""')}"`,
        `"${l.createdAt ? new Date(l.createdAt).toLocaleDateString() : ''}"`
      ];
    });

    const csvContent = 'data:text/csv;charset=utf-8,\uFEFF' + [headers.join(','), ...rows.map(e => e.join(','))].join('\n');
    const encodedUri = encodeURI(csvContent);
    const link = document.createElement('a');
    link.setAttribute('href', encodedUri);
    const todayStr = new Date().toISOString().split('T')[0];
    link.setAttribute('download', `trial_bookings_export_${filterPeriod}_${todayStr}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <div className="page-container" style={{ paddingLeft: '16px', paddingRight: '16px', backgroundColor: '#fffbf2' }}>
      <div className="page-header d-flex justify-between align-center flex-wrap" style={{ gap: '1rem' }}>
        <div>
          <h1 className="page-title" style={{ textAlign: 'center', fontSize: '18px' }}>Trial Bookings & Enquiries</h1>
          <p className="page-subtitle" style={{ textAlign: 'center', fontSize: '14px' }}>Track, follow up, and manage trial class registrations.</p>
        </div>
        <div className="filter-chip-container">
          {(['week', 'month', 'quarter', 'year', 'all'] as FilterPeriod[]).map(p => (
            <button
              key={p}
              className={`filter-chip ${filterPeriod === p ? 'active' : ''}`}
              onClick={() => setFilterPeriod(p)}
              style={{ fontSize: '13.75px' }}
            >
              {p.charAt(0).toUpperCase() + p.slice(1)}
            </button>
          ))}
        </div>
      </div>

      <div className="leads-dashboard">
        <div className="leads-controls glass-panel">
          <div className="search-bar inline search-bar-mobile">
            <Search size={18} className="search-icon" />
            <input
              type="text"
              placeholder="Search by name or mobile..."
              className="search-input"
              value={searchQuery}
              onChange={e => setSearchQuery(e.target.value)}
            />
          </div>
          <div className="leads-actions-row">
            <div className="leads-filter-inputs">
              <select
                className="lead-select-input"
                value={filterPriority}
                onChange={e => setFilterPriority(e.target.value)}
                title="Filter leads by Priority rating"
              >
                <option value="all">⭐ All Priorities</option>
                <option value="5">⭐⭐⭐⭐⭐ 5 Stars Only</option>
                <option value="4plus">⭐⭐⭐⭐ 4+ Stars (High)</option>
                <option value="3plus">⭐⭐⭐ 3+ Stars (Interested)</option>
                <option value="1to2">⭐ 1-2 Stars (Cold)</option>
                <option value="0">⚪ Unrated (0 Stars)</option>
              </select>

              <button 
                type="button"
                className="btn-secondary sort-toggle-btn" 
                onClick={() => {
                  if (sortBy === 'priority') {
                    setSortBy('date');
                    setSortOrder('desc');
                  } else {
                    setSortOrder(sortOrder === 'asc' ? 'desc' : 'asc');
                  }
                }}
                title="Toggle sort order"
              >
                {sortBy === 'priority' ? `Priority (${sortOrder === 'asc' ? 'Low-High' : 'High-Low'})` : `Date: ${sortOrder === 'asc' ? 'Ascending' : 'Descending'}`}
              </button>
            </div>

            <div className="leads-primary-actions">
              <button 
                type="button"
                className="btn-secondary export-btn"
                onClick={handleExportCSV}
                title="Export trial bookings as CSV"
              >
                <Download size={16} /> Export
              </button>

              <button type="button" className="btn-primary add-lead-btn" onClick={() => setIsAddingLead(true)}>
                <Plus size={18} /> Add Trial Lead
              </button>
            </div>
          </div>
        </div>

        {Object.keys(groupedLeads).length === 0 ? (
           <div className="glass-panel" style={{ padding: '3rem', textAlign: 'center', color: 'var(--text-muted)' }}>
             No leads found. Add a lead or change your search/filter.
           </div>
        ) : (
          Object.entries(groupedLeads).map(([monthGroup, monthLeads]) => (
            <div key={monthGroup} className="data-table-container glass-panel mb-4">
              <div className="table-header-row d-flex justify-between align-center px-4 py-3 border-bottom" style={{ backgroundColor: 'rgba(248, 250, 252, 0.5)', paddingLeft: '0px', marginLeft: '0px', marginTop: '5px', marginBottom: '3px' }}>
                <h3 style={{ margin: 0, color: 'var(--primary)', textAlign: 'center', fontSize: '16.3px', width: '150px', height: '30px', paddingTop: '4px' }}>
                  <Calendar size={18} style={{ marginRight: '0.5rem', verticalAlign: 'text-bottom' }} />
                  {monthGroup}
                </h3>
                <span className="text-xs text-muted" style={{ paddingLeft: '25px', paddingRight: '25px', fontSize: '14px', fontWeight: 'bold' }}>{monthLeads.length} {monthLeads.length === 1 ? 'lead' : 'leads'}</span>
              </div>
              <div className="table-responsive">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Name</th>
                      <th>Mobile</th>
                      <th 
                        style={{ cursor: 'pointer', userSelect: 'none' }}
                        onClick={() => {
                          if (sortBy === 'priority') {
                            setSortOrder(sortOrder === 'asc' ? 'desc' : 'asc');
                          } else {
                            setSortBy('priority');
                            setSortOrder('desc');
                          }
                        }}
                        title="Click to sort by Priority Rating"
                      >
                        Priority {sortBy === 'priority' ? (sortOrder === 'asc' ? '▲' : '▼') : '↕'}
                      </th>
                      <th>Trial Date</th>
                      <th>Trial Timing</th>
                      <th>Status</th>
                      <th>Notes</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {monthLeads.map((lead) => (
                      <tr key={lead.id} onClick={() => handleOpenLead(lead)} style={{ cursor: 'pointer' }}>
                        <td>
                          <div className="lead-name-cell">
                            <div className="lead-avatar">
                              {((lead.firstName || lead.first_name || lead.name || 'L').trim().charAt(0) || 'L').toUpperCase()}
                            </div>
                            <div>
                              <span style={{ fontWeight: 500 }}>
                                {lead.firstName || lead.first_name || ''} {lead.lastName || lead.last_name || ''}
                                {!lead.firstName && !lead.lastName && (lead.name || 'Lead')}
                              </span>
                              <div className="text-xs text-muted mt-1">{lead.gender || 'Member'} · {lead.age ? `${lead.age} yrs` : 'Trial'}</div>
                            </div>
                          </div>
                        </td>
                        <td>{lead.mobile || lead.phone || '—'}</td>
                        <td onClick={(e) => e.stopPropagation()}>
                          {renderPriorityStars(
                            lead.priority || 0,
                            true,
                            (starVal) => {
                              const nextVal = (lead.priority || 0) === starVal ? 0 : starVal;
                              handleUpdateLeadField(lead.id, 'priority', nextVal);
                            },
                            17
                          )}
                        </td>
                        <td>
                          {lead.trialDate ? (
                            <div className="d-flex align-center gap-2">
                              <Calendar size={14} className="text-muted" />
                              <span style={{ fontWeight: 600 }}>{lead.trialDate}</span>
                            </div>
                          ) : <span className="text-muted">—</span>}
                        </td>
                        <td>
                          <div className="d-flex align-center gap-1.5" style={{ color: '#0369A1', fontWeight: 600, fontSize: '0.82rem', backgroundColor: '#E0F2FE', padding: '4px 8px', borderRadius: '6px', display: 'inline-flex' }}>
                            <Clock size={13} style={{ color: '#0284C7' }} />
                            <span>{lead.trialTime || lead.trial_time || lead.timeSlot || lead.preferredSlot || '07:00 AM - 08:00 AM'}</span>
                          </div>
                        </td>
                        <td>
                          <select
                            className={`status-select ${getLeadStatusClass(lead.status)}`}
                            value={lead.status || 'Pending'}
                            onChange={(e) => handleUpdateLeadField(lead.id, 'status', e.target.value)}
                            onClick={(e) => e.stopPropagation()}
                          >
                            <option value="Pending">⏳ Pending</option>
                            <option value="Trial Completed">✅ Completed</option>
                            <option value="Trial Postponed">📅 Postponed</option>
                            <option value="Membership Purchased">🎉 Purchased</option>
                          </select>
                        </td>
                        <td>
                          <div className="d-flex align-center gap-1 text-xs text-muted">
                            <MessageSquare size={14} />
                            {(() => {
                              const deletedNoteIds = getDeletedNoteIds();
                              const raw = Array.isArray(lead.notes) && lead.notes.length > 0 ? lead.notes : getNotesBackup(lead.id);
                              return raw.filter(n => !deletedNoteIds.has(String(n?.id))).length;
                            })()}
                          </div>
                        </td>
                        <td>
                          <div className="d-flex align-center gap-2">
                            <button className="btn-link" onClick={() => handleOpenLead(lead)}>View / Follow Up</button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          ))
        )}
      </div>

      {/* Luxury Add Trial Lead Modal */}
      {isAddingLead && (
        <div className="lead-sheet-overlay" onClick={() => setIsAddingLead(false)}>
          <div className="lead-sheet-card" onClick={e => e.stopPropagation()} style={{ maxWidth: '640px' }}>
            <div className="lead-drag-handle" />

            {/* Header */}
            <div className="lead-sheet-header">
              <div className="lead-header-row">
                <div className="lead-profile-summary">
                  <div className="lead-avatar-badge" style={{ background: 'linear-gradient(135deg, #E65100 0%, #F59E0B 100%)', boxShadow: '0 4px 14px rgba(230, 81, 0, 0.25)' }}>
                    <Plus size={22} color="#FFF" />
                  </div>
                  <div className="lead-headline">
                    <h2 className="lead-title-name">Add Trial Lead</h2>
                    <div className="lead-sub-meta">
                      Register a prospective student for their introductory trial class
                    </div>
                  </div>
                </div>
                <button
                  className="lead-close-icon-btn"
                  onClick={() => setIsAddingLead(false)}
                  title="Close"
                  aria-label="Close"
                >
                  <X size={18} />
                </button>
              </div>
            </div>

            <form onSubmit={handleAddLeadSubmit} style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0 }}>
              <div className="lead-sheet-body">
                {/* Section 1: Contact Details */}
                <div className="lead-section-card">
                  <div className="lead-section-title">
                    <User size={14} /> Contact Information
                  </div>
                  <div className="lead-grid-2 mb-3">
                    <div className="lead-field-group">
                      <label>First Name *</label>
                      <input
                        type="text"
                        className="lead-text-input"
                        required
                        placeholder="e.g. Priya"
                        value={newLead.firstName || ''}
                        onChange={e => setNewLead({ ...newLead, firstName: e.target.value })}
                      />
                    </div>
                    <div className="lead-field-group">
                      <label>Last Name</label>
                      <input
                        type="text"
                        className="lead-text-input"
                        placeholder="e.g. Sharma"
                        value={newLead.lastName || ''}
                        onChange={e => setNewLead({ ...newLead, lastName: e.target.value })}
                      />
                    </div>
                  </div>

                  <div className="lead-grid-2 mb-3">
                    <div className="lead-field-group">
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
                          className="lead-text-input"
                          required
                          placeholder="10-digit mobile number"
                          value={newLead.mobile || ''}
                          onChange={e => setNewLead({ ...newLead, mobile: e.target.value })}
                          style={{ flex: 1 }}
                        />
                      </div>
                    </div>
                    <div className="lead-field-group">
                      <label>Gender</label>
                      <div className="boutique-chip-group">
                        {['Female', 'Male', 'Other'].map(g => (
                          <button
                            key={g}
                            type="button"
                            className={`boutique-chip ${newLead.gender === g ? 'active-orange' : ''}`}
                            onClick={() => setNewLead({ ...newLead, gender: g })}
                          >
                            {g}
                          </button>
                        ))}
                      </div>
                    </div>
                  </div>

                  <div className="lead-grid-2">
                    <div className="lead-field-group">
                      <label>Age</label>
                      <input
                        type="number"
                        className="lead-text-input"
                        placeholder="e.g. 28"
                        value={newLead.age || ''}
                        onChange={e => setNewLead({ ...newLead, age: e.target.value })}
                      />
                    </div>
                    <div className="lead-field-group">
                      <label>Body Weight (kg)</label>
                      <input
                        type="text"
                        className="lead-text-input"
                        placeholder="e.g. 58"
                        value={newLead.bodyWeight || ''}
                        onChange={e => setNewLead({ ...newLead, bodyWeight: e.target.value })}
                      />
                    </div>
                  </div>
                </div>

                {/* Section 2: Trial Class & Schedule */}
                <div className="lead-section-card">
                  <div className="lead-section-title">
                    <Calendar size={14} /> Trial Schedule & Goals
                  </div>
                  <div className="lead-grid-2 mb-3">
                    <div className="lead-field-group">
                      <label>Trial Date</label>
                      <input
                        type="date"
                        className="lead-text-input"
                        value={newLead.trialDate || ''}
                        onChange={e => setNewLead({ ...newLead, trialDate: e.target.value })}
                      />
                      {/* Fast Date Selection Chips for Mobile */}
                      <div className="boutique-chip-group" style={{ marginTop: '6px' }}>
                        {(() => {
                          const today = new Date();
                          const formatDate = (d: Date) => d.toISOString().split('T')[0];
                          const tomorrow = new Date(today);
                          tomorrow.setDate(today.getDate() + 1);

                          // Find upcoming Saturday
                          const sat = new Date(today);
                          sat.setDate(today.getDate() + ((6 - today.getDay() + 7) % 7 || 7));

                          // Find upcoming Sunday
                          const sun = new Date(today);
                          sun.setDate(today.getDate() + ((7 - today.getDay() + 7) % 7 || 7));

                          const options = [
                            { label: 'Today', date: formatDate(today) },
                            { label: 'Tomorrow', date: formatDate(tomorrow) },
                            { label: 'This Sat', date: formatDate(sat) },
                            { label: 'This Sun', date: formatDate(sun) },
                          ];

                          return options.map(opt => (
                            <button
                              key={opt.label}
                              type="button"
                              className={`boutique-chip ${newLead.trialDate === opt.date ? 'active-orange' : ''}`}
                              onClick={() => setNewLead({ ...newLead, trialDate: opt.date })}
                              style={{ fontSize: '0.72rem', padding: '4px 8px' }}
                            >
                              {opt.label}
                            </button>
                          ));
                        })()}
                      </div>
                    </div>
                    <div className="lead-field-group">
                      <label>Trial Timing</label>
                      <input
                        type="text"
                        className="lead-text-input"
                        placeholder="e.g. 07:00 AM - 08:00 AM"
                        value={newLead.trialTime || ''}
                        onChange={e => setNewLead({ ...newLead, trialTime: e.target.value })}
                      />
                      <div className="boutique-chip-group" style={{ marginTop: '6px' }}>
                        {['07:00 AM - 08:00 AM', '08:00 AM - 09:00 AM', '09:15 AM - 10:15 AM', '05:00 PM - 06:00 PM', '05:30 PM - 06:30 PM', '06:30 PM - 07:30 PM'].map(slot => (
                          <button
                            key={slot}
                            type="button"
                            className={`boutique-chip ${newLead.trialTime === slot ? 'active-orange' : ''}`}
                            onClick={() => setNewLead({ ...newLead, trialTime: slot })}
                            style={{ fontSize: '11px', padding: '3px 8px' }}
                          >
                            <Clock size={11} /> {slot}
                          </button>
                        ))}
                      </div>
                    </div>
                  </div>

                  <div className="lead-grid-2 mb-3">
                    <div className="lead-field-group">
                      <label>Yoga Experience</label>
                      <div className="boutique-chip-group">
                        {['Beginner', 'Intermediate', 'Advanced'].map(exp => (
                          <button
                            key={exp}
                            type="button"
                            className={`boutique-chip ${newLead.yogaExperience === exp ? 'active-orange' : ''}`}
                            onClick={() => setNewLead({ ...newLead, yogaExperience: exp })}
                          >
                            {exp}
                          </button>
                        ))}
                      </div>
                    </div>

                    <div className="lead-field-group">
                      <label>Lead Priority</label>
                      <div className="lead-priority-stars-row" style={{ paddingTop: '6px' }}>
                        {[1, 2, 3, 4, 5].map(star => (
                          <button
                            key={star}
                            type="button"
                            className="lead-star-btn"
                            onClick={() => setNewLead({ ...newLead, priority: star })}
                          >
                            <Star
                              size={22}
                              fill={(newLead.priority || 0) >= star ? '#F59E0B' : 'transparent'}
                              color={(newLead.priority || 0) >= star ? '#F59E0B' : '#D6D3D1'}
                            />
                          </button>
                        ))}
                      </div>
                      <span className="text-xs text-muted" style={{ marginTop: '2px', fontWeight: 500 }}>
                        {(newLead.priority || 0) === 5 ? '5 Stars · High Priority' :
                         (newLead.priority || 0) === 4 ? '4 Stars · Very Interested' :
                         (newLead.priority || 0) === 3 ? '3 Stars · Interested' :
                         (newLead.priority || 0) === 2 ? '2 Stars · Exploring' :
                         (newLead.priority || 0) === 1 ? '1 Star · Cold' : 'Tap star to set priority'}
                      </span>
                    </div>
                  </div>

                  <div className="lead-field-group">
                    <label>Health Focus / Goals (Tap tags to add)</label>
                    <div className="boutique-chip-group" style={{ marginBottom: '8px' }}>
                      {['Flexibility', 'Back Stiffness', 'Stress Relief', 'Weight Loss', 'Posture', 'PCOS / Thyroid', 'Better Sleep'].map(tag => {
                        const current = newLead.healthCondition0 || '';
                        const isSelected = current.toLowerCase().includes(tag.toLowerCase());
                        return (
                          <button
                            key={tag}
                            type="button"
                            className={`boutique-chip ${isSelected ? 'active-orange' : ''}`}
                            onClick={() => {
                              if (isSelected) {
                                const updated = current.split(',').map(s => s.trim()).filter(s => s.toLowerCase() !== tag.toLowerCase()).join(', ');
                                setNewLead({ ...newLead, healthCondition0: updated });
                              } else {
                                const updated = current.trim() ? `${current.trim()}, ${tag}` : tag;
                                setNewLead({ ...newLead, healthCondition0: updated });
                              }
                            }}
                            style={{ fontSize: '0.74rem' }}
                          >
                            {isSelected ? '✓ ' : '+ '}{tag}
                          </button>
                        );
                      })}
                    </div>
                    <input
                      type="text"
                      className="lead-text-input"
                      placeholder="e.g. Back stiffness, Weight loss, Stress relief"
                      value={newLead.healthCondition0 || ''}
                      onChange={e => setNewLead({ ...newLead, healthCondition0: e.target.value })}
                    />
                  </div>
                </div>
              </div>

              {/* Sticky Footer */}
              <div className="lead-sheet-footer">
                <button
                  type="button"
                  className="lead-close-secondary-btn"
                  onClick={() => setIsAddingLead(false)}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="lead-member-primary-btn"
                >
                  <Plus size={16} /> Confirm & Save Lead
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Luxury Lead Action Card / Sheet Modal */}
      {selectedLead && (
        <div className="lead-sheet-overlay" onClick={() => setSelectedLead(null)}>
          <div className="lead-sheet-card" onClick={e => e.stopPropagation()}>
            <div className="lead-drag-handle" />

            {/* Header */}
            <div className="lead-sheet-header">
              <div className="lead-header-row">
                <div className="lead-profile-summary">
                  <div className="lead-avatar-badge">
                    {((selectedLead.firstName || selectedLead.first_name || selectedLead.name || 'L').trim().charAt(0) || 'L').toUpperCase()}
                  </div>
                  <div className="lead-headline">
                    <div className="lead-name-row">
                      <h2 className="lead-title-name">
                        {selectedLead.firstName || selectedLead.first_name || ''} {selectedLead.lastName || selectedLead.last_name || ''}
                        {!selectedLead.firstName && !selectedLead.lastName && (selectedLead.name || 'Lead')}
                      </h2>
                      <span
                        className="lead-status-pill"
                        style={
                          selectedLead.status === 'Trial Completed'
                            ? { background: '#DCFCE7', color: '#166534', border: '1px solid #BBF7D0' }
                            : selectedLead.status === 'Trial Postponed'
                            ? { background: '#FFEDD5', color: '#9A3412', border: '1px solid #FED7AA' }
                            : selectedLead.status === 'Membership Purchased'
                            ? { background: '#F3E8FF', color: '#6B21A8', border: '1px solid #E9D5FF' }
                            : { background: '#FEF3C7', color: '#92400E', border: '1px solid #FDE68A' }
                        }
                      >
                        {selectedLead.status || 'Pending'}
                      </span>
                    </div>
                    <div className="lead-sub-meta">
                      <span>{selectedLead.mobile || selectedLead.phone || '—'}</span>
                      <span>·</span>
                      <span>{selectedLead.gender || 'Not specified'}</span>
                      {selectedLead.age && (
                        <>
                          <span>·</span>
                          <span>{selectedLead.age} yrs</span>
                        </>
                      )}
                      {selectedLead.yogaExperience && (
                        <>
                          <span>·</span>
                          <span>{selectedLead.yogaExperience}</span>
                        </>
                      )}
                    </div>
                  </div>
                </div>

                <button
                  className="lead-close-icon-btn"
                  onClick={() => setSelectedLead(null)}
                  title="Close Window"
                  aria-label="Close"
                >
                  <X size={18} />
                </button>
              </div>
            </div>

            {/* Segmented Control Bar */}
            <div className="lead-segmented-wrapper">
              <div className="lead-segmented-bar">
                <button
                  type="button"
                  className={`lead-segment-item ${activeTab === 'profile' ? 'active' : ''}`}
                  onClick={() => setActiveTab('profile')}
                >
                  <User size={15} />
                  <span>Profile & Details</span>
                </button>
                <button
                  type="button"
                  className={`lead-segment-item ${activeTab === 'timeline' ? 'active' : ''}`}
                  onClick={() => setActiveTab('timeline')}
                >
                  <Clock size={15} />
                  <span>Follow-Up Timeline</span>
                  {selectedLead.notes && selectedLead.notes.length > 0 && (
                    <span className="lead-count-badge">{selectedLead.notes.length}</span>
                  )}
                </button>
              </div>
            </div>

            {/* Scrollable Body Content */}
            <div className="lead-sheet-body">
              {activeTab === 'profile' ? (
                <div className="profile-tab-content">
                  {/* Lead Priority & Status Card */}
                  <div className="lead-section-card">
                    <div className="lead-grid-2">
                      <div className="lead-field-group">
                        <label>Priority Rating</label>
                        <div className="d-flex align-center gap-2">
                          <div className="lead-priority-stars-row">
                            {[1, 2, 3, 4, 5].map(star => (
                              <button
                                key={star}
                                type="button"
                                className="lead-star-btn"
                                onClick={() => {
                                  const nextVal = (selectedLead.priority || 0) === star ? 0 : star;
                                  handleUpdateLeadField(selectedLead.id, 'priority', nextVal);
                                }}
                                title={`Set priority to ${star} stars (Click again to clear)`}
                              >
                                <Star
                                  size={24}
                                  fill={(selectedLead.priority || 0) >= star ? '#F59E0B' : 'transparent'}
                                  color={(selectedLead.priority || 0) >= star ? '#F59E0B' : '#D6D3D1'}
                                />
                              </button>
                            ))}
                          </div>
                          {(selectedLead.priority || 0) > 0 && (
                            <button
                              type="button"
                              className="text-xs text-muted"
                              style={{ background: 'none', border: 'none', cursor: 'pointer', textDecoration: 'underline' }}
                              onClick={() => handleUpdateLeadField(selectedLead.id, 'priority', 0)}
                            >
                              Clear
                            </button>
                          )}
                        </div>
                        <span className="text-xs text-muted" style={{ marginTop: '4px', fontWeight: 500 }}>
                          {(selectedLead.priority || 0) === 5 ? '⭐⭐⭐⭐⭐ 5 Stars · Highest Interest' :
                           (selectedLead.priority || 0) === 4 ? '⭐⭐⭐⭐ 4 Stars · High Interest' :
                           (selectedLead.priority || 0) === 3 ? '⭐⭐⭐ 3 Stars · Moderate Interest' :
                           (selectedLead.priority || 0) === 2 ? '⭐⭐ 2 Stars · Exploring' :
                           (selectedLead.priority || 0) === 1 ? '⭐ 1 Star · Cold' : 'Tap a star to set priority rating'}
                        </span>
                      </div>

                      <div className="lead-field-group">
                        <label>Trial Booking Status</label>
                        <select
                          className="lead-select-input"
                          value={selectedLead.status || 'Pending'}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'status', e.target.value)}
                        >
                          <option value="Pending">⏳ Pending</option>
                          <option value="Trial Completed">✅ Trial Completed</option>
                          <option value="Trial Postponed">📅 Trial Postponed</option>
                          <option value="Membership Purchased">🎉 Membership Purchased</option>
                        </select>
                      </div>
                    </div>
                  </div>

                  {/* Personal Information Card */}
                  <div className="lead-section-card">
                    <div className="lead-section-title">
                      <User size={14} /> Personal Profile
                    </div>
                    <div className="lead-grid-2 mb-3">
                      <div className="lead-field-group">
                        <label>First Name</label>
                        <input
                          type="text"
                          className="lead-text-input"
                          value={selectedLead.firstName || ''}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'firstName', e.target.value)}
                        />
                      </div>
                      <div className="lead-field-group">
                        <label>Last Name</label>
                        <input
                          type="text"
                          className="lead-text-input"
                          value={selectedLead.lastName || ''}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'lastName', e.target.value)}
                        />
                      </div>
                    </div>

                    <div className="lead-grid-2 mb-3">
                      <div className="lead-field-group">
                        <label>Phone / WhatsApp</label>
                        <input
                          type="tel"
                          className="lead-text-input"
                          value={selectedLead.mobile || ''}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'mobile', e.target.value)}
                        />
                      </div>
                      <div className="lead-field-group">
                        <label>Gender</label>
                        <select
                          className="lead-select-input"
                          value={selectedLead.gender || 'Female'}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'gender', e.target.value)}
                        >
                          <option value="Female">Female</option>
                          <option value="Male">Male</option>
                          <option value="Other">Other</option>
                        </select>
                      </div>
                    </div>

                    <div className="lead-grid-2 mb-3">
                      <div className="lead-field-group">
                        <label>Age</label>
                        <input
                          type="number"
                          className="lead-text-input"
                          value={selectedLead.age || ''}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'age', e.target.value)}
                        />
                      </div>
                      <div className="lead-field-group">
                        <label>Body Weight (kg)</label>
                        <input
                          type="text"
                          className="lead-text-input"
                          value={selectedLead.bodyWeight || ''}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'bodyWeight', e.target.value)}
                        />
                      </div>
                    </div>

                    <div className="lead-field-group">
                      <label>Health Conditions / Focus Areas</label>
                      <input
                        type="text"
                        className="lead-text-input"
                        placeholder="e.g. Back pain, PCOD, Flexibility goals"
                        value={selectedLead.healthCondition0 || ''}
                        onChange={e => handleUpdateLeadField(selectedLead.id, 'healthCondition0', e.target.value)}
                      />
                    </div>
                  </div>

                  {/* Trial Schedule Card */}
                  <div className="lead-section-card">
                    <div className="lead-section-title">
                      <Calendar size={14} /> Trial Class Schedule
                    </div>
                    <div className="lead-grid-2 mb-3">
                      <div className="lead-field-group">
                        <label>Trial Date</label>
                        <input
                          type="date"
                          className="lead-text-input"
                          value={selectedLead.trialDate || ''}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'trialDate', e.target.value)}
                        />
                      </div>
                      <div className="lead-field-group">
                        <label>Trial Timing</label>
                        <input
                          type="text"
                          className="lead-text-input"
                          placeholder="e.g. 07:00 AM - 08:00 AM"
                          value={selectedLead.trialTime || ''}
                          onChange={e => handleUpdateLeadField(selectedLead.id, 'trialTime', e.target.value)}
                        />
                        <div className="boutique-chip-group" style={{ marginTop: '6px' }}>
                          {['07:00 AM - 08:00 AM', '08:00 AM - 09:00 AM', '09:15 AM - 10:15 AM', '05:00 PM - 06:00 PM', '05:30 PM - 06:30 PM', '06:30 PM - 07:30 PM'].map(slot => (
                            <button
                              key={slot}
                              type="button"
                              className={`boutique-chip ${selectedLead.trialTime === slot ? 'active-orange' : ''}`}
                              onClick={() => handleUpdateLeadField(selectedLead.id, 'trialTime', slot)}
                              style={{ fontSize: '11px', padding: '3px 8px' }}
                            >
                              <Clock size={11} /> {slot}
                            </button>
                          ))}
                        </div>
                      </div>
                    </div>

                    <div className="lead-field-group">
                      <label>Yoga Experience</label>
                      <select
                        className="lead-select-input"
                        value={selectedLead.yogaExperience || 'Beginner'}
                        onChange={e => handleUpdateLeadField(selectedLead.id, 'yogaExperience', e.target.value)}
                      >
                        <option value="Beginner">Beginner (First-time / under 1 year)</option>
                        <option value="Intermediate">Intermediate (Practicing regularly)</option>
                        <option value="Advanced">Advanced practitioner</option>
                      </select>
                    </div>
                  </div>
                </div>
              ) : (
                <div className="lead-timeline-layout">
                  {/* Left Column: Add Note Card */}
                  <div className="lead-add-note-card">
                    <div className="lead-section-title" style={{ color: '#1C1917', fontSize: '0.85rem' }}>
                      <Edit2 size={15} style={{ color: '#7C8B56' }} /> Record Interaction
                    </div>
                    <form onSubmit={handleAddNote}>
                      <div className="lead-field-group mb-2">
                        <label>Category</label>
                        <select
                          className="lead-select-input"
                          value={newNote.category}
                          onChange={e => setNewNote({ ...newNote, category: e.target.value as FollowUpNote['category'] })}
                        >
                          <option value="General">💬 General Inquiry</option>
                          <option value="Trial">🧘 Trial Feedback / Booking</option>
                          <option value="Progress">📈 Progress & Interest</option>
                          <option value="Schedule">⏰ Timing & Batches</option>
                          <option value="Payment">💳 Fees & Membership</option>
                          <option value="Concern">⚠️ Concern or Medical Note</option>
                        </select>
                      </div>

                      <div className="lead-field-group mb-2">
                        <label>Conversation Notes</label>
                        <textarea
                          className="lead-note-textarea"
                          rows={3}
                          required
                          placeholder="What did you discuss? e.g. Client interested in morning batch, requested price for 3-month pass..."
                          value={newNote.text}
                          onChange={e => setNewNote({ ...newNote, text: e.target.value })}
                        />
                      </div>

                      <div className="lead-field-group mb-2">
                        <label>Next Follow-Up Date (Optional)</label>
                        <input
                          type="date"
                          className="lead-text-input"
                          value={newNote.followUpDate}
                          onChange={e => setNewNote({ ...newNote, followUpDate: e.target.value })}
                        />
                      </div>

                      {noteSuccessMessage && (
                        <div
                          className="d-flex align-center gap-1 p-2 rounded mb-2 text-xs font-semibold"
                          style={{ background: '#DCFCE7', color: '#166534', border: '1px solid #BBF7D0' }}
                        >
                          <Check size={14} /> Note recorded to timeline!
                        </div>
                      )}

                      <button type="submit" className="lead-submit-note-btn">
                        <Plus size={16} /> Save Follow-Up Note
                      </button>
                    </form>
                  </div>

                  {/* Right Column: Timeline Stream */}
                  <div className="lead-timeline-stream">
                    <div className="lead-section-title" style={{ marginBottom: '8px' }}>
                      Interaction History ({selectedLead.notes?.length || 0})
                    </div>

                    {!selectedLead.notes || selectedLead.notes.length === 0 ? (
                      <div
                        className="text-center p-4 rounded-xl"
                        style={{ background: '#FAF8F5', border: '1px dashed #DDD8CE', color: '#78716C' }}
                      >
                        <MessageSquare size={24} style={{ opacity: 0.4, margin: '0 auto 8px auto' }} />
                        <div className="font-semibold text-sm">No notes recorded yet</div>
                        <p className="text-xs text-muted mt-1">
                          Use the form to log phone calls, WhatsApp messages, or trial check-ins.
                        </p>
                      </div>
                    ) : (
                      selectedLead.notes.map(note => (
                        <div key={note.id} className="lead-timeline-node">
                          <div className="lead-timeline-dot">
                            {renderNoteIcon(note.category)}
                          </div>
                          <div className={`lead-timeline-bubble ${note.completed ? 'completed' : ''}`}>
                            <div className="lead-bubble-header">
                              <span className="lead-bubble-category">{note.category}</span>
                              <span className="lead-bubble-time">
                                {new Date(note.timestamp).toLocaleDateString('en-IN', {
                                  day: '2-digit',
                                  month: 'short',
                                  year: 'numeric',
                                  hour: '2-digit',
                                  minute: '2-digit'
                                })}
                              </span>
                            </div>

                            <p className="lead-bubble-body">{note.text}</p>

                            {note.followUpDate && (
                              <div className="lead-followup-pill">
                                <Calendar size={13} />
                                <span>Follow-up by {new Date(note.followUpDate).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })}</span>
                              </div>
                            )}

                            <div className="lead-bubble-actions">
                              <button
                                type="button"
                                className="lead-bubble-btn"
                                onClick={() => handleToggleNoteComplete(note.id)}
                              >
                                {note.completed ? (
                                  <>
                                    <X size={13} /> Mark Incomplete
                                  </>
                                ) : (
                                  <>
                                    <Check size={13} style={{ color: '#16A34A' }} /> Mark Resolved
                                  </>
                                )}
                              </button>

                              <button
                                type="button"
                                className="lead-bubble-btn delete"
                                onClick={() => handleDeleteNote(note.id)}
                              >
                                <Trash2 size={13} /> Delete
                              </button>
                            </div>
                          </div>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* Sticky Action Footer */}
            <div className="lead-sheet-footer">
              <div className="lead-footer-left">
                <button
                  type="button"
                  className="lead-delete-text-btn"
                  onClick={() => setLeadToDelete(selectedLead)}
                >
                  <Trash2 size={15} /> Delete Trial Lead
                </button>
              </div>

              <div className="lead-footer-right">
                {addMemberSuccess && (
                  <span className="text-success text-xs font-semibold mr-1">
                    ✓ Added to Members!
                  </span>
                )}
                <button
                  type="button"
                  className="lead-close-secondary-btn"
                  onClick={() => setSelectedLead(null)}
                >
                  Close Window
                </button>
                <button
                  type="button"
                  className="lead-member-primary-btn"
                  onClick={() => handleAddAsMember(selectedLead)}
                >
                  <UserPlus size={16} /> Add as Member
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Delete Confirmation Modal */}
      {leadToDelete && (
        <div className="modal-overlay" onClick={() => setLeadToDelete(null)} style={{ zIndex: 10000 }}>
          <div className="modal-content" style={{ maxWidth: '420px', textAlign: 'center' }} onClick={e => e.stopPropagation()}>
            <h2 className="modal-title">Delete Trial Booking</h2>
            <div style={{ padding: '1.5rem 0' }}>
              <p>Delete lead <strong>{leadToDelete.firstName} {leadToDelete.lastName}</strong>?</p>
              <p className="text-xs text-muted" style={{ marginTop: '0.5rem' }}>This action cannot be undone.</p>
            </div>
            <div className="modal-actions" style={{ justifyContent: 'center' }}>
              <button className="btn-secondary" onClick={() => setLeadToDelete(null)}>Cancel</button>
              <button
                className="btn-primary"
                style={{ background: '#E11D48', borderColor: '#E11D48', color: '#fff' }}
                onClick={() => handleDeleteLead(leadToDelete.id)}
              >
                Delete
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default Leads;

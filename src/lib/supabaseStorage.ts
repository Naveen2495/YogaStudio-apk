import { supabase, isSupabaseConfigured } from './supabaseClient';
import { getSeedData } from './initialData';

const LOCAL_STORAGE_KEYS: Record<string, string> = {
  'samyuktha_members': 'members',
  'samyuktha_attendance': 'attendance',
  'samyuktha_packages': 'packages',
  'samyuktha_leads': 'leads',
  'samyuktha_classes': 'classes',
  'samyuktha_classes_schedule': 'class_schedules',
  'samyuktha_users': 'app_users',
  'samyuktha_settings': 'settings',
};

const REALTIME_KEYS = new Set([
  'samyuktha_members',
  'samyuktha_attendance',
  'samyuktha_packages',
  'samyuktha_leads',
  'samyuktha_classes',
  'samyuktha_classes_schedule',
  'samyuktha_settings',
]);

// ── LocalStorage helpers ─────────────────────────────────────────────────────

function getLocalStorage<T>(key: string, defaultValue: T): T {
  try {
    const item = window.localStorage.getItem(key);
    if (item !== null) {
      const parsed = JSON.parse(item);
      if (parsed !== null && parsed !== undefined) {
        return parsed as T;
      }
    }
  } catch {
    /* ignore */
  }

  // Only use seed data if not yet initialized/seeded
  const hasBeenSeeded = window.localStorage.getItem('samyuktha_seeded_v1');
  if (!hasBeenSeeded) {
    const seed = getSeedData(key);
    if (seed !== null) {
      return seed as T;
    }
  }

  return defaultValue;
}

function setLocalStorage<T>(key: string, value: T): boolean {
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
    return true;
  } catch {
    return false;
  }
}

function removeLocalStorage(key: string): void {
  try { window.localStorage.removeItem(key); } catch { /* ignore */ }
}

function dispatchUpdate(key: string, data: unknown): void {
  const detail = { key, data };
  window.dispatchEvent(new CustomEvent('supabase-storage-update', { detail }));
}

// ── Supabase Helpers & Key Mappers ──────────────────────────────────────────

let supabaseAuthFailed = false;

function handleSupabaseError(action: string, table: string, error: { message: string }): void {
  const isAuthError = /Invalid API key|apiKey|JWT|401|unauthorized|permission/i.test(error.message);
  if (isAuthError) {
    if (!supabaseAuthFailed) {
      console.warn(`[Supabase] API key authentication failed (${error.message}). App operating smoothly in resilient local-storage mode.`);
      supabaseAuthFailed = true;
    }
  } else {
    console.warn(`[Supabase] ${action} failed for ${table}:`, error.message);
  }
}

export function buildBookingSupabasePayload(lead: Record<string, any>): Record<string, any> {
  const fullName = `${lead.firstName || ''} ${lead.lastName || ''}`.trim() || lead.name || '';
  const healthStr = [lead.healthCondition0, lead.healthCondition1].filter(Boolean).join(', ') || 
    (Array.isArray(lead.healthConditions) ? lead.healthConditions.join(', ') : (lead.healthConditions || ''));

  return {
    id: lead.id || Date.now(),
    first_name: lead.firstName || '',
    last_name: lead.lastName || '',
    name: fullName,
    full_name: fullName,
    mobile: lead.mobile || '',
    phone: lead.mobile || '',
    gender: lead.gender || '',
    age: lead.age ? String(lead.age) : '',
    body_weight: lead.bodyWeight ? String(lead.bodyWeight) : '',
    health_conditions: healthStr,
    health_condition_0: lead.healthCondition0 || '',
    health_condition_1: lead.healthCondition1 || '',
    trial_time: lead.trialTime || lead.preferredSlot || '',
    preferred_slot: lead.trialTime || lead.preferredSlot || '',
    time_slot: lead.trialTime || lead.preferredSlot || '',
    yoga_experience: lead.yogaExperience || '',
    trial_date: lead.trialDate || '',
    has_yoga_mat: lead.hasYogaMat || '',
    booking_id: lead.bookingId || '',
    pass_number: lead.passNumber || '',
    status: lead.status || 'New',
    priority: lead.priority || 0,
    notes: Array.isArray(lead.notes) ? lead.notes : [],
    data: { ...lead },
    created_at: new Date().toISOString(),
  };
}

export async function saveBookingToSupabase(lead: Record<string, any>): Promise<{ success: boolean; table?: string; error?: string }> {
  if (!isSupabaseConfigured) {
    return { success: false, error: 'Supabase is not configured' };
  }

  const basePayload = buildBookingSupabasePayload(lead);
  const tables = ['leads', 'bookings', 'trial_bookings'];
  let lastError = '';

  for (const table of tables) {
    let payload = { ...basePayload };
    let attempts = 0;

    while (attempts < 6) {
      attempts++;
      try {
        const { data, error } = await supabase.from(table).upsert([payload]).select();
        if (!error) {
          console.log(`[Supabase] Successfully saved booking to "${table}"!`, data);
          return { success: true, table };
        }

        lastError = error.message;

        // If table doesn't exist (PGRST205), proceed to next table candidate
        if (error.code === 'PGRST205' || /Could not find the table/i.test(error.message)) {
          break;
        }

        // If specific column doesn't exist (PGRST204), remove and retry
        const colMatch = error.message.match(/Could not find the '([^']+)' column/i);
        if (colMatch && colMatch[1]) {
          delete payload[colMatch[1]];
          continue;
        }

        // If primary key conflict, try inserting without ID
        if (/duplicate key|unique constraint/i.test(error.message) && payload.id) {
          delete payload.id;
          continue;
        }

        // If upsert failed for other reasons, try simple insert
        const { error: insertErr } = await supabase.from(table).insert([payload]);
        if (!insertErr) {
          console.log(`[Supabase] Inserted booking to "${table}"!`);
          return { success: true, table };
        }

        break;
      } catch (err: any) {
        lastError = err?.message || 'Network error';
        break;
      }
    }
  }

  console.warn('[Supabase] Could not save booking directly to tables (table may need creation):', lastError);
  return { success: false, error: lastError };
}

const TABLE_SCHEMAS: Record<string, Set<string>> = {
  members: new Set([
    'id', 'name', 'first_name', 'last_name', 'mobile', 'phone', 'gender', 'age',
    'plan', 'start_date', 'expires', 'status', 'body_weight', 'health_conditions',
    'yoga_experience', 'preferred_slot', 'custom_message', 'photo', 'data', 'created_at'
  ]),
  leads: new Set([
    'id', 'name', 'first_name', 'last_name', 'full_name', 'mobile', 'phone', 'gender',
    'age', 'body_weight', 'health_conditions', 'health_condition_0', 'health_condition_1',
    'trial_time', 'preferred_slot', 'time_slot', 'yoga_experience', 'trial_date',
    'has_yoga_mat', 'booking_id', 'pass_number', 'status', 'data', 'created_at'
  ]),
  packages: new Set([
    'id', 'name', 'price', 'duration', 'classes', 'status', 'features', 'description', 'data', 'created_at'
  ]),
  classes: new Set([
    'id', 'name', 'instructor', 'time', 'duration', 'capacity', 'days', 'data', 'created_at'
  ]),
  class_schedules: new Set([
    'id', 'class_id', 'date', 'time', 'instructor', 'data', 'created_at'
  ]),
  attendance: new Set([
    'id', 'name', 'date', 'time', 'type', 'class_type', 'method', 'status', 'photo', 'data', 'created_at'
  ]),
  settings: new Set([
    'id', 'center_name', 'email', 'phone', 'address', 'timings', 'website', 'data', 'updated_at'
  ]),
};

function toSnakeCaseRecord(record: Record<string, unknown>, table?: string): Record<string, unknown> {
  const allowedCols = table ? TABLE_SCHEMAS[table] : undefined;
  const result: Record<string, unknown> = {};

  for (const [key, value] of Object.entries(record)) {
    if (value === undefined) continue;
    
    // Map known properties
    const snakeKey = key
      .replace(/([A-Z])/g, '_$1')
      .toLowerCase();
    
    // Only map directly to table column if that column actually exists in database schema
    if (!allowedCols || allowedCols.has(snakeKey)) {
      result[snakeKey] = value;
    }
  }

  // Ensure ID is present and appropriately formatted for PostgreSQL
  if (table === 'settings') {
    result.id = 'studio_settings';
  } else {
    // Convert to valid positive integer for BIGINT columns
    const rawId = record.id ?? result.id;
    if (rawId !== undefined && rawId !== null) {
      if (typeof rawId === 'number') {
        result.id = Math.floor(rawId);
      } else {
        const parsed = parseInt(String(rawId).replace(/\D/g, ''), 10);
        result.id = (!isNaN(parsed) && parsed > 0) ? parsed : Date.now();
      }
    } else {
      result.id = Date.now();
    }
  }

  // Explicit column safeguards for attendance table
  if (table === 'attendance') {
    if (!result.name && record.name) {
      result.name = record.name;
    }
    if (!result.class_type && (record.classType || (record as any).class_type)) {
      result.class_type = record.classType || (record as any).class_type;
    }
    if (!result.status) {
      result.status = record.status || 'Present';
    }
    if (!result.method) {
      result.method = record.method || 'Manual';
    }
    if (!result.type) {
      result.type = record.type || 'Member';
    }
    if (record.date) {
      result.date = String(record.date);
    }
    if (record.time) {
      result.time = String(record.time);
    }
  }

  // Explicit column safeguards for class_schedules table
  if (table === 'class_schedules') {
    if (!result.instructor && (record.coach || record.instructor)) {
      result.instructor = record.coach || record.instructor;
    }
    if (!result.date && (record.day || record.date)) {
      result.date = record.day || record.date;
    }
    if (!result.time) {
      if (record.startTime && record.endTime) {
        result.time = `${record.startTime} - ${record.endTime}`;
      } else if (record.startTime || record.time) {
        result.time = record.startTime || record.time;
      }
    }
  }

  // Explicit column safeguards for classes table
  if (table === 'classes') {
    if (Array.isArray(record.days)) {
      result.days = record.days.join(', ');
    }
    if (record.capacity !== undefined) {
      result.capacity = parseInt(String(record.capacity), 10) || 20;
    }
  }

  // Explicit column safeguards for members table
  if (table === 'members') {
    if (!result.name && (record.name || (record as any).fullName)) {
      result.name = record.name || (record as any).fullName;
    }
    if (!result.mobile && (record.mobile || record.phone)) {
      result.mobile = record.mobile || record.phone;
    }
    if (!result.start_date && (record.startDate || (record as any).start_date)) {
      result.start_date = record.startDate || (record as any).start_date;
    }
    if (!result.status) {
      result.status = 'Active';
    }
    if (record.age !== undefined && record.age !== null) {
      result.age = String(record.age);
    }
    if (record.bodyWeight !== undefined && record.bodyWeight !== null) {
      result.body_weight = String(record.bodyWeight);
    }
  }

  // Explicit column safeguards for leads table
  if (table === 'leads') {
    if (!result.name && ((record as any).firstName || (record as any).lastName)) {
      result.name = `${(record as any).firstName || ''} ${(record as any).lastName || ''}`.trim();
    }
    if (record.trialDate && !result.trial_date) {
      result.trial_date = record.trialDate;
    }
  }

  // Also include the original record in the data JSONB column for guaranteed zero data loss (priority, notes, etc.)
  result.data = {
    ...record,
    priority: record.priority !== undefined ? Number(record.priority) : 0
  };

  return result;
}

function normalizeRecordFromSupabase(record: Record<string, unknown>): Record<string, unknown> {
  if (!record || typeof record !== 'object') return record;
  let base: Record<string, unknown> = {};
  if (record.data && typeof record.data === 'object' && !Array.isArray(record.data)) {
    base = { ...(record.data as Record<string, unknown>) };
  }
  const result: Record<string, unknown> = { ...base, ...record };
  
  for (const [key, value] of Object.entries(record)) {
    if (key.includes('_')) {
      const camelKey = key.replace(/_([a-z0-9])/g, (_, char) => char.toUpperCase());
      if (result[camelKey] === undefined) {
        result[camelKey] = value;
      }
    }
  }

  // Attendance mappings
  if (record.class_type && !result.classType) {
    result.classType = record.class_type;
  }
  if (base.classType) {
    result.classType = base.classType;
  }

  // Class Schedule mappings
  if (base.classType && !result.classType) {
    result.classType = base.classType;
  }
  if (base.coach && !result.coach) {
    result.coach = base.coach;
  }
  if (base.day && !result.day) {
    result.day = base.day;
  }
  if (base.startTime && !result.startTime) {
    result.startTime = base.startTime;
  }
  if (base.endTime && !result.endTime) {
    result.endTime = base.endTime;
  }

  // Classes mappings (restore days array)
  if (Array.isArray(base.days)) {
    result.days = base.days;
  } else if (typeof record.days === 'string' && !Array.isArray(result.days)) {
    result.days = record.days.split(',').map(d => d.trim()).filter(Boolean);
  }

  // Restore priority from base/data if record.priority is undefined or 0
  if (result.priority === undefined || result.priority === null || result.priority === 0) {
    if (base.priority !== undefined && base.priority !== null && Number(base.priority) > 0) {
      result.priority = Number(base.priority);
    } else {
      result.priority = 0;
    }
  }

  // Special preservation for lead notes: never overwrite notes with null/undefined
  if (result.notes === null || result.notes === undefined) {
    if (Array.isArray(base.notes)) {
      result.notes = base.notes;
    } else if (Array.isArray((record.data as any)?.notes)) {
      result.notes = (record.data as any).notes;
    }
  }
  if (typeof result.notes === 'string') {
    try {
      const parsed = JSON.parse(result.notes);
      if (Array.isArray(parsed)) {
        result.notes = parsed;
      }
    } catch {
      // not JSON string
    }
  }
  if (!Array.isArray(result.notes)) {
    if (Array.isArray(base.notes)) {
      result.notes = base.notes;
    } else {
      result.notes = [];
    }
  }

  return result;
}

async function supabaseGet(table: string): Promise<Record<string, unknown>[]> {
  if (!isSupabaseConfigured || supabaseAuthFailed) return [];
  try {
    const { data, error } = await supabase.from(table).select('*');
    if (error) {
      handleSupabaseError('GET', table, error);
      return [];
    }
    return (data || []).map(row => normalizeRecordFromSupabase(row as Record<string, unknown>));
  } catch (err: any) {
    handleSupabaseError('GET', table, { message: err?.message || 'Network error' });
    return [];
  }
}

async function supabaseSet(table: string, record: Record<string, unknown>): Promise<void> {
  if (!isSupabaseConfigured || supabaseAuthFailed) return;
  try {
    const cleanRecord = { ...record };
    Object.keys(cleanRecord).forEach(k => cleanRecord[k] === undefined && delete cleanRecord[k]);

    let snakeRecord = toSnakeCaseRecord(cleanRecord);

    let attempts = 0;
    while (attempts < 5) {
      attempts++;
      const { error } = await supabase.from(table).upsert(snakeRecord);
      if (!error) return;

      // Check if missing column error
      const missingColMatch = error.message.match(/Could not find the '([^']+)' column/i);
      if (missingColMatch && missingColMatch[1]) {
        delete snakeRecord[missingColMatch[1]];
        continue;
      }

      // Check if QR code string is too long or column issue
      if (snakeRecord.qr_code) {
        delete snakeRecord.qr_code;
        continue;
      }

      // Fallback: try raw clean record
      const { error: fallbackError } = await supabase.from(table).upsert(cleanRecord);
      if (!fallbackError) return;

      handleSupabaseError('UPSERT', table, error);
      break;
    }
  } catch (err: any) {
    handleSupabaseError('UPSERT', table, { message: err?.message || 'Network error' });
  }
}

// ── Deletion Tombstone Tracking ───────────────────────────────────────────

export function getDeletedLeadIds(): Set<string> {
  try {
    const list = getLocalStorage<string[]>('samyuktha_deleted_lead_ids', []);
    return new Set(Array.isArray(list) ? list.map(String) : []);
  } catch {
    return new Set();
  }
}

export function markLeadAsDeleted(leadId: string | number, ...extraIds: (string | number | undefined | null)[]): void {
  try {
    const list = getLocalStorage<string[]>('samyuktha_deleted_lead_ids', []);
    const set = new Set(Array.isArray(list) ? list.map(String) : []);
    if (leadId !== undefined && leadId !== null && String(leadId).trim()) {
      set.add(String(leadId).trim());
    }
    for (const eid of extraIds) {
      if (eid !== undefined && eid !== null && String(eid).trim()) {
        set.add(String(eid).trim());
      }
    }
    setLocalStorage('samyuktha_deleted_lead_ids', Array.from(set));
  } catch {
    // ignore
  }
}

export function getDeletedNoteIds(): Set<string> {
  try {
    const list = getLocalStorage<string[]>('samyuktha_deleted_note_ids', []);
    return new Set(Array.isArray(list) ? list.map(String) : []);
  } catch {
    return new Set();
  }
}

export function markNoteAsDeleted(noteId: string | number): void {
  try {
    if (!noteId) return;
    const list = getLocalStorage<string[]>('samyuktha_deleted_note_ids', []);
    const set = new Set(Array.isArray(list) ? list.map(String) : []);
    set.add(String(noteId).trim());
    setLocalStorage('samyuktha_deleted_note_ids', Array.from(set));
  } catch {
    // ignore
  }
}

export function getDeletedMemberIds(): Set<string> {
  try {
    const list = getLocalStorage<string[]>('samyuktha_deleted_member_ids', []);
    return new Set(Array.isArray(list) ? list.map(String) : []);
  } catch {
    return new Set();
  }
}

export function markMemberAsDeleted(memberId: string | number): void {
  try {
    if (!memberId) return;
    const list = getLocalStorage<string[]>('samyuktha_deleted_member_ids', []);
    const set = new Set(Array.isArray(list) ? list.map(String) : []);
    set.add(String(memberId).trim());
    setLocalStorage('samyuktha_deleted_member_ids', Array.from(set));
  } catch {
    // ignore
  }
}

export function getDeletedIds(storageKey: string): Set<string> {
  if (storageKey === 'samyuktha_leads') return getDeletedLeadIds();
  if (storageKey === 'samyuktha_members') return getDeletedMemberIds();
  try {
    const list = getLocalStorage<string[]>(`samyuktha_deleted_${storageKey}_ids`, []);
    return new Set(Array.isArray(list) ? list.map(String) : []);
  } catch {
    return new Set();
  }
}

export function markItemAsDeleted(
  storageKey: string, 
  id: string | number, 
  ...extraIds: (string | number | undefined | null)[]
): void {
  if (storageKey === 'samyuktha_leads') {
    markLeadAsDeleted(id, ...extraIds);
  } else if (storageKey === 'samyuktha_members') {
    markMemberAsDeleted(id);
  }
  try {
    const keyName = `samyuktha_deleted_${storageKey}_ids`;
    const list = getLocalStorage<string[]>(keyName, []);
    const set = new Set(Array.isArray(list) ? list.map(String) : []);
    if (id !== undefined && id !== null && String(id).trim()) {
      set.add(String(id).trim());
    }
    for (const eid of extraIds) {
      if (eid !== undefined && eid !== null && String(eid).trim()) {
        set.add(String(eid).trim());
      }
    }
    setLocalStorage(keyName, Array.from(set));
  } catch {
    // ignore
  }
}

export function sanitizeMembersData(members: Array<Record<string, any>>): Array<Record<string, any>> {
  if (!Array.isArray(members)) return [];
  const deletedMemberIds = getDeletedMemberIds();
  return members.filter(m => m && !deletedMemberIds.has(String(m.id)));
}

export function sanitizeLeadsData(leads: Array<Record<string, any>>): Array<Record<string, any>> {
  if (!Array.isArray(leads)) return [];
  const deletedLeadIds = getDeletedLeadIds();
  const deletedNoteIds = getDeletedNoteIds();
  
  return leads
    .filter(lead => {
      if (!lead || typeof lead !== 'object') return false;
      const id = String(lead.id || '');
      const bookingId = String(lead.bookingId || lead.booking_id || '');
      const passNumber = String(lead.passNumber || lead.pass_number || '');
      if (id && deletedLeadIds.has(id)) return false;
      if (bookingId && deletedLeadIds.has(bookingId)) return false;
      if (passNumber && deletedLeadIds.has(passNumber)) return false;
      return true;
    })
    .map(lead => {
      const rawNotes = Array.isArray(lead.notes) ? lead.notes : [];
      const cleanNotes = rawNotes.filter((n: any) => n && n.id && !deletedNoteIds.has(String(n.id)));
      
      const fullName = String(lead.name || lead.fullName || lead.full_name || '').trim();
      let firstName = String(lead.firstName || lead.first_name || '').trim();
      let lastName = String(lead.lastName || lead.last_name || '').trim();

      if (!firstName && fullName) {
        const parts = fullName.split(' ').filter(Boolean);
        firstName = parts[0] || 'Lead';
        lastName = lastName || parts.slice(1).join(' ');
      }
      if (!firstName) firstName = 'Lead';

      const mobile = String(lead.mobile || lead.phone || '').trim();

      return {
        ...lead,
        firstName,
        lastName,
        name: fullName || `${firstName} ${lastName}`.trim(),
        mobile,
        gender: lead.gender || 'Not specified',
        age: lead.age !== undefined && lead.age !== null ? String(lead.age) : '',
        trialDate: lead.trialDate || lead.trial_date || '',
        trialTime: lead.trialTime || lead.trial_time || lead.timeSlot || lead.time_slot || lead.preferredSlot || lead.timing || '07:00 AM - 08:00 AM',
        status: lead.status || 'Pending',
        priority: Number(lead.priority || 0),
        notes: cleanNotes
      };
    });
}

export function sanitizeCollectionData(storageKey: string, items: Array<Record<string, any>>): Array<Record<string, any>> {
  if (!Array.isArray(items)) return [];
  if (storageKey === 'samyuktha_leads') return sanitizeLeadsData(items);
  if (storageKey === 'samyuktha_members') return sanitizeMembersData(items);

  const deletedIds = getDeletedIds(storageKey);
  if (deletedIds.size === 0) return items;

  return items.filter(item => {
    if (!item) return false;
    const id = String(item.id || '');
    return !deletedIds.has(id);
  });
}

export async function supabaseDelete(
  table: string, 
  docId: string | number,
  extraMeta?: { bookingId?: string; passNumber?: string; mobile?: string; key?: string }
): Promise<boolean> {
  if (!isSupabaseConfigured || supabaseAuthFailed) return false;
  const cleanId = String(docId).trim();
  const numId = Number(cleanId);
  const isNumeric = !isNaN(numId) && cleanId !== '' && isFinite(numId);

  let success = false;

  try {
    // 1. Delete by numeric primary key
    if (isNumeric) {
      const { error } = await supabase.from(table).delete().eq('id', numId);
      if (!error) {
        success = true;
        console.log(`[SupabaseStorage] Deleted id=${numId} from table "${table}"`);
      } else {
        handleSupabaseError('DELETE', table, error);
      }
    }

    // 2. Specific matching for leads table (booking_id, pass_number, mobile)
    if (table === 'leads') {
      const bookingId = extraMeta?.bookingId || (!isNumeric ? cleanId : undefined);
      const passNumber = extraMeta?.passNumber;
      const mobile = extraMeta?.mobile;

      if (bookingId) {
        const { error } = await supabase.from('leads').delete().eq('booking_id', bookingId);
        if (!error) success = true;
      }
      if (passNumber) {
        const { error } = await supabase.from('leads').delete().eq('pass_number', passNumber);
        if (!error) success = true;
      }
      if (mobile) {
        const { error } = await supabase.from('leads').delete().eq('mobile', mobile);
        if (!error) success = true;
      }
    } else if (table === 'members') {
      if (extraMeta?.mobile) {
        try {
          const { error } = await supabase.from('members').delete().eq('mobile', extraMeta.mobile);
          if (!error) success = true;
        } catch { /* ignore */ }
      }
    }

    // 3. Keep app_store document store in sync
    const storageKey = extraMeta?.key || Object.entries(LOCAL_STORAGE_KEYS).find(([_, tbl]) => tbl === table)?.[0];
    if (storageKey) {
      try {
        const { data: storeEntry } = await supabase.from('app_store').select('data').eq('key', storageKey).maybeSingle();
        if (storeEntry && Array.isArray(storeEntry.data)) {
          const cleaned = storeEntry.data.filter((item: any) => {
            if (!item) return false;
            if (String(item.id) === cleanId) return false;
            if (isNumeric && Number(item.id) === numId) return false;
            if (extraMeta?.bookingId && (String(item.bookingId) === extraMeta.bookingId || String(item.booking_id) === extraMeta.bookingId)) return false;
            if (extraMeta?.passNumber && (String(item.passNumber) === extraMeta.passNumber || String(item.pass_number) === extraMeta.passNumber)) return false;
            return true;
          });
          await supabase.from('app_store').upsert({
            key: storageKey,
            data: cleaned,
            updated_at: new Date().toISOString()
          });
          console.log(`[SupabaseStorage] Updated app_store for "${storageKey}" after deletion`);
        }
      } catch (storeErr) {
        console.warn(`[SupabaseStorage] Could not update app_store for "${storageKey}":`, storeErr);
      }
    }
  } catch (err: any) {
    handleSupabaseError('DELETE', table, { message: err?.message || 'Network error' });
  }

  return success;
}

// ── Smart Polling & Background Sync ─────────────────────────────────────────

let pollingInitialized = false;
let lastPollTimestamp = 0;
const pollingIntervalMs = 30000;

async function pollCollection(localKey: string, table: string): Promise<void> {
  if (!isSupabaseConfigured) return;

  try {
    const docs = await supabaseGet(table);
    if (docs !== undefined) {
      const defaultValue = localKey === 'samyuktha_settings' ? {} : [];
      let normalized = normalizeData(localKey, docs, defaultValue);
      
      if (Array.isArray(normalized)) {
        normalized = sanitizeCollectionData(localKey, normalized as Array<Record<string, any>>);
      }

      // Protect attendance records from being wiped out
      if (localKey === 'samyuktha_attendance' && Array.isArray(normalized)) {
        const localAttendance = getLocalStorage<Array<Record<string, any>>>('samyuktha_attendance', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(a => String(a.id)));
        const deletedIds = getDeletedIds('samyuktha_attendance');
        const missingLocal = localAttendance.filter(a => a && !remoteIds.has(String(a.id)) && !deletedIds.has(String(a.id)));
        if (missingLocal.length > 0) {
          normalized = [...missingLocal, ...(normalized as Array<Record<string, any>>)];
        }
      }

      // Protect class schedules from being wiped out
      if (localKey === 'samyuktha_classes_schedule' && Array.isArray(normalized)) {
        const localSched = getLocalStorage<Array<Record<string, any>>>('samyuktha_classes_schedule', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(s => String(s.id)));
        const deletedIds = getDeletedIds('samyuktha_classes_schedule');
        const missingLocal = localSched.filter(s => s && !remoteIds.has(String(s.id)) && !deletedIds.has(String(s.id)));
        if (missingLocal.length > 0) {
          normalized = [...missingLocal, ...(normalized as Array<Record<string, any>>)];
        }
      }

      // Protect classes from being wiped out
      if (localKey === 'samyuktha_classes' && Array.isArray(normalized)) {
        const localClasses = getLocalStorage<Array<Record<string, any>>>('samyuktha_classes', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(c => String(c.id)));
        const deletedIds = getDeletedIds('samyuktha_classes');
        const missingLocal = localClasses.filter(c => c && !remoteIds.has(String(c.id)) && !deletedIds.has(String(c.id)));
        if (missingLocal.length > 0) {
          normalized = [...missingLocal, ...(normalized as Array<Record<string, any>>)];
        }
      }

      // Protect packages from being wiped out
      if (localKey === 'samyuktha_packages' && Array.isArray(normalized)) {
        const localPackages = getLocalStorage<Array<Record<string, any>>>('samyuktha_packages', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(p => String(p.id)));
        const deletedIds = getDeletedIds('samyuktha_packages');
        const missingLocal = localPackages.filter(p => p && !remoteIds.has(String(p.id)) && !deletedIds.has(String(p.id)));
        if (missingLocal.length > 0) {
          normalized = [...missingLocal, ...(normalized as Array<Record<string, any>>)];
        }
      }

      // Protect members from being wiped out if newly created locally
      if (localKey === 'samyuktha_members' && Array.isArray(normalized)) {
        normalized = sanitizeMembersData(normalized as Array<Record<string, any>>);
        const localMembers = getLocalStorage<Array<Record<string, any>>>('samyuktha_members', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(m => String(m.id)));
        const deletedMemberIds = getDeletedMemberIds();
        
        // Preserve any newly created local members that haven't landed in remote yet
        const missingLocalMembers = localMembers.filter(m => m && !remoteIds.has(String(m.id)) && !deletedMemberIds.has(String(m.id)));
        if (missingLocalMembers.length > 0) {
          normalized = [...missingLocalMembers, ...(normalized as Array<Record<string, any>>)];
        }
      }

      // Protect leads follow-up notes and priority rating from being wiped out by remote queries, and strip deleted items
      if (localKey === 'samyuktha_leads' && Array.isArray(normalized)) {
        normalized = sanitizeLeadsData(normalized as Array<Record<string, any>>);
        const localLeads = getLocalStorage<Array<Record<string, any>>>('samyuktha_leads', []);
        const localLeadsMap = new Map(localLeads.map(l => [String(l.id), l]));
        const deletedNoteIds = getDeletedNoteIds();
        
        normalized = (normalized as Array<Record<string, any>>).map(remoteLead => {
          const localLead = localLeadsMap.get(String(remoteLead.id));
          if (!localLead) return remoteLead;
          const remoteNotes = (Array.isArray(remoteLead.notes) ? remoteLead.notes : []).filter(n => !deletedNoteIds.has(String(n?.id)));
          const localNotes = (Array.isArray(localLead.notes) ? localLead.notes : []).filter(n => !deletedNoteIds.has(String(n?.id)));
          
          // Preserve local priority if local was set and remote doesn't have it or has 0
          const localPriority = Number(localLead.priority || 0);
          const remotePriority = Number(remoteLead.priority || 0);
          const effectivePriority = remotePriority > 0 ? remotePriority : localPriority;

          // Local edits take precedence for note history
          let effectiveNotes = remoteNotes;
          if (localNotes.length > 0) {
            const localNoteIds = new Set(localNotes.map(n => String(n.id)));
            const extraRemoteNotes = remoteNotes.filter(n => !localNoteIds.has(String(n.id)) && !deletedNoteIds.has(String(n.id)));
            effectiveNotes = [...localNotes, ...extraRemoteNotes];
          }
          return { ...remoteLead, priority: effectivePriority, notes: effectiveNotes };
        });

        // Preserve any newly created local leads that haven't landed in remote yet
        const remoteLeadIds = new Set((normalized as Array<Record<string, any>>).map(l => String(l.id)));
        const deletedLeadIds = getDeletedLeadIds();
        const missingLocalLeads = localLeads.filter(l => l && !remoteLeadIds.has(String(l.id)) && !deletedLeadIds.has(String(l.id)));
        if (missingLocalLeads.length > 0) {
          normalized = [...missingLocalLeads, ...(normalized as Array<Record<string, any>>)];
        }

        normalized = sanitizeLeadsData(normalized as Array<Record<string, any>>);
      }

      const currentRaw = window.localStorage.getItem(localKey);
      const newRaw = JSON.stringify(normalized);
      if (currentRaw !== newRaw) {
        setLocalStorage(localKey, normalized);
        dispatchUpdate(localKey, normalized);
      }
    }
  } catch (err) {
    console.warn(`[SupabaseStorage] Poll failed for ${table}:`, err);
  }
}

async function runPollCycle(): Promise<void> {
  if (typeof document !== 'undefined' && document.visibilityState !== 'visible') return;
  if (typeof navigator !== 'undefined' && !navigator.onLine) return;
  if (!isSupabaseConfigured) return;

  lastPollTimestamp = Date.now();
  for (const key of REALTIME_KEYS) {
    const table = LOCAL_STORAGE_KEYS[key];
    if (table) {
      await pollCollection(key, table);
    }
  }
}

function startPolling(): void {
  if (pollingInitialized) return;
  pollingInitialized = true;

  setInterval(() => {
    void runPollCycle();
  }, pollingIntervalMs);

  if (typeof window !== 'undefined') {
    window.addEventListener('focus', () => {
      if (Date.now() - lastPollTimestamp > 1500) void runPollCycle();
    });

    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'visible' && Date.now() - lastPollTimestamp > 1500) {
        void runPollCycle();
      }
    });

    window.addEventListener('pointerdown', () => {
      if (Date.now() - lastPollTimestamp > 3000) void runPollCycle();
    });
  }

  console.log('[SupabaseStorage] Realtime fast polling initialized');
}

// ── Public API ───────────────────────────────────────────────────────────────

export async function initializeCloudStorage(): Promise<void> {
  console.log('[SupabaseStorage] Initializing...');

  const hasBeenSeeded = window.localStorage.getItem('samyuktha_seeded_v1');
  if (!hasBeenSeeded) {
    Object.keys(LOCAL_STORAGE_KEYS).forEach(localKey => {
      const current = window.localStorage.getItem(localKey);
      if (current === null) {
        const seed = getSeedData(localKey);
        if (seed !== null) {
          setLocalStorage(localKey, seed);
        }
      }
    });
    window.localStorage.setItem('samyuktha_seeded_v1', 'true');
  }

  if (!isSupabaseConfigured) {
    console.log('[SupabaseStorage] Not configured, using localStorage with seed data');
    return;
  }

  await Promise.all(
    Object.entries(LOCAL_STORAGE_KEYS).map(async ([localKey, table]) => {
      try {
        const docs = await supabaseGet(table);
        if (docs && docs.length > 0) {
          const defaultValue = localKey === 'samyuktha_settings' ? {} : [];
          const normalized = normalizeData(localKey, docs, defaultValue);
          setLocalStorage(localKey, normalized);
          dispatchUpdate(localKey, normalized);
          console.log(`[SupabaseStorage] Loaded ${docs.length} docs for ${localKey}`);
        } else {
          const fallback = getLocalStorage(localKey, null);
          if (fallback !== null) dispatchUpdate(localKey, fallback);
        }
      } catch (err) {
        console.warn(`[SupabaseStorage] Load failed for ${localKey}:`, err);
        const fallback = getLocalStorage(localKey, null);
        if (fallback !== null) dispatchUpdate(localKey, fallback);
      }
    })
  );

  window.dispatchEvent(new Event('storage'));
  window.dispatchEvent(new CustomEvent('supabase-storage-ready'));

  startPolling();
  console.log('[SupabaseStorage] Initialized successfully');
}

export async function fetchCollectionFromCloud<T>(key: string, defaultValue: T): Promise<T> {
  const table = LOCAL_STORAGE_KEYS[key];
  if (!table || !isSupabaseConfigured) {
    return getLocalStorage(key, defaultValue);
  }

  try {
    const docs = await supabaseGet(table);
    if (docs && docs.length > 0) {
      const defVal = key === 'samyuktha_settings' ? {} : (defaultValue || []);
      let normalized = normalizeData(key, docs, defVal) as any;

      // Protect attendance records from being wiped out
      if (key === 'samyuktha_attendance' && Array.isArray(normalized)) {
        const localAttendance = getLocalStorage<Array<Record<string, any>>>('samyuktha_attendance', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(a => String(a.id)));
        const deletedIds = getDeletedIds('samyuktha_attendance');
        const missingLocal = localAttendance.filter(a => a && !remoteIds.has(String(a.id)) && !deletedIds.has(String(a.id)));
        if (missingLocal.length > 0) {
          normalized = [...missingLocal, ...(normalized as Array<Record<string, any>>)];
        }
      }

      // Protect class schedules from being wiped out
      if (key === 'samyuktha_classes_schedule' && Array.isArray(normalized)) {
        const localSched = getLocalStorage<Array<Record<string, any>>>('samyuktha_classes_schedule', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(s => String(s.id)));
        const deletedIds = getDeletedIds('samyuktha_classes_schedule');
        const missingLocal = localSched.filter(s => s && !remoteIds.has(String(s.id)) && !deletedIds.has(String(s.id)));
        if (missingLocal.length > 0) {
          normalized = [...missingLocal, ...(normalized as Array<Record<string, any>>)];
        }
      }

      // Protect classes from being wiped out
      if (key === 'samyuktha_classes' && Array.isArray(normalized)) {
        const localClasses = getLocalStorage<Array<Record<string, any>>>('samyuktha_classes', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(c => String(c.id)));
        const deletedIds = getDeletedIds('samyuktha_classes');
        const missingLocal = localClasses.filter(c => c && !remoteIds.has(String(c.id)) && !deletedIds.has(String(c.id)));
        if (missingLocal.length > 0) {
          normalized = [...missingLocal, ...(normalized as Array<Record<string, any>>)];
        }
      }

      // Protect packages from being wiped out
      if (key === 'samyuktha_packages' && Array.isArray(normalized)) {
        const localPackages = getLocalStorage<Array<Record<string, any>>>('samyuktha_packages', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(p => String(p.id)));
        const deletedIds = getDeletedIds('samyuktha_packages');
        const missingLocal = localPackages.filter(p => p && !remoteIds.has(String(p.id)) && !deletedIds.has(String(p.id)));
        if (missingLocal.length > 0) {
          normalized = [...missingLocal, ...(normalized as Array<Record<string, any>>)];
        }
      }

      if (key === 'samyuktha_members' && Array.isArray(normalized)) {
        normalized = sanitizeMembersData(normalized as Array<Record<string, any>>);
        const localMembers = getLocalStorage<Array<Record<string, any>>>('samyuktha_members', []);
        const remoteIds = new Set((normalized as Array<Record<string, any>>).map(m => String(m.id)));
        const deletedMemberIds = getDeletedMemberIds();
        
        const missingLocalMembers = localMembers.filter(m => m && !remoteIds.has(String(m.id)) && !deletedMemberIds.has(String(m.id)));
        if (missingLocalMembers.length > 0) {
          normalized = [...missingLocalMembers, ...(normalized as Array<Record<string, any>>)];
        }
      }

      if (key === 'samyuktha_leads' && Array.isArray(normalized)) {
        normalized = sanitizeLeadsData(normalized as Array<Record<string, any>>);
        const localLeads = getLocalStorage<Array<Record<string, any>>>('samyuktha_leads', []);
        const localLeadsMap = new Map(localLeads.map(l => [String(l.id), l]));
        const deletedNoteIds = getDeletedNoteIds();
        
        normalized = (normalized as Array<Record<string, any>>).map(remoteLead => {
          const localLead = localLeadsMap.get(String(remoteLead.id));
          if (!localLead) return remoteLead;
          const remoteNotes = (Array.isArray(remoteLead.notes) ? remoteLead.notes : []).filter(n => !deletedNoteIds.has(String(n?.id)));
          const localNotes = (Array.isArray(localLead.notes) ? localLead.notes : []).filter(n => !deletedNoteIds.has(String(n?.id)));
          
          const localPriority = Number(localLead.priority || 0);
          const remotePriority = Number(remoteLead.priority || 0);
          const effectivePriority = remotePriority > 0 ? remotePriority : localPriority;

          let effectiveNotes = remoteNotes;
          if (localNotes.length > 0) {
            const localNoteIds = new Set(localNotes.map(n => String(n.id)));
            const extraRemoteNotes = remoteNotes.filter(n => !localNoteIds.has(String(n.id)) && !deletedNoteIds.has(String(n.id)));
            effectiveNotes = [...localNotes, ...extraRemoteNotes];
          }
          return { ...remoteLead, priority: effectivePriority, notes: effectiveNotes };
        });

        const remoteLeadIds = new Set((normalized as Array<Record<string, any>>).map(l => String(l.id)));
        const deletedLeadIds = getDeletedLeadIds();
        const missingLocalLeads = localLeads.filter(l => l && !remoteLeadIds.has(String(l.id)) && !deletedLeadIds.has(String(l.id)));
        if (missingLocalLeads.length > 0) {
          normalized = [...missingLocalLeads, ...(normalized as Array<Record<string, any>>)];
        }

        normalized = sanitizeLeadsData(normalized as Array<Record<string, any>>);
      }

      setLocalStorage(key, normalized);
      dispatchUpdate(key, normalized);
      return normalized;
    }
  } catch (err) {
    console.warn(`[SupabaseStorage] On-demand fetch failed for ${key}:`, err);
  }

  return getLocalStorage(key, defaultValue);
}

export async function syncToCloud(key: string, data: unknown): Promise<boolean> {
  if (!isSupabaseConfigured) return false;

  const table = LOCAL_STORAGE_KEYS[key];
  if (!table) {
    console.warn(`[SupabaseStorage] Unknown key: ${key}`);
    return false;
  }

  let tableSuccess = false;

  try {
    if (Array.isArray(data)) {
      if (data.length === 0) {
        // Table should be empty: delete all rows
        try {
          const { error: delErr } = await supabase.from(table).delete().neq('id', -999999999);
          if (!delErr) {
            tableSuccess = true;
            console.log(`[SupabaseStorage] Cleared all records from table "${table}"`);
          }
        } catch { /* ignore */ }
      } else {
        const records = data.map(item => toSnakeCaseRecord(item as Record<string, unknown>, table));
        const chunkSize = 50;
        
        for (let i = 0; i < records.length; i += chunkSize) {
          const chunk = records.slice(i, i + chunkSize);
          let currentChunk = [...chunk];
          let attempts = 0;

          while (attempts < 5) {
            attempts++;
            const { error } = await supabase.from(table).upsert(currentChunk);
            if (!error) {
              tableSuccess = true;
              break;
            }

            // Column doesn't exist? Strip and retry
            const missingColMatch = error.message.match(/Could not find the '([^']+)' column/i);
            if (missingColMatch && missingColMatch[1]) {
              const col = missingColMatch[1];
              currentChunk = currentChunk.map(r => {
                const copy = { ...r };
                delete copy[col];
                return copy;
              });
              continue;
            }

            // Table does not exist (PGRST205)? Stop attempting this table
            if (error.code === 'PGRST205' || /Could not find the table/i.test(error.message)) {
              handleSupabaseError('UPSERT_BATCH', table, error);
              break;
            }

            // Fallback: try individual item upserts
            await Promise.all(currentChunk.map(r => supabaseSet(table, r)));
            tableSuccess = true;
            break;
          }
        }

        // Reconcile and prune rows that have been deleted in the web browser
        try {
          const { data: remoteRows, error: selErr } = await supabase.from(table).select('id');
          if (!selErr && Array.isArray(remoteRows)) {
            const localIdStrings = new Set<string>();
            const localIdNumbers = new Set<number>();
            for (const item of data) {
              const itemObj = item as Record<string, any>;
              if (itemObj && itemObj.id !== undefined && itemObj.id !== null) {
                localIdStrings.add(String(itemObj.id).trim());
                const num = Number(itemObj.id);
                if (!isNaN(num) && isFinite(num)) localIdNumbers.add(num);
              }
            }

            const idsToDelete: any[] = [];
            for (const r of remoteRows) {
              if (r.id === null || r.id === undefined) continue;
              const rStr = String(r.id).trim();
              const rNum = Number(r.id);
              const existsLocally = localIdStrings.has(rStr) || (!isNaN(rNum) && localIdNumbers.has(rNum));
              if (!existsLocally) {
                idsToDelete.push(r.id);
              }
            }

            if (idsToDelete.length > 0) {
              const { error: delErr } = await supabase.from(table).delete().in('id', idsToDelete);
              if (!delErr) {
                console.log(`[SupabaseStorage] Successfully deleted ${idsToDelete.length} removed rows from Supabase table "${table}"`);
              }
            }
          }
        } catch (reconcileErr) {
          console.warn(`[SupabaseStorage] Reconcile deletions check failed for ${table}:`, reconcileErr);
        }
      }
    } else if (data && typeof data === 'object') {
      const record = toSnakeCaseRecord(data as Record<string, unknown>, table);
      await supabaseSet(table, record);
      tableSuccess = true;
    }

    if (tableSuccess) {
      console.log(`[SupabaseStorage] Synced ${key} -> ${table}`);
    }
  } catch (err: any) {
    console.error(`[SupabaseStorage] Sync failed for ${key}:`, err);
  }

  // Also sync to app_store table as a resilient document backup
  try {
    await supabase.from('app_store').upsert({
      key,
      data,
      updated_at: new Date().toISOString()
    });
  } catch {
    /* app_store table may not exist yet */
  }

  return tableSuccess;
}

export async function syncAllDataToSupabase(): Promise<{
  success: boolean;
  totalSynced: number;
  details: Array<{ key: string; table: string; count: number; success: boolean; error?: string }>;
}> {
  if (!isSupabaseConfigured) {
    return { success: false, totalSynced: 0, details: [] };
  }

  const results: Array<{ key: string; table: string; count: number; success: boolean; error?: string }> = [];
  let totalCount = 0;

  for (const [key, table] of Object.entries(LOCAL_STORAGE_KEYS)) {
    const defaultVal = key === 'samyuktha_settings' ? {} : [];
    const localData = getLocalStorage(key, defaultVal);
    
    let count = 0;
    if (Array.isArray(localData)) {
      count = localData.length;
    } else if (localData && typeof localData === 'object' && Object.keys(localData).length > 0) {
      count = 1;
    }

    try {
      const ok = await syncToCloud(key, localData);
      results.push({
        key,
        table,
        count,
        success: ok,
      });
      if (ok) totalCount += count;
    } catch (err: any) {
      results.push({
        key,
        table,
        count,
        success: false,
        error: err?.message || 'Failed to sync'
      });
    }
  }

  return {
    success: results.some(r => r.success),
    totalSynced: totalCount,
    details: results
  };
}

export async function loadFromCloud(key: string, defaultValue: unknown = null): Promise<unknown> {
  return fetchCollectionFromCloud(key, defaultValue);
}

export function normalizeData<T>(key: string, data: unknown, defaultValue: T): T {
  if (data === null || data === undefined) return defaultValue;

  const shouldBeArray = Array.isArray(defaultValue) || [
    'samyuktha_members',
    'samyuktha_attendance',
    'samyuktha_packages',
    'samyuktha_leads',
    'samyuktha_classes',
    'samyuktha_classes_schedule',
    'samyuktha_users',
  ].includes(key);

  if (shouldBeArray) {
    let arrayData: any[] = [];
    if (Array.isArray(data)) {
      arrayData = data;
    } else if (typeof data === 'string') {
      try {
        const parsed = JSON.parse(data);
        if (Array.isArray(parsed)) arrayData = parsed;
      } catch { /* ignore */ }
    } else if (data !== null && typeof data === 'object') {
      const obj = data as Record<string, unknown>;
      if (Array.isArray(obj.data)) arrayData = obj.data;
      else if (Array.isArray(obj.members)) arrayData = obj.members;
      else if (Array.isArray(obj.items)) arrayData = obj.items;
      else {
        const values = Object.values(obj);
        if (values.length > 0 && values.every(v => v !== null && typeof v === 'object')) {
          arrayData = values;
        }
      }
    }

    if (key === 'samyuktha_leads' && Array.isArray(arrayData)) {
      return sanitizeLeadsData(arrayData) as unknown as T;
    }

    if (key === 'samyuktha_members' && Array.isArray(arrayData)) {
      return sanitizeMembersData(arrayData) as unknown as T;
    }

    if (Array.isArray(arrayData)) {
      return sanitizeCollectionData(key, arrayData) as unknown as T;
    }
    return (Array.isArray(defaultValue) ? defaultValue : []) as unknown as T;
  }

  // Handle single object collections like settings
  if (key === 'samyuktha_settings') {
    if (Array.isArray(data)) {
      const first = data[0] as Record<string, unknown> | undefined;
      if (first) {
        if (first.data && typeof first.data === 'object' && !Array.isArray(first.data)) {
          return { ...(first.data as Record<string, unknown>), ...first } as unknown as T;
        }
        return first as unknown as T;
      }
      return defaultValue;
    }
    if (data && typeof data === 'object') {
      const obj = data as Record<string, unknown>;
      if (obj.data && typeof obj.data === 'object' && !Array.isArray(obj.data)) {
        return { ...(obj.data as Record<string, unknown>), ...obj } as unknown as T;
      }
      return obj as unknown as T;
    }
  }

  return data as T;
}

export function getStorageStats(): { used: number; quota: number; percent: number } {
  try {
    let used = 0;
    for (let i = 0; i < window.localStorage.length; i++) {
      const k = window.localStorage.key(i);
      if (k) { const v = window.localStorage.getItem(k); if (v) used += k.length + v.length; }
    }
    const quota = 5 * 1024 * 1024;
    return { used, quota, percent: (used / quota) * 100 };
  } catch {
    return { used: 0, quota: 0, percent: 0 };
  }
}

export function clearAppStorage(): void {
  try {
    const keys: string[] = [];
    for (let i = 0; i < window.localStorage.length; i++) {
      const k = window.localStorage.key(i);
      if (k?.startsWith('samyuktha_')) keys.push(k);
    }
    keys.forEach(k => window.localStorage.removeItem(k));
  } catch { /* ignore */ }
}

export function showStorageStatus(): void {
  console.log(`[SupabaseStorage] Using Supabase + localStorage hybrid mode (Configured: ${isSupabaseConfigured})`);
}

export function initializeStorage(): void {
  console.log('[SupabaseStorage] Initialized');
}

export function isLocalStorageAvailable(): boolean {
  try {
    const k = '__test__' + Date.now();
    window.localStorage.setItem(k, k);
    window.localStorage.removeItem(k);
    return true;
  } catch { return false; }
}

export function isSessionStorageAvailable(): boolean {
  try {
    const k = '__test__' + Date.now();
    window.sessionStorage.setItem(k, k);
    window.sessionStorage.removeItem(k);
    return true;
  } catch { return false; }
}

export function getLocalStorageItem<T>(key: string, defaultValue: T): T {
  return getLocalStorage(key, defaultValue);
}

export function setLocalStorageItem<T>(key: string, value: T): boolean {
  return setLocalStorage(key, value);
}

export function removeLocalStorageItem(key: string): void {
  removeLocalStorage(key);
}

import { 
  initializeCloudStorage, 
  syncToCloud, 
  loadFromCloud, 
  fetchCollectionFromCloud,
  normalizeData,
  getLocalStorageItem,
  setLocalStorageItem,
  removeLocalStorageItem,
  isLocalStorageAvailable,
  isSessionStorageAvailable,
  getStorageStats,
  clearAppStorage,
  showStorageStatus,
  initializeStorage,
  supabaseDelete,
  saveBookingToSupabase,
  syncAllDataToSupabase,
  getDeletedLeadIds,
  markLeadAsDeleted,
  getDeletedNoteIds,
  markNoteAsDeleted,
  sanitizeLeadsData,
  getDeletedMemberIds,
  markMemberAsDeleted,
  sanitizeMembersData,
  getDeletedIds,
  markItemAsDeleted,
  sanitizeCollectionData
} from './supabaseStorage';

export {
  getDeletedLeadIds,
  markLeadAsDeleted,
  getDeletedNoteIds,
  markNoteAsDeleted,
  sanitizeLeadsData,
  getDeletedMemberIds,
  markMemberAsDeleted,
  sanitizeMembersData,
  getDeletedIds,
  markItemAsDeleted,
  sanitizeCollectionData
};
import { isSupabaseConfigured } from './supabaseClient';

let initialized = false;
const pendingSyncTimers = new Map<string, number>();

export async function initializeFirebaseCache(): Promise<void> {
  if (initialized) return;
  initialized = true;
  
  try {
    await initializeCloudStorage();
  } catch (error) {
    console.error('[StorageSync] Failed to initialize:', error);
  }
}

// ── Multi-Tab / Multi-Window Realtime BroadcastChannel ───────────────────────
const syncBroadcast = typeof BroadcastChannel !== 'undefined'
  ? new BroadcastChannel('samyuktha_app_sync_channel')
  : null;

if (syncBroadcast) {
  syncBroadcast.onmessage = (event) => {
    try {
      if (event.data && event.data.type === 'SYNC_UPDATE') {
        const { key, data } = event.data;
        setLocalStorageItem(key, data);
        window.dispatchEvent(new CustomEvent('supabase-storage-update', { detail: { key, data } }));
        // Keep the old event for backwards compatibility with any missed components
        window.dispatchEvent(new CustomEvent('firebase-storage-update', { detail: { key, data } }));
        window.dispatchEvent(new Event('storage'));
      }
    } catch (err) {
      console.warn('[StorageSync] Broadcast message error:', err);
    }
  };
}

export function getLocalStorage<T>(key: string, defaultValue: T): T {
  const cached = getLocalStorageItem(key, defaultValue);
  return normalizeData(key, cached, defaultValue);
}

export function setLocalStorage<T>(key: string, value: T): boolean {
  const normalized = normalizeData(key, value, value);
  const success = setLocalStorageItem(key, normalized);
  
  if (success && key.startsWith('samyuktha_')) {
    // 1. Instantly notify all other open tabs/windows in this browser (0ms latency)
    if (syncBroadcast) {
      try {
        syncBroadcast.postMessage({ type: 'SYNC_UPDATE', key, data: normalized });
      } catch {
        /* ignore */
      }
    }

    // 2. Dispatch same-window update event
    window.dispatchEvent(new CustomEvent('supabase-storage-update', { detail: { key, data: normalized } }));
    window.dispatchEvent(new CustomEvent('firebase-storage-update', { detail: { key, data: normalized } }));

    // 3. Fast sync to backend for other browsers/devices
    const existingTimer = pendingSyncTimers.get(key);
    if (existingTimer !== undefined) {
      clearTimeout(existingTimer);
    }
    
    const timer = window.setTimeout(() => {
      pendingSyncTimers.delete(key);
      syncToCloud(key, normalized).catch(err => {
        console.error(`[StorageSync] Failed to sync ${key} to Supabase:`, err);
      });
    }, 100);
    
    pendingSyncTimers.set(key, timer);
  }
  
  return success;
}

// Map local storage keys to Supabase table names
const STORAGE_TO_TABLE: Record<string, string> = {
  'samyuktha_members': 'members',
  'samyuktha_attendance': 'attendance',
  'samyuktha_packages': 'packages',
  'samyuktha_leads': 'leads',
  'samyuktha_classes': 'classes',
  'samyuktha_classes_schedule': 'class_schedules',
  'samyuktha_users': 'app_users',
  'samyuktha_settings': 'settings',
};

/**
 * Immediately delete a document from Supabase and local storage across tabs.
 */
export async function deleteDocFromFirebase(
  storageKey: string, 
  docId: string | number,
  extraMeta?: { bookingId?: string; passNumber?: string; mobile?: string }
): Promise<boolean> {
  // 1. Mark tombstone so queries & polling will never resurrect it
  markItemAsDeleted(storageKey, docId, extraMeta?.bookingId, extraMeta?.passNumber);

  // 2. Immediately purge from browser localStorage and notify UI
  try {
    const current = getLocalStorage<any[]>(storageKey, []);
    if (Array.isArray(current)) {
      const remaining = current.filter(item => {
        if (!item) return false;
        if (String(item.id) === String(docId)) return false;
        if (extraMeta?.bookingId && (String(item.bookingId) === String(extraMeta.bookingId) || String(item.booking_id) === String(extraMeta.bookingId))) return false;
        if (extraMeta?.passNumber && (String(item.passNumber) === String(extraMeta.passNumber) || String(item.pass_number) === String(extraMeta.passNumber))) return false;
        if (extraMeta?.mobile && (String(item.mobile) === String(extraMeta.mobile) || String(item.phone) === String(extraMeta.mobile))) return false;
        return true;
      });
      setLocalStorageItem(storageKey, remaining);
      
      // Dispatch immediate local updates
      window.dispatchEvent(new CustomEvent('supabase-storage-update', { detail: { key: storageKey, data: remaining } }));
      window.dispatchEvent(new CustomEvent('firebase-storage-update', { detail: { key: storageKey, data: remaining } }));
      window.dispatchEvent(new Event('storage'));

      // Broadcast across tabs
      if (syncBroadcast) {
        try {
          syncBroadcast.postMessage({ type: 'SYNC_UPDATE', key: storageKey, data: remaining });
        } catch { /* ignore */ }
      }
    }
  } catch { /* ignore */ }

  if (!isSupabaseConfigured) return false;
  const table = STORAGE_TO_TABLE[storageKey];
  if (!table) {
    console.warn(`[StorageSync] Unknown key for delete: ${storageKey}`);
    return false;
  }

  try {
    const ok = await supabaseDelete(table, docId, { ...extraMeta, key: storageKey });
    
    // Also trigger cloud sync to reconcile immediately
    const remaining = getLocalStorage<any[]>(storageKey, []);
    await syncToCloud(storageKey, remaining);
    
    console.log(`[StorageSync] Deleted doc ${docId} from table "${table}" in Supabase`);
    return ok;
  } catch (err) {
    console.error(`[StorageSync] Failed to delete doc ${docId} from ${table}:`, err);
    return false;
  }
}

export const deleteDocFromSupabase = deleteDocFromFirebase;

export async function setLocalStorageAsync<T>(key: string, value: T): Promise<boolean> {
  const normalized = normalizeData(key, value, value);
  const success = setLocalStorageItem(key, normalized);
  
  if (success && key.startsWith('samyuktha_')) {
    if (syncBroadcast) {
      try {
        syncBroadcast.postMessage({ type: 'SYNC_UPDATE', key, data: normalized });
      } catch {
        /* ignore */
      }
    }

    window.dispatchEvent(new CustomEvent('supabase-storage-update', { detail: { key, data: normalized } }));
    window.dispatchEvent(new CustomEvent('firebase-storage-update', { detail: { key, data: normalized } }));
    window.dispatchEvent(new Event('storage'));

    await syncToCloud(key, normalized);
  }
  
  return success;
}

export function removeLocalStorage(key: string): void {
  removeLocalStorageItem(key);
}

// Kept name 'onFirebaseUpdate' to prevent breaking all components currently importing it.
export function onFirebaseUpdate(callback: (event: { key: string; data: unknown }) => void): () => void {
  const handler = (event: CustomEvent) => {
    callback({ key: event.detail.key, data: event.detail.data });
  };
  
  window.addEventListener('supabase-storage-update', handler as EventListener);
  // Also listen to the old event just in case
  window.addEventListener('firebase-storage-update', handler as EventListener);
  
  return () => {
    window.removeEventListener('supabase-storage-update', handler as EventListener);
    window.removeEventListener('firebase-storage-update', handler as EventListener);
  };
}

// Map the old Firebase names to the new Supabase ones so imports don't break
export {
  isLocalStorageAvailable,
  isSessionStorageAvailable,
  getStorageStats,
  clearAppStorage,
  showStorageStatus,
  initializeStorage,
  normalizeData,
  syncToCloud as syncToFirebase,
  loadFromCloud as loadFromFirebase,
  fetchCollectionFromCloud as fetchCollectionFromFirebase,
  saveBookingToSupabase,
  syncAllDataToSupabase
};

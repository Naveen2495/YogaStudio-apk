/**
 * Firebase-only storage helpers.
 * App data is kept in memory and synced directly to Firestore.
 */

const memoryStorage = new Map<string, string>();

export function isLocalStorageAvailable(): boolean {
  try {
    const testKey = '__storage_test__' + Date.now();
    window.localStorage.setItem(testKey, testKey);
    const retrieved = window.localStorage.getItem(testKey);
    window.localStorage.removeItem(testKey);
    return retrieved === testKey;
  } catch {
    return false;
  }
}

export function isSessionStorageAvailable(): boolean {
  try {
    const testKey = '__storage_test__' + Date.now();
    window.sessionStorage.setItem(testKey, testKey);
    const retrieved = window.sessionStorage.getItem(testKey);
    window.sessionStorage.removeItem(testKey);
    return retrieved === testKey;
  } catch {
    return false;
  }
}

export function getLocalStorage<T>(key: string, defaultValue: T): T {
  try {
    const item = memoryStorage.get(key);
    if (item !== undefined) {
      return JSON.parse(item) as T;
    }
  } catch (error) {
    console.error(`Error reading firebase-only storage key "${key}":`, error);
  }

  return defaultValue;
}

export function setLocalStorage<T>(key: string, value: T): boolean {
  try {
    memoryStorage.set(key, JSON.stringify(value));
    return true;
  } catch (error) {
    console.error(`Error writing firebase-only storage key "${key}":`, error);
    return false;
  }
}

export function removeLocalStorage(key: string): void {
  memoryStorage.delete(key);
}

export function getStorageStats(): { used: number; quota: number; percent: number } {
  return { used: 0, quota: 0, percent: 0 };
}

export function clearAppStorage(): void {
  memoryStorage.clear();
}

export function showStorageStatus(): void {
  console.log('[Storage] Using Firebase-only storage');
}

export function initializeStorage(): void {
  console.log('[Storage] Firebase-only storage initialized. No browser storage is used for app data.');
}
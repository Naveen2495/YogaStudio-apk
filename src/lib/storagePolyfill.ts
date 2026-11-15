/**
 * Simple storage polyfill - provides basic fallback without proxying localStorage
 * to avoid breaking changes to the native API.
 */

console.log('[Storage Polyfill] Initializing...');

// Test if localStorage is available
function isLocalStorageAvailable(): boolean {
  try {
    const testKey = '__storage_test__' + Date.now();
    localStorage.setItem(testKey, testKey);
    localStorage.removeItem(testKey);
    return true;
  } catch (error) {
    console.warn('[Storage Polyfill] localStorage unavailable:', error);
    return false;
  }
}

function isSessionStorageAvailable(): boolean {
  try {
    const testKey = '__storage_test__' + Date.now();
    sessionStorage.setItem(testKey, testKey);
    sessionStorage.removeItem(testKey);
    return true;
  } catch (error) {
    console.warn('[Storage Polyfill] sessionStorage unavailable:', error);
    return false;
  }
}

const lsAvailable = isLocalStorageAvailable();
const ssAvailable = isSessionStorageAvailable();

console.log('[Storage Polyfill] localStorage available:', lsAvailable);
console.log('[Storage Polyfill] sessionStorage available:', ssAvailable);

// Memory fallback for when both are unavailable
const memoryStorage = new Map<string, string>();

if (!lsAvailable && !ssAvailable) {
  console.warn('[Storage Polyfill] Both storage unavailable - using memory fallback');
  
  Object.defineProperty(window, 'localStorage', {
    value: {
      getItem: (key: string) => memoryStorage.get(key) || null,
      setItem: (key: string, value: string) => { memoryStorage.set(key, value); },
      removeItem: (key: string) => memoryStorage.delete(key),
      clear: () => memoryStorage.clear(),
      key: (index: number) => Array.from(memoryStorage.keys())[index] || null,
      get length() { return memoryStorage.size; }
    },
    writable: false,
    configurable: false
  });
  
  Object.defineProperty(window, 'sessionStorage', {
    value: {
      getItem: (key: string) => memoryStorage.get(key) || null,
      setItem: (key: string, value: string) => { memoryStorage.set(key, value); },
      removeItem: (key: string) => memoryStorage.delete(key),
      clear: () => memoryStorage.clear(),
      key: (index: number) => Array.from(memoryStorage.keys())[index] || null,
      get length() { return memoryStorage.size; }
    },
    writable: false,
    configurable: false
  });
  
  console.warn('[Storage Polyfill] Using memory fallback - data will be lost on refresh');
} else if (!lsAvailable && ssAvailable) {
  console.warn('[Storage Polyfill] localStorage unavailable, using sessionStorage fallback');
  Object.defineProperty(window, 'localStorage', {
    value: sessionStorage,
    writable: false,
    configurable: false
  });
}

console.log('[Storage Polyfill] Initialized successfully');

// Export nothing (side effects only)
export {};
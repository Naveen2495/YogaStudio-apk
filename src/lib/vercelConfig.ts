// src/lib/vercelConfig.ts
// Client-side service for reading studio settings from Vercel Edge Config
// via the /api/settings serverless function.
//
// Falls back to local defaults if the API is unavailable (dev mode / no EDGE_CONFIG set).

const API_BASE = '/api';

export interface StudioSettings {
  centerName?: string;
  email?: string;
  phone?: string;
  website?: string;
  logo?: string;
  currency?: string;
  address?: string;
  instagramUrl?: string;
  facebookUrl?: string;
  trialFee?: string;
}

const DEFAULT_SETTINGS: StudioSettings = {
  centerName: 'Samyuktha Yoga',
  email: 'contact@samyukthayoga.com',
  phone: '+91 98765 43210',
  website: 'www.samyuktha-yoga.com',
  currency: 'INR',
};

// ── Fetch all studio settings from Edge Config ────────────────────────────────

export async function fetchStudioSettings(): Promise<StudioSettings> {
  try {
    const res = await fetch(`${API_BASE}/settings`, {
      method: 'GET',
      headers: { 'Content-Type': 'application/json' },
    });

    if (!res.ok) throw new Error(`HTTP ${res.status}`);

    const json = await res.json() as { ok: boolean; settings?: StudioSettings; source?: string };
    if (json.ok && json.settings) {
      console.log(`[VercelConfig] Settings loaded from ${json.source ?? 'edge-config'}`);
      return { ...DEFAULT_SETTINGS, ...json.settings };
    }
  } catch (err) {
    // In local dev there's no /api/settings server — just use defaults
    console.info('[VercelConfig] API unavailable, using default settings:', err);
  }

  return DEFAULT_SETTINGS;
}

// ── Fetch a single setting value ──────────────────────────────────────────────

export async function fetchSetting(key: keyof StudioSettings): Promise<string | undefined> {
  try {
    const res = await fetch(`${API_BASE}/settings?key=${encodeURIComponent(key)}`);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const json = await res.json() as { ok: boolean; value?: string };
    return json.ok ? json.value : undefined;
  } catch {
    return DEFAULT_SETTINGS[key] as string | undefined;
  }
}

// ── Health check ──────────────────────────────────────────────────────────────

export async function checkApiHealth(): Promise<boolean> {
  try {
    const res = await fetch(`${API_BASE}/health`);
    return res.ok;
  } catch {
    return false;
  }
}

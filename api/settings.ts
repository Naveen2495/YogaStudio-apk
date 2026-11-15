// api/settings.ts
// Vercel Serverless Function — reads studio settings via Vercel Edge Config
// Deployed at: GET /api/settings

import type { VercelRequest, VercelResponse } from '@vercel/node';

function setCors(res: VercelResponse): void {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  res.setHeader('Cache-Control', 'no-store');
}

const SETTING_KEYS = [
  'centerName',
  'email',
  'phone',
  'website',
  'logo',
  'currency',
  'address',
  'instagramUrl',
  'facebookUrl',
  'trialFee',
] as const;

type SettingKey = typeof SETTING_KEYS[number];

export default async function handler(req: VercelRequest, res: VercelResponse) {
  setCors(res);

  if (req.method === 'OPTIONS') {
    return res.status(204).end();
  }

  if (req.method === 'GET') {
    try {
      if (process.env.EDGE_CONFIG) {
        const { get, getAll } = await import('@vercel/edge-config');
        const { key } = req.query;

        if (key && typeof key === 'string') {
          const value = await get<string>(key as SettingKey);
          return res.status(200).json({ ok: true, key, value });
        }

        const all = await getAll<Record<SettingKey, string>>(SETTING_KEYS as unknown as string[]);
        return res.status(200).json({
          ok: true,
          settings: all,
          source: 'edge-config',
        });
      }
    } catch (err) {
      console.error('[api/settings] Edge Config read error:', err);
    }

    // Graceful fallback — return default settings so the app still works
    return res.status(200).json({
      ok: true,
      settings: {
        centerName: 'Samyuktha Yoga',
        email: 'contact@samyukthayoga.com',
        phone: '+91 98765 43210',
        website: 'www.samyuktha-yoga.com',
        currency: 'INR',
      },
      source: 'fallback',
      hint: 'Set EDGE_CONFIG env var in Vercel Dashboard to enable live config.',
    });
  }

  return res.status(405).json({ ok: false, error: 'Method not allowed' });
}

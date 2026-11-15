// api/health.ts
// Vercel Serverless Function — health check endpoint
// Deployed at: GET /api/health

import type { VercelRequest, VercelResponse } from '@vercel/node';

export default function handler(_req: VercelRequest, res: VercelResponse) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Cache-Control', 'no-store');
  res.status(200).json({
    ok: true,
    service: 'Samyuktha Yoga API',
    timestamp: new Date().toISOString(),
    storage: {
      edgeConfig: 'Vercel Edge Config (studio settings)',
      database: 'Google Firestore REST API (members, attendance, packages, leads, classes)',
    },
  });
}

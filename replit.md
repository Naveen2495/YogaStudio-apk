# Samyuktha Yoga Attendance App

## Overview
A React + Vite attendance management system for a yoga studio. Features staff/admin/manager login, member login, attendance tracking, membership management, classes, packages, leads, and biometric device integration.

## Architecture
- **Frontend**: React 19 + TypeScript + Vite, runs on port 5000
- **Data Layer**: Supabase (PostgreSQL) via `@supabase/supabase-js`
- **Routing**: react-router-dom v7 with role-based protected routes
- **Backend (optional)**: `backend/server.js` - Express server for biometric hardware sync (ZKTeco devices), port 3001
- **Cloudflare Worker (legacy)**: `cloudflare/worker/index.js` - not used in Replit environment

## Environment Variables Required
- `VITE_SUPABASE_URL` - Your Supabase project URL
- `VITE_SUPABASE_ANON_KEY` - Your Supabase anonymous/public key
- `VITE_API_BASE_URL` - (Optional) Base URL for Cloudflare Worker API

## Running the App
- **Dev server**: `npm run dev` (port 5000, 0.0.0.0)
- The app works without Supabase configured — it falls back to demo credentials (admin@samyuktha.com / admin123)

## User Roles
- `admin` — Full access to all pages
- `manager` — Access to attendance, membership, leads
- `member` — Member-only dashboard view

## Key Files
- `src/App.tsx` — Main router with role-based protected routes
- `src/lib/supabaseClient.ts` — Supabase client (graceful fallback if not configured)
- `src/lib/cloudflareApi.ts` — API client for external Cloudflare Worker endpoints
- `src/pages/` — All page components
- `backend/server.js` — Biometric hardware sync server (ZKLib)
- `database.sql` — Main database schema
- `supabase_migration.sql` / `supabase_rbac_migration.sql` — Supabase migrations

## Migration Notes (Vercel → Replit)
- Removed `@cloudflare/vite-plugin` from `vite.config.ts` (incompatible outside Cloudflare)
- Configured Vite dev server to bind to `0.0.0.0:5000` for Replit proxy compatibility
- `wrangler.jsonc` and Cloudflare deployment config remain but are not used for Replit dev

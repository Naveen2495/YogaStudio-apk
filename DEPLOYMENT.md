# 🚀 Samyuktha Yoga Studio — Vercel Deployment Guide

## Architecture Overview

This is a **pure client-side React SPA** (Vite + React + TypeScript).  
- **UI state** → `localStorage` (per-browser)  
- **Persistent storage** → **Google Firestore** via REST API (no SDK needed)  
- **Real-time sync** → 4-second polling + `BroadcastChannel` for same-browser tab sync  
- **No server required** — Vercel hosts only the static build

---

## Step 1 — Push to GitHub

Make sure your code is on GitHub before deploying to Vercel.

```bash
# Stage and commit (firebase-service-account.json is already gitignored)
git add .
git commit -m "chore: prepare for Vercel deployment"
git push -u origin main
```

> NEVER commit `firebase-service-account.json` or `.env` files. They are already in `.gitignore`.

---

## Step 2 — Deploy on Vercel

### Option A — Vercel Dashboard (Recommended)

1. Go to vercel.com -> Add New Project
2. Import your GitHub repository
3. Vercel auto-detects Vite framework
4. Build settings (read from vercel.json automatically):
   - Build Command: `npm run build:vercel`
   - Output Directory: `dist`
   - Install Command: `npm install`
5. Click Deploy — done in ~60 seconds

### Option B — Vercel CLI

```bash
npm install -g vercel
vercel login
vercel --prod
```

---

## Step 3 — Environment Variables (Optional)

This app embeds Firebase config directly in source code (open Firestore rules),
so no environment variables are strictly required.

If you want to manage config via Vercel dashboard:

| Variable | Value | Where to get it |
|---|---|---|
| VITE_FIREBASE_PROJECT_ID | studio-app-bc44d | Firebase Console |
| VITE_FIREBASE_API_KEY | your key | Firebase Console → Project Settings |

---

## Data Storage Summary

| Layer | Technology | Purpose |
|---|---|---|
| Client cache | localStorage | Instant UI reads (per browser) |
| Persistent store | Google Firestore REST API | Cross-browser, cross-device data |
| Real-time sync | 4s polling + BroadcastChannel | Live updates within same browser |
| Initial seed | src/lib/initialData.ts | Default data for new devices |

---

## Local Development

```bash
npm install
npm run dev          # Starts on http://localhost:5000
```

## Build Commands

```bash
npm run build:vercel  # Fast build (Vercel CI uses this)
npm run build         # Full build with TypeScript type check
npm run preview       # Serve dist/ locally on port 5000
```

---

## Troubleshooting

- "Page not found" on direct URL: vercel.json SPA rewrites handle this automatically
- Data not loading: Check browser network tab for Firestore requests to firestore.googleapis.com
- Data not syncing between browsers: Cross-browser sync is Firestore-based (4s poll). Check console for quota/429 errors.

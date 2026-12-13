# Deploying Samyuktha Member Web & PWA App (`https://samyukthayoga.com/member`)

This directory (`public/member/`) contains the **complete, self-contained production bundle** for the Samyuktha Yoga Members Web App & Progressive Web App (PWA).

It is designed to run independently under `/member` without touching or overwriting your existing main website at `/`.

---

## 1. Included Production Files

- `index.html` — App entry point (`<base href="/member/" />`)
- `styles.css` — Sanctuary Material 3 responsive stylesheet (mobile bottom nav + tablet/desktop side rail)
- `manifest.webmanifest` — PWA install manifest (`start_url: /member/`, `scope: /member/`)
- `sw.js` — Scoped Service Worker (caches only static shell assets; strictly bypasses Firestore/Firebase APIs so live studio data is never stale)
- `js/` — `models.js`, `firebase.js`, `audio.js`, `poses.js`, `ui-portal.js`, `ui-breathing.js`, `ui-libraries.js`, `ui-progress.js`, `main.js`
- `assets/` — Brand logo, sanctuary banner, PWA icons (`192x192`, `512x512`, maskable, `apple-touch-icon.png`), studio breathing voice cues & loops
- `.htaccess` — Apache / cPanel / Hostinger refresh-safe routing & MIME rules
- `nginx.member.conf` — Nginx server block snippet
- `firebase-hosting.member.json` — Firebase Hosting rewrite & header rules

---

## 2. Option A: Deploying to Shared Hosting / cPanel / Hostinger (`https://samyukthayoga.com/member`)

1. Ensure SSL/HTTPS is active on `https://samyukthayoga.com` (required for Service Worker & PWA installation).
2. Download the ready-to-deploy bundle (`public/member.zip`, or download from `/member.zip`) **or** select the contents of `public/member/`.
3. Connect via **cPanel / Hostinger File Manager** (or FTP) to your website root (typically `public_html/`).
4. **Do NOT overwrite** your existing files in `public_html/`.
5. Create `public_html/member/`, upload `member.zip` inside `public_html/member/`, and click **Extract** (so `index.html`, `.htaccess`, `sw.js`, `manifest.webmanifest`, `js/`, and `assets/` sit directly inside `public_html/member/`).
6. Visit `https://samyukthayoga.com/member`, sign in with any studio-registered member name & mobile number, and verify refreshing on `/member/breathing` and `/member/progress`.

---

## 3. Option B: Deploying to Nginx VPS

1. Copy `public/member/` to your server web directory (e.g. `/var/www/samyukthayoga/public/member/`).
2. Include the rules from `nginx.member.conf` inside your HTTPS `server { ... }` block.
3. Run `sudo nginx -t && sudo systemctl reload nginx`.

---

## 4. Option C: Deploying with Node (`web_server.js`)

The included `web_server.js` is pre-configured to serve:
- Existing root website routes (`/`, `/book-trial`, `/staff`, `/members`, `/progress`, `/download`, `/apk`) untouched
- `/member` and all sub-routes (`/member/profile`, `/member/breathing`, `/member/mindfulness`, `/member/study`, `/member/progress`) with refresh-safe fallback and proper PWA MIME/Service-Worker headers.

---

## 5. Firebase Domain Check

- Open **Firebase Console -> Authentication -> Settings -> Authorized domains** (for project `project-c3fb9f1e-de4a-4e72-b60`) and ensure `samyukthayoga.com` (and `www.samyukthayoga.com` if used) is listed.
- Because `public/member/` connects directly to the exact live Firestore database (`ai-studio-android-samyukth-c57ebe12-85c2-43af-a5b1-fe3935da03cd`) and workspace (`samyuktha_studio_default`), all existing member credentials, fees, packages, attendance records, branches, trainer assessments, study materials, and mindfulness sessions sync automatically between Android APK and Web.

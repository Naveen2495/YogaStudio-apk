const http = require('http');
const fs = require('fs');
const path = require('path');

const PUBLIC_DIR = path.join(__dirname, 'public');

const server = http.createServer((req, res) => {
  const [rawPath = '/', queryStr = ''] = (req.url || '/').split('?');
  let decodedPath = '/';
  try {
    decodedPath = decodeURIComponent(rawPath);
  } catch (_) {
    decodedPath = rawPath;
  }

  let filePath = null;
  let isMemberRoute = decodedPath === '/member' || decodedPath.startsWith('/member/');

  if (isMemberRoute) {
    const memberRoot = path.join(PUBLIC_DIR, 'member');
    const relSub = decodedPath.slice('/member'.length);
    if (!relSub || relSub === '/') {
      filePath = path.join(memberRoot, 'index.html');
    } else {
      const candidate = path.normalize(path.join(memberRoot, relSub));
      if (!candidate.startsWith(memberRoot)) {
        res.writeHead(403, { 'Content-Type': 'text/plain' });
        res.end('Forbidden');
        return;
      }
      if (fs.existsSync(candidate) && fs.statSync(candidate).isFile()) {
        filePath = candidate;
      } else if (path.extname(candidate)) {
        res.writeHead(404, { 'Content-Type': 'text/plain' });
        res.end('Not Found');
        return;
      } else {
        // Refresh-safe SPA route fallback for /member/profile, /member/breathing, etc.
        filePath = path.join(memberRoot, 'index.html');
      }
    }
  } else {
    let reqPath = decodedPath;
    if (reqPath === '/' || reqPath === '') reqPath = '/index.html';
    if (reqPath === '/members' || reqPath === '/members/') reqPath = '/samyuktha-yoga-app.html';
    if (reqPath === '/book-trial' || reqPath === '/book-trial/') reqPath = '/book-trial/index.html';
    if (reqPath === '/staff' || reqPath === '/staff/') reqPath = '/staff/index.html';
    if (reqPath === '/progress' || reqPath === '/progress/') reqPath = '/progress.html';
    if (reqPath === '/download' || reqPath === '/download/') reqPath = '/download.html';
    if (reqPath === '/apk' || reqPath === '/apk/') reqPath = '/Samyuktha-Yoga-Studio.apk';
    if (reqPath === '/member-zip' || reqPath === '/member-zip/') reqPath = '/member.zip';

    filePath = path.normalize(path.join(PUBLIC_DIR, reqPath));
    if (!filePath.startsWith(PUBLIC_DIR)) {
      res.writeHead(403, { 'Content-Type': 'text/plain' });
      res.end('Forbidden');
      return;
    }
    if (fs.existsSync(filePath) && fs.statSync(filePath).isDirectory()) {
      filePath = path.join(filePath, 'index.html');
    }
    if (!fs.existsSync(filePath)) {
      filePath = path.join(PUBLIC_DIR, 'index.html');
    }
  }

  const ext = path.extname(filePath).toLowerCase();
  const baseName = path.basename(filePath);
  const mimeTypes = {
    '.html': 'text/html; charset=utf-8',
    '.js': 'text/javascript; charset=utf-8',
    '.css': 'text/css; charset=utf-8',
    '.png': 'image/png',
    '.jpg': 'image/jpeg',
    '.jpeg': 'image/jpeg',
    '.webp': 'image/webp',
    '.svg': 'image/svg+xml',
    '.json': 'application/json; charset=utf-8',
    '.webmanifest': 'application/manifest+json; charset=utf-8',
    '.wav': 'audio/wav',
    '.mp3': 'audio/mpeg',
    '.woff2': 'font/woff2',
    '.zip': 'application/zip',
    '.apk': 'application/vnd.android.package-archive'
  };

  const contentType = mimeTypes[ext] || 'application/octet-stream';
  const wantsDownload = /(?:^|&)download=1(?:&|$)/.test(queryStr);

  fs.stat(filePath, (statErr, stats) => {
    if (statErr || !stats.isFile()) {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      res.end('Not Found');
      return;
    }

    const headers = {
      'Content-Type': contentType,
      'Content-Length': stats.size
    };
    if (ext === '.apk' || ext === '.zip' || wantsDownload) {
      headers['Content-Disposition'] = `attachment; filename="${baseName}"`;
      headers['Cache-Control'] = 'no-store';
    } else if (isMemberRoute && (baseName === 'sw.js' || baseName === 'manifest.webmanifest' || ext === '.html')) {
      headers['Cache-Control'] = 'no-cache';
      if (baseName === 'sw.js') {
        headers['Service-Worker-Allowed'] = '/member/';
      }
    }
    res.writeHead(200, headers);
    const stream = fs.createReadStream(filePath);
    stream.on('error', () => {
      if (!res.headersSent) {
        res.writeHead(500, { 'Content-Type': 'text/plain' });
      }
      res.end();
    });
    stream.pipe(res);
  });
});

server.listen(3000, '0.0.0.0', () => {
  console.log('Samyuktha Yoga web server listening on port 3000');
});

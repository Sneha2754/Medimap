// Tiny no-Docker dev server: serves ../frontend and proxies /api/* to the API.
//   node scripts/dev-server.js            (web :8080 → api :4000)
//   WEB_PORT=3000 API_PORT=4000 node scripts/dev-server.js
'use strict';
const http = require('http'), fs = require('fs'), path = require('path');
const ROOT = path.join(__dirname, '..', 'frontend');
const WEB_PORT = Number(process.env.WEB_PORT || 8080), API_PORT = Number(process.env.API_PORT || 4000);
const TYPES = { '.html': 'text/html; charset=utf-8', '.css': 'text/css', '.js': 'text/javascript', '.svg': 'image/svg+xml' };

http.createServer((req, res) => {
  if (req.url.startsWith('/api/')) {
    const up = http.request({ host: '127.0.0.1', port: API_PORT, path: req.url, method: req.method, headers: req.headers }, (r) => { res.writeHead(r.statusCode, r.headers); r.pipe(res); });
    up.on('error', () => { res.writeHead(502); res.end('{"error":"API not reachable on :' + API_PORT + '"}'); });
    return req.pipe(up);
  }
  const rel = decodeURIComponent(req.url.split('?')[0]);
  const file = path.normalize(path.join(ROOT, rel === '/' ? 'index.html' : rel));
  if (!file.startsWith(ROOT)) { res.writeHead(403); return res.end('forbidden'); }
  fs.readFile(file, (err, data) => {
    if (err) { res.writeHead(404); return res.end('not found'); }
    res.writeHead(200, { 'Content-Type': TYPES[path.extname(file)] || 'application/octet-stream' }); res.end(data);
  });
}).listen(WEB_PORT, () => console.log(`MediMap dev server → http://localhost:${WEB_PORT}  (API proxied to :${API_PORT})`));

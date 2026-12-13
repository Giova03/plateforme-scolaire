// Serveur local : build statique Angular + proxy /api et /actuator vers le backend.
// Usage : node scripts/serve-dist.mjs   (port 3000)
import http from 'node:http';
import { readFile } from 'node:fs/promises';
import { extname, join, normalize } from 'node:path';

const RACINE = '/home/z/my-project/frontend/dist/scolaria-frontend/browser';
const BACKEND = 'http://127.0.0.1:8080';
const PORT = 3000;

const MIME = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css',
  '.svg': 'image/svg+xml', '.ico': 'image/x-icon', '.json': 'application/json',
  '.woff': 'font/woff', '.woff2': 'font/woff2', '.ttf': 'font/ttf', '.png': 'image/png',
};

function proxier(req, res) {
  const cible = BACKEND + req.url;
  const proxy = http.request(cible, { method: req.method, headers: { ...req.headers, host: '127.0.0.1:8080' } }, (pr) => {
    res.writeHead(pr.statusCode, pr.headers);
    pr.pipe(res);
  });
  proxy.on('error', () => { res.writeHead(502, { 'Content-Type': 'application/json' }); res.end(JSON.stringify({ title: 'Backend injoignable' })); });
  req.pipe(proxy);
}

const serveur = http.createServer(async (req, res) => {
  if (req.url.startsWith('/api') || req.url.startsWith('/actuator')) { proxier(req, res); return; }
  const chemin = normalize(decodeURIComponent(req.url.split('?')[0]));
  let fichier = join(RACINE, chemin === '/' || chemin === '\\' ? 'index.html' : chemin.replace(/^([/\\])+/, ''));
  try {
    const contenu = await readFile(fichier);
    res.writeHead(200, { 'Content-Type': MIME[extname(fichier)] ?? 'application/octet-stream' });
    res.end(contenu);
  } catch {
    // repli SPA : toute route inconnue renvoie index.html
    const contenu = await readFile(join(RACINE, 'index.html'));
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    res.end(contenu);
  }
});

serveur.listen(PORT, '127.0.0.1', () => console.log(`Serveur de demonstration : http://127.0.0.1:${PORT}`));

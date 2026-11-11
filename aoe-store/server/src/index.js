'use strict';

const http = require('node:http');
const crypto = require('node:crypto');
const fs = require('node:fs');
const path = require('node:path');

const DATA_DIR = path.resolve(
  process.env.AOE_STORE_DATA_DIR || path.join(__dirname, '..', 'data'),
);
const REPORTS_DIR = path.join(DATA_DIR, 'bugreports');
const INDEX_PATH = path.join(REPORTS_DIR, 'index.jsonl');
const TOKEN_PATH = path.join(DATA_DIR, 'report.token');
const MAX_BODY_BYTES = 64 * 1024;
const DUPLICATE_WINDOW_MS = 24 * 60 * 60 * 1000;
const DEFAULT_LIMIT = 50;
const MAX_LIMIT = 200;
const PORT = Number(process.env.PORT || process.env.AOE_STORE_PORT || 8787);

function ensureStorage() {
  fs.mkdirSync(REPORTS_DIR, { recursive: true });
  if (!fs.existsSync(TOKEN_PATH)) {
    const token = crypto.randomBytes(32).toString('hex');
    fs.writeFileSync(TOKEN_PATH, token, { mode: 0o600 });
  }
  try {
    fs.chmodSync(TOKEN_PATH, 0o600);
  } catch (error) {
    // FS sans support des permissions (ex. volume monté) : on continue.
  }
  if (!fs.existsSync(INDEX_PATH)) {
    fs.writeFileSync(INDEX_PATH, '');
  }
}

function readToken() {
  return fs.readFileSync(TOKEN_PATH, 'utf8').trim();
}

function loadIndex() {
  let raw = '';
  try {
    raw = fs.readFileSync(INDEX_PATH, 'utf8');
  } catch (error) {
    return [];
  }
  const entries = [];
  for (const line of raw.split('\n')) {
    const trimmed = line.trim();
    if (!trimmed) continue;
    try {
      const parsed = JSON.parse(trimmed);
      if (parsed && typeof parsed.id === 'string') entries.push(parsed);
    } catch (error) {
      // Ligne corrompue : on ignore sans bloquer le démarrage.
    }
  }
  return entries;
}

const index = loadIndex();

function timingSafeEquals(left, right) {
  const a = Buffer.from(String(left));
  const b = Buffer.from(String(right));
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}

function authorized(req) {
  const provided = req.headers['x-report-key'];
  if (typeof provided !== 'string' || provided.length === 0) return false;
  return timingSafeEquals(provided, readToken());
}

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
  });
  res.end(body);
}

function readBody(req, res, callback) {
  const chunks = [];
  let total = 0;
  let aborted = false;
  req.on('data', (chunk) => {
    if (aborted) return;
    total += chunk.length;
    if (total > MAX_BODY_BYTES) {
      aborted = true;
      sendJson(res, 413, { error: 'Rapport trop volumineux (max 64 Ko)' });
      req.destroy();
      return;
    }
    chunks.push(chunk);
  });
  req.on('end', () => {
    if (aborted) return;
    callback(Buffer.concat(chunks).toString('utf8'));
  });
  req.on('error', () => {
    if (!aborted) sendJson(res, 400, { error: 'Corps de requête illisible' });
  });
}

function safeId(value) {
  return typeof value === 'string' && /^[A-Za-z0-9._-]{1,128}$/.test(value);
}

function firstFrame(stacktrace) {
  if (typeof stacktrace !== 'string') return '';
  const line = stacktrace
    .split(/\r?\n/)
    .map((value) => value.trim())
    .find((value) => value.length > 0);
  return line || '';
}

function fingerprintOf(kind, message, stacktrace) {
  return crypto
    .createHash('sha256')
    .update(String(kind) + String(message) + firstFrame(stacktrace))
    .digest('hex');
}

function reportPath(entry) {
  const date = new Date(entry.createdAt);
  const year = String(date.getUTCFullYear());
  const month = String(date.getUTCMonth() + 1).padStart(2, '0');
  return path.join(REPORTS_DIR, year, month, `${entry.id}.json`);
}

function findEntry(id) {
  for (let cursor = index.length - 1; cursor >= 0; cursor -= 1) {
    if (index[cursor].id === id) return index[cursor];
  }
  return null;
}

function isDuplicate(fingerprint, now) {
  const cutoff = now - DUPLICATE_WINDOW_MS;
  for (let cursor = index.length - 1; cursor >= 0; cursor -= 1) {
    const entry = index[cursor];
    const created = Date.parse(entry.createdAt);
    if (Number.isNaN(created) || created < cutoff) continue;
    if (entry.fingerprint === fingerprint) return true;
  }
  return false;
}

function handlePost(req, res) {
  readBody(req, res, (raw) => {
    let report;
    try {
      report = JSON.parse(raw);
    } catch (error) {
      sendJson(res, 400, { error: 'JSON invalide' });
      return;
    }
    if (!report || typeof report !== 'object' || Array.isArray(report)) {
      sendJson(res, 400, { error: 'Rapport invalide' });
      return;
    }
    if (!safeId(report.id)) {
      sendJson(res, 400, { error: 'Identifiant de rapport invalide' });
      return;
    }
    const kind = ['crash', 'error', 'manual'].includes(report.kind)
      ? report.kind
      : 'error';
    const message = typeof report.message === 'string' ? report.message : '';
    const stacktrace =
      typeof report.stacktrace === 'string' ? report.stacktrace : '';
    const createdAt = Number.isNaN(Date.parse(report.createdAt))
      ? new Date().toISOString()
      : report.createdAt;
    const fingerprint = fingerprintOf(kind, message, stacktrace);
    const now = Date.now();
    const duplicate = isDuplicate(fingerprint, now);

    const stored = {
      ...report,
      kind,
      message,
      stacktrace,
      createdAt,
      fingerprint,
      receivedAt: new Date(now).toISOString(),
    };
    const target = reportPath(stored);
    fs.mkdirSync(path.dirname(target), { recursive: true });
    fs.writeFileSync(target, JSON.stringify(stored, null, 2));

    const entry = {
      id: stored.id,
      createdAt,
      kind,
      message: message.slice(0, 200),
      fingerprint,
    };
    if (!findEntry(stored.id)) {
      index.push(entry);
      fs.appendFileSync(INDEX_PATH, `${JSON.stringify(entry)}\n`);
    }

    sendJson(res, 201, { id: stored.id, fingerprint, duplicate });
  });
}

function handleList(req, res, url) {
  const sinceRaw = url.searchParams.get('since');
  let since = null;
  if (sinceRaw) {
    const parsed = Date.parse(sinceRaw);
    if (Number.isNaN(parsed)) {
      sendJson(res, 400, { error: 'Paramètre since invalide (ISO-8601 attendu)' });
      return;
    }
    since = parsed;
  }
  const limitRaw = Number.parseInt(url.searchParams.get('limit'), 10);
  const limit = Number.isFinite(limitRaw)
    ? Math.min(Math.max(limitRaw, 1), MAX_LIMIT)
    : DEFAULT_LIMIT;

  const selected = index
    .filter((entry) => {
      if (since === null) return true;
      const created = Date.parse(entry.createdAt);
      return !Number.isNaN(created) && created >= since;
    })
    .sort((left, right) => Date.parse(right.createdAt) - Date.parse(left.createdAt))
    .slice(0, limit)
    .map((entry) => {
      let stored = null;
      try {
        stored = JSON.parse(fs.readFileSync(reportPath(entry), 'utf8'));
      } catch (error) {
        stored = null;
      }
      if (!stored) return { ...entry, stacktrace: undefined };
      const { stacktrace, ...metadata } = stored;
      return metadata;
    });

  sendJson(res, 200, { reports: selected, count: selected.length });
}

function handleDetail(res, id) {
  if (!safeId(id)) {
    sendJson(res, 400, { error: 'Identifiant de rapport invalide' });
    return;
  }
  const entry = findEntry(id);
  if (!entry) {
    sendJson(res, 404, { error: 'Rapport introuvable' });
    return;
  }
  try {
    const raw = fs.readFileSync(reportPath(entry), 'utf8');
    sendJson(res, 200, JSON.parse(raw));
  } catch (error) {
    sendJson(res, 404, { error: 'Rapport introuvable' });
  }
}

function route(req, res) {
  const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
  const pathname = url.pathname.replace(/\/+$/, '') || '/';

  if (!pathname.startsWith('/api/bugreports')) {
    sendJson(res, 404, { error: 'Route inconnue' });
    return;
  }
  if (!authorized(req)) {
    sendJson(res, 401, { error: 'Clé de remontée invalide' });
    return;
  }

  if (pathname === '/api/bugreports') {
    if (req.method === 'POST') {
      handlePost(req, res);
      return;
    }
    if (req.method === 'GET') {
      handleList(req, res, url);
      return;
    }
    sendJson(res, 405, { error: 'Méthode non supportée' });
    return;
  }

  const match = pathname.match(/^\/api\/bugreports\/([^/]+)$/);
  if (match && req.method === 'GET') {
    handleDetail(res, decodeURIComponent(match[1]));
    return;
  }
  if (match) {
    sendJson(res, 405, { error: 'Méthode non supportée' });
    return;
  }
  sendJson(res, 404, { error: 'Route inconnue' });
}

function createServer() {
  ensureStorage();
  return http.createServer((req, res) => {
    try {
      route(req, res);
    } catch (error) {
      sendJson(res, 500, { error: 'Erreur interne' });
    }
  });
}

if (require.main === module) {
  ensureStorage();
  const server = createServer();
  server.listen(PORT, () => {
    process.stdout.write(
      `aoe-store server écoute sur http://0.0.0.0:${PORT} (data: ${DATA_DIR})\n`,
    );
  });
}

module.exports = { createServer, ensureStorage };

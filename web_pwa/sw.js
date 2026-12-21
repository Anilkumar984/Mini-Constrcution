const CACHE_NAME = 'mcz-pwa-v14';
const STATIC_ASSETS = [
  './',
  './index.html',
  './styles.css',
  './app.js',
  './api.js',
  './utils.js',
  './export.js',
  './views_ops.js',
  './views_admin.js',
  './manifest.json',
  './icons/icon.svg'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(STATIC_ASSETS))
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    )
  );
  self.clients.claim();
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET' || req.url.includes('supabase.co') || req.url.includes('/rest/v1/') || req.url.includes('/auth/v1/')) return;
  event.respondWith(
    caches.match(req).then((cached) => cached || fetch(req))
  );
});

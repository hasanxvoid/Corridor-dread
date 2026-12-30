const CACHE_PREFIX = 'nightmare-party-';
const CACHE_NAME = 'nightmare-party-v9.0.0-scarehouse';

const CORE_ASSETS = [
  './',
  './index.html',
  './version.json',
  './manifest.json',
  './css/styles.css',
  './js/version.js',
  './js/killers/killerData.js',
  './js/player.js',
  './js/chapters/chapterData.js',
  './js/audioManager.js',
  './js/engine/meshBuilder.js',
  './js/engine/pbrEngine.js',
  './js/models/characters3d.js',
  './js/ai/pathfinding.js',
  './js/suspenseDirector.js',
  './js/ai/predatorAI.js',
  './js/chapters/worldBuilder.js',
  './js/game.js',
  './assets/images/icon-192.png',
  './assets/images/icon-512.png'
];

self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(CACHE_NAME).then(c => c.addAll(CORE_ASSETS)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(k => k.startsWith(CACHE_PREFIX) && k !== CACHE_NAME).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

// Network-first for HTML/JS/version.json so updates push automatically to Android, PC & Web!
self.addEventListener('fetch', event => {
  const req = event.request;
  const isDocOrCode = req.mode === 'navigate' || /\.(html|js|css|json)$/.test(req.url);
  if (isDocOrCode) {
    event.respondWith(
      fetch(req).then(res => {
        const copy = res.clone();
        caches.open(CACHE_NAME).then(c => c.put(req, copy));
        return res;
      }).catch(() => caches.match(req))
    );
  } else {
    event.respondWith(
      caches.match(req).then(cached => cached || fetch(req).then(res => {
        const copy = res.clone();
        caches.open(CACHE_NAME).then(c => c.put(req, copy));
        return res;
      }))
    );
  }
});

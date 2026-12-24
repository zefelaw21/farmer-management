// Bump this version name when you want users to refresh all cached app files.
const CACHE_NAME = 'agrifin-app-v1';

// Core files needed to open the app shell when offline.
const APP_SHELL_FILES = [
  '/',
  '/index.html',
  '/manifest.webmanifest',
  '/favicon.svg',
  '/icons.svg',
];

// Find the built JS/CSS files inside index.html so even the first visit caches everything.
async function getBuiltAssetUrls() {
  try {
    const res = await fetch('/index.html', { cache: 'no-store' });
    if (!res.ok) return [];
    const html = await res.text();
    const matches = html.match(/\/assets\/[^"'\s>]+/g) || [];
    return [...new Set(matches)];
  } catch {
    return [];
  }
}

// 1. Install: save the app shell and built JS/CSS files on the user's device.
self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE_NAME);
    const assetUrls = await getBuiltAssetUrls();
    await cache.addAll([...APP_SHELL_FILES, ...assetUrls]);
    await self.skipWaiting();
  })());
});

// 2. Activate: remove old cache versions and take control of open tabs.
self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(
      keys
        .filter((key) => key !== CACHE_NAME)
        .map((key) => caches.delete(key))
    );
    await self.clients.claim();
  })());
});

// 3. Fetch: serve cached pages/files when the user has no internet connection.
self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  // Skip external URLs and backend API requests (those are handled by IndexedDB offline queue).
  if (url.origin !== self.location.origin || url.pathname.startsWith('/api/')) {
    return;
  }

  // For page navigation (e.g. opening /, /farmers, /offline-sync):
  // Try internet first so the user gets updates; fall back to cached index.html if offline.
  if (request.mode === 'navigate') {
    event.respondWith((async () => {
      try {
        const networkResponse = await fetch(request);
        return networkResponse;
      } catch {
        const cachedPage = await caches.match('/index.html');
        return cachedPage || Response.error();
      }
    })());
    return;
  }

  // For static assets (JS, CSS, images, icons):
  // Return cached copy if available; otherwise fetch from internet and save a copy.
  event.respondWith((async () => {
    const cached = await caches.match(request);
    if (cached) return cached;

    const networkResponse = await fetch(request);
    if (networkResponse && networkResponse.ok) {
      const cache = await caches.open(CACHE_NAME);
      cache.put(request, networkResponse.clone());
    }
    return networkResponse;
  })());
});

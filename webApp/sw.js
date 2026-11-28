const CACHE_PREFIX = `aroa-sanctuary:${self.registration.scope}:`;
const CACHE_NAME = `${CACHE_PREFIX}1`;
const LEGACY_CACHE_NAMES = new Set(['aroa-sanctuary-v1', 'aroa-sanctuary-v0.3.21']);
const HOME_URL = self.registration.scope;
const INDEX_URL = new URL('./index.html', HOME_URL).href;
const SHELL_ASSETS = [INDEX_URL, ...['./favicon.svg', './manifest.json'].map(path => new URL(path, HOME_URL).href)];
const SHELL_URLS = new Set([HOME_URL, ...SHELL_ASSETS]);

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE_NAME);
    await cache.addAll(SHELL_ASSETS);
    await self.skipWaiting();
  })());
});

async function removeOldCache(name) {
  if (name === CACHE_NAME) return;
  if (name.startsWith(CACHE_PREFIX) && /^\d+$/.test(name.slice(CACHE_PREFIX.length))) {
    await caches.delete(name);
    return;
  }
  if (!LEGACY_CACHE_NAMES.has(name)) return;

  // Old versions shared a cache name across scopes. Only remove a cache
  // whose full contents belong to the current demo shell.
  const cache = await caches.open(name);
  const requests = await cache.keys();
  if (requests.length && requests.every(request => SHELL_URLS.has(request.url))) {
    await caches.delete(name);
  }
}

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    await Promise.all((await caches.keys()).map(removeOldCache));
    await self.clients.claim();
  })());
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;
  const url = new URL(request.url);
  url.hash = '';
  if (!SHELL_URLS.has(url.href)) return;
  const cacheKey = url.href === HOME_URL ? INDEX_URL : url.href;

  event.respondWith((async () => {
    const cache = await caches.open(CACHE_NAME);
    const cached = await cache.match(cacheKey);
    if (cached && request.mode !== 'navigate') return cached;

    try {
      const response = await fetch(request);
      if (response.ok && !response.redirected) {
        // An online visit refreshes the HTML and restores a missing shell entry.
        await cache.put(cacheKey, response.clone()).catch(() => {});
      }
      return response;
    } catch (error) {
      if (cached) return cached;
      throw error;
    }
  })());
});

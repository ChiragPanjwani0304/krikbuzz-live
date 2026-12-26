const CACHE = 'krikbuzz-v1'

self.addEventListener('install', event => {
  self.skipWaiting()
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE)
    const html = await (await fetch('/')).text()
    const assets = [...html.matchAll(/"(\/assets\/[^"]+)"/g)].map(m => m[1])
    await cache.addAll(['/', ...assets])
  })())
})

self.addEventListener('fetch', event => {
  const request = event.request
  const url = new URL(request.url)
  if (request.method !== 'GET' || url.origin !== location.origin || url.pathname.startsWith('/api')) return

  event.respondWith((async () => {
    const cache = await caches.open(CACHE)
    try {
      const response = await fetch(request)
      if (response.ok) cache.put(request, response.clone())
      return response
    } catch {
      return (await cache.match(request, { ignoreVary: true })) ?? (await cache.match('/'))
    }
  })())
})
// Saves the whole site on the device so it works offline. The build fills in VERSION (a hash of
// every file's content, so any change makes a new cache) and FILES.
//   Pages and JSON: stale-while-revalidate. Students get the saved copy at once, and the copy
//                   is refreshed in the background for next time.
//   CSS, JS, icons: cache-first. They only change with VERSION.
//   Offline and not saved: offline.html.
const VERSION = "upng-ict-__VERSION__";
const FILES = __FILES__;
const OFFLINE = "offline.html";

self.addEventListener("install", (event) => {
  event.waitUntil(caches.open(VERSION).then((cache) => cache.addAll(FILES)).then(() => self.skipWaiting()));
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k.startsWith("upng-ict-") && k !== VERSION).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

function staleWhileRevalidate(event, req) {
  const network = fetch(req).then((res) => {
    if (res.ok) {
      const copy = res.clone();
      caches.open(VERSION).then((c) => c.put(req, copy));
    }
    return res;
  });
  event.waitUntil(network.then(() => undefined, () => undefined));
  return caches.match(req, { ignoreSearch: true }).then((hit) =>
    hit || network.catch(() => (req.mode === "navigate" ? caches.match(OFFLINE) : Response.error())));
}

self.addEventListener("fetch", (event) => {
  const req = event.request;
  const url = new URL(req.url);
  if (req.method !== "GET" || url.origin !== location.origin) return;
  if (req.mode === "navigate" || url.pathname.endsWith("/") || /\.(html|json)$/.test(url.pathname)) {
    event.respondWith(staleWhileRevalidate(event, req));
    return;
  }
  event.respondWith(caches.match(req, { ignoreSearch: true }).then((hit) => hit || fetch(req)));
});

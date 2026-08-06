const CACHE_NAME = "plasma-pwa-v20260806-1";
const SHELL = [
  "/",
  "/index.html",
  "/manifest.webmanifest",
  "/plasma-logo.jpeg",
  "/lab-background.png",
  "/bg-income.png",
  "/bg-expenses.png",
  "/bg-search.png",
  "/bg-admin.png"
];
const API_HOSTS = [
  "myeisskkdszbjmqxfppe.supabase.co"
];

self.addEventListener("install", event => {
  event.waitUntil(caches.open(CACHE_NAME).then(cache => cache.addAll(SHELL)).catch(() => {}));
  self.skipWaiting();
});

self.addEventListener("activate", event => {
  event.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k !== CACHE_NAME).map(k => caches.delete(k)))));
  self.clients.claim();
});

self.addEventListener("message", event => {
  if (event.data && event.data.type === "SKIP_WAITING") self.skipWaiting();
});

self.addEventListener("fetch", event => {
  const url = new URL(event.request.url);
  if (API_HOSTS.includes(url.hostname) || url.pathname === "/state" || url.pathname === "/events" || event.request.method !== "GET") return;
  if (url.pathname === "/" || url.pathname.endsWith(".html")) {
    event.respondWith(fetch(event.request, { cache: "no-store" }).then(res => {
      const copy = res.clone();
      caches.open(CACHE_NAME).then(cache => cache.put("/index.html", copy)).catch(() => {});
      return res;
    }).catch(() => caches.match("/index.html").then(res => res || caches.match("/"))));
    return;
  }
  event.respondWith(fetch(event.request).then(res => {
    const copy = res.clone();
    caches.open(CACHE_NAME).then(cache => cache.put(event.request, copy)).catch(() => {});
    return res;
  }).catch(() => caches.match(event.request).then(res => res || caches.match("/"))));
});

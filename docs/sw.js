// Permite instalar el pasaporte como app y abrirlo aunque la señal sea mala.
// Siempre intenta traer la versión nueva; si no hay internet, usa la guardada.
const CACHE = "pasaporte-v2";
const ARCHIVOS = ["./", "index.html", "config.js", "qrcode.js", "logo.png", "icono-192.png", "manifest.webmanifest"];

self.addEventListener("install", (e) => e.waitUntil(caches.open(CACHE).then((c) => c.addAll(ARCHIVOS))));
self.addEventListener("activate", (e) => e.waitUntil(self.clients.claim()));
self.addEventListener("fetch", (e) => {
  const url = new URL(e.request.url);
  if (e.request.method !== "GET" || url.origin !== location.origin) return;
  e.respondWith(
    fetch(e.request)
      .then((r) => {
        const copia = r.clone();
        caches.open(CACHE).then((c) => c.put(e.request, copia));
        return r;
      })
      .catch(() => caches.match(e.request, { ignoreSearch: true }))
  );
});

// Notificación de cumpleaños (la manda .github/workflows/cumples.yml por Firebase Cloud Messaging).
self.addEventListener("push", (e) => {
  let d = {};
  try { d = e.data ? e.data.json() : {}; } catch {}
  const n = d.data || d.notification || {};
  e.waitUntil(self.registration.showNotification(n.titulo || n.title || "Cósmica Coffee", {
    body: n.texto || n.body || "",
    icon: "icono-192.png",
    badge: "icono-192.png",
    tag: "cumple",
    data: { link: n.link || "./" },
  }));
});
self.addEventListener("notificationclick", (e) => {
  e.notification.close();
  const destino = new URL(e.notification.data?.link || "./", self.registration.scope).href;
  e.waitUntil((async () => {
    const abiertas = await self.clients.matchAll({ type: "window", includeUncontrolled: true });
    const ya = abiertas.find((c) => c.url.startsWith(self.registration.scope));
    if (ya) { await ya.focus(); return; }
    await self.clients.openWindow(destino);
  })());
});

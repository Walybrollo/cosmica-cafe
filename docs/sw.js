// Permite instalar el pasaporte como app y abrirlo aunque la señal sea mala.
// Siempre intenta traer la versión nueva; si no hay internet, usa la guardada.
const CACHE = "pasaporte-v4";
const ARCHIVOS = ["./", "index.html", "config.js", "qrcode.js", "logo.png", "icono-192.png", "manifest.webmanifest"];

self.addEventListener("install", (e) => e.waitUntil(caches.open(CACHE).then((c) => c.addAll(ARCHIVOS))));
self.addEventListener("activate", (e) => e.waitUntil(
  caches.keys()
    .then((ks) => Promise.all(ks.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
    .then(() => self.clients.claim())
));
self.addEventListener("fetch", (e) => {
  const url = new URL(e.request.url);
  if (e.request.method !== "GET" || url.origin !== location.origin) return;
  e.respondWith(
    // Si la red no contesta en 5 s (señal mala), se usa la copia guardada para no quedar en blanco.
    Promise.race([fetch(e.request), new Promise((_, no) => setTimeout(() => no(new Error("lenta")), 5000))])
      .then((r) => {
        const copia = r.clone();
        caches.open(CACHE).then((c) => c.put(e.request, copia));
        return r;
      })
      .catch(async () => (await caches.match(e.request, { ignoreSearch: true })) || fetch(e.request))
  );
});

// Notificaciones de cumpleaños y de promos (las manda GitHub por Firebase Cloud Messaging,
// ver .github/workflows/cumples.yml y promos.yml).
self.addEventListener("push", (e) => {
  let d = {};
  try { d = e.data ? e.data.json() : {}; } catch {}
  const n = d.data || d.notification || {};
  e.waitUntil((async () => {
    const opciones = {
      body: n.texto || n.body || "",
      icon: "icono-192.png",
      badge: "icono-192.png",
      tag: n.tipo === "promo" ? "promo-" + (n.id || "") : "cumple",
      data: { link: n.link || "./" },
    };
    // La imagen de la promo no entra en el aviso: se baja aparte (las promos son públicas).
    if (n.imagen) {
      try {
        const r = await fetch(n.imagen);
        const j = await r.json();
        const img = j?.fields?.imagen?.stringValue;
        if (img && img.startsWith("data:image/")) opciones.image = img;
      } catch {}
    }
    await self.registration.showNotification(n.titulo || n.title || "Cósmica Coffee", opciones);
  })());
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

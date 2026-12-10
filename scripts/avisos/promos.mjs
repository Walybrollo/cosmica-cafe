// Manda por notificación las promos nuevas que se cargaron en la app del local (pestaña Menú > Promos)
// a los clientes que aceptaron recibirlas en su pasaporte. Lo corre GitHub cada 15 minutos
// (.github/workflows/promos.yml). Necesita la clave de una cuenta de servicio de Firebase en FIREBASE_SA.
import { readFileSync } from "node:fs";
import { initializeApp, cert } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";

const PASAPORTE = "https://walybrollo.github.io/cosmica-cafe/";
// La clave pública de la app Web, para que el celular pueda bajar la imagen de la promo.
const config = readFileSync(new URL("../../docs/config.js", import.meta.url), "utf8");
const apiKey = config.match(/apiKey:\s*"([^"]+)"/)?.[1] || "";
const projectId = config.match(/projectId:\s*"([^"]+)"/)?.[1] || "cosmica-cafe";

initializeApp({ credential: cert(JSON.parse(process.env.FIREBASE_SA)) });
const db = getFirestore();
const fcm = getMessaging();

// Pendientes de envío: se saltean los borradores y las programadas para más tarde.
const ahora = Date.now();
const pendientes = (await db.collection("promos").where("enviada", "==", false).get()).docs
  .filter((d) => !d.data().borrador && (d.data().programadaPara || 0) <= ahora);
if (!pendientes.length) {
  console.log("No hay promos para mandar ahora.");
  process.exit(0);
}

const clientes = await db.collection("clientes").where("promos", "==", true).get();
const destinos = clientes.docs.filter((d) => d.data().avisos).map((d) => ({ ref: d.ref, token: d.data().avisos }));
const corto = (t, n) => (t.length > n ? t.slice(0, n - 1) + "…" : t);

for (const doc of pendientes.sort((a, b) => (a.data().creada || 0) - (b.data().creada || 0))) {
  const p = doc.data();
  const titulo = (p.titulo || "").trim() || "🪐 Nueva promo en Cósmica";
  const datos = {
    tipo: "promo",
    id: doc.id,
    titulo: corto(titulo, 80),
    texto: corto((p.texto || "").trim() || "Entrá a tu pasaporte para verla.", 220),
    link: PASAPORTE + "#promos",
  };
  if (p.imagen) {
    datos.imagen = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents/promos/${doc.id}` +
      `?mask.fieldPaths=imagen${apiKey ? "&key=" + apiKey : ""}`;
  }
  let enviados = 0;
  // De a 500 direcciones por envío (el máximo de Firebase).
  for (let i = 0; i < destinos.length; i += 500) {
    const lote = destinos.slice(i, i + 500);
    const r = await fcm.sendEachForMulticast({
      tokens: lote.map((x) => x.token),
      data: datos,
      webpush: { headers: { Urgency: "normal", TTL: String(3 * 24 * 3600) }, fcmOptions: { link: datos.link } },
    });
    enviados += r.successCount;
    await Promise.all(r.responses.map(async (res, k) => {
      const codigo = res.error?.code;
      if (codigo === "messaging/registration-token-not-registered" || codigo === "messaging/invalid-registration-token") {
        // Desinstaló o bloqueó las notificaciones: se borra la dirección vieja.
        await lote[k].ref.update({ avisos: FieldValue.delete() }).catch(() => {});
      } else if (codigo) {
        console.log(`No se pudo avisar a ${lote[k].ref.id}: ${codigo}`);
      }
    }));
  }
  await doc.ref.update({ enviada: true, enviados, enviadaEn: Date.now() });
  console.log(`Promo "${titulo}": enviada a ${enviados} de ${destinos.length} clientes.`);
}

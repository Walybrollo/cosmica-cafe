// Manda "Hoy es tu cumple, pasá a buscar tu café gratis" a los clientes que cumplen años hoy
// y dejaron que les avisemos. Lo corre GitHub todos los días (.github/workflows/cumples.yml).
// Necesita la clave de una cuenta de servicio de Firebase en la variable FIREBASE_SA.
import { initializeApp, cert } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";

const ZONA = process.env.ZONA || "America/Argentina/Buenos_Aires";
const PASAPORTE = "https://walybrollo.github.io/cosmica-cafe/";

// Fecha de hoy en la zona del local.
const partes = Object.fromEntries(
  new Intl.DateTimeFormat("en-CA", { timeZone: ZONA, year: "numeric", month: "2-digit", day: "2-digit" })
    .formatToParts(new Date()).map((p) => [p.type, p.value])
);
const anio = Number(partes.year);
const hoy = `${partes.month}-${partes.day}`;
const bisiesto = (a) => (a % 4 === 0 && a % 100 !== 0) || a % 400 === 0;
// Los del 29/2 festejan el 28/2 si el año no es bisiesto.
const fechas = hoy === "02-28" && !bisiesto(anio) ? [hoy, "02-29"] : [hoy];

initializeApp({ credential: cert(JSON.parse(process.env.FIREBASE_SA)) });
const db = getFirestore();
const fcm = getMessaging();

const snap = await db.collection("clientes").where("cumple", "in", fechas).get();
let enviados = 0;
for (const doc of snap.docs) {
  const c = doc.data();
  if (!c.avisos || c.cumpleCanjeado === anio) continue;
  const nombre = (c.nombre || "").trim();
  try {
    await fcm.send({
      token: c.avisos,
      data: {
        titulo: `🎂 ¡Feliz cumple${nombre ? ", " + nombre : ""}!`,
        texto: "Hoy es tu cumple: pasá por Cósmica a buscar tu café gratis ☕",
        link: PASAPORTE,
      },
      webpush: { headers: { Urgency: "high", TTL: "43200" }, fcmOptions: { link: PASAPORTE } },
    });
    enviados++;
  } catch (e) {
    console.log(`No se pudo avisar a ${doc.id}: ${e.code || e.message}`);
    // Si desinstaló o bloqueó las notificaciones, se borra la dirección vieja.
    if (e.code === "messaging/registration-token-not-registered" || e.code === "messaging/invalid-registration-token") {
      await doc.ref.update({ avisos: FieldValue.delete() });
    }
  }
}
console.log(`Hoy (${hoy}) cumplen ${snap.size} clientes; avisos enviados: ${enviados}.`);

// Conexión con el proyecto de Firebase de Cósmica (el mismo que usa la app del local).
// Si el pasaporte muestra un error de conexión, en la consola de Firebase andá a
// Configuración del proyecto > Tus apps > Agregar app > Web (</>), y pegá acá los datos que te da.
export const firebaseConfig = {
  apiKey: "AIzaSyACSRcBaCxXHwdijVKerlIqAY91lHLM98U",
  authDomain: "cosmica-cafe.firebaseapp.com",
  projectId: "cosmica-cafe",
  storageBucket: "cosmica-cafe.firebasestorage.app",
  messagingSenderId: "255888566458",
  // Hace falta para las notificaciones: sale de registrar la app Web en Firebase.
  appId: "",
};

// Cuántos sellos hacen falta para el café gratis (el 7mo va por la casa).
export const SELLOS_PARA_PREMIO = 6;

// Días que dura el café de cumpleaños desde el día del cumple (una vez por año).
export const DIAS_CUMPLE = 7;

// Clave pública para las notificaciones (Firebase > Configuración del proyecto > Cloud Messaging >
// Certificados push web > Generar par de claves). Vacía = no se ofrece el aviso por notificación.
export const AVISOS_VAPID = "";

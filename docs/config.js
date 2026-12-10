// Conexión con el proyecto de Firebase de Cósmica (el mismo que usa la app del local).
// Sale de la consola de Firebase: Configuración del proyecto > Tus apps > app Web "Pasaporte".
export const firebaseConfig = {
  apiKey: "AIzaSyC5XIy-gZ1Z3P-zzp6ou7ywHcjenEPzaiM",
  authDomain: "cosmica-cafe.firebaseapp.com",
  projectId: "cosmica-cafe",
  storageBucket: "cosmica-cafe.firebasestorage.app",
  messagingSenderId: "255888566458",
  // Datos de la app Web "Pasaporte" registrada en Firebase (hacen falta para las notificaciones).
  appId: "1:255888566458:web:5b48bed2aa181c24857a83",
};

// Cuántos sellos hacen falta para el café gratis (el 7mo va por la casa).
export const SELLOS_PARA_PREMIO = 6;

// Días que dura el café de cumpleaños desde el día del cumple (una vez por año).
export const DIAS_CUMPLE = 7;

// Clave pública para las notificaciones (Firebase > Configuración del proyecto > Cloud Messaging >
// Certificados push web > Generar par de claves). Vacía = no se ofrece el aviso por notificación.
export const AVISOS_VAPID = "BIo4FfXRVOzeALZwRDD3cqh4t5QdZ0O-jfKQLEafYE0yORU0Fs5JPSfusYOXkETvHjhYLY0iisV2vEu1mdJO6Jo";

package com.cosmica.cafeteria.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.InputChip
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cosmica.cafeteria.CafeViewModel
import com.cosmica.cafeteria.data.Promo
import com.cosmica.cafeteria.ui.Formato
import com.cosmica.cafeteria.ui.theme.Ambar
import com.cosmica.cafeteria.ui.theme.Borde
import com.cosmica.cafeteria.ui.theme.Ganancia
import com.cosmica.cafeteria.ui.theme.Perdida
import com.cosmica.cafeteria.ui.theme.Tarjeta
import com.cosmica.cafeteria.ui.theme.TextoSuave
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private const val MAX_TITULO = 60
private const val MAX_TEXTO = 200

/** Promos por notificación: se escribe el mensaje y/o se elige una imagen, y GitHub la manda en unos minutos. */
@Composable
fun PromosScreen(vm: CafeViewModel, modifier: Modifier) {
    val promos by vm.promos.collectAsState()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var titulo by rememberSaveable { mutableStateOf("") }
    var texto by rememberSaveable { mutableStateOf("") }
    var imagen by remember { mutableStateOf("") }
    var preparando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var confirmar by remember { mutableStateOf(false) }
    var suscriptos by remember { mutableStateOf<Long?>(null) }
    var quitar by remember { mutableStateOf<Promo?>(null) }
    var borrar by remember { mutableStateOf<Promo?>(null) }
    // Borrador que se está editando (vacío = promo nueva) y cuándo mandarla (null = ahora).
    var editando by rememberSaveable { mutableStateOf("") }
    var cuando by rememberSaveable { mutableStateOf<Long?>(null) }
    var eligiendoCuando by remember { mutableStateOf(false) }
    val limpiar = { titulo = ""; texto = ""; imagen = ""; editando = ""; cuando = null }

    LaunchedEffect(promos.size) { suscriptos = vm.clientesConPromos() }

    val elegir = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        preparando = true
        aviso = null
        alcance.launch {
            val lista = withContext(Dispatchers.IO) { runCatching { achicarImagen(contexto, uri) }.getOrNull() }
            preparando = false
            if (lista == null) aviso = "No se pudo usar esa imagen. Probá con otra." else imagen = lista
        }
    }

    val puedeEnviar = (titulo.isNotBlank() || texto.isNotBlank() || imagen.isNotEmpty()) && !preparando
    val pendientes = promos.filter { !it.enviada }
    val enviadas = promos.filter { it.enviada }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = Tarjeta, border = BorderStroke(1.dp, Borde)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (editando.isEmpty()) "Nueva promo" else "Editando borrador", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        if (editando.isNotEmpty()) TextButton(onClick = limpiar) { Text("Descartar cambios", color = TextoSuave) }
                    }
                    Text(
                        when (val n = suscriptos) {
                            null -> "Les llega a los clientes que aceptaron recibir promos en su pasaporte."
                            0L -> "Todavía ningún cliente aceptó recibir promos. Igual queda a la vista en su pasaporte."
                            1L -> "Le llega a 1 cliente y queda a la vista en el pasaporte de todos."
                            else -> "Les llega a $n clientes y queda a la vista en el pasaporte de todos."
                        },
                        color = TextoSuave,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                    )
                    OutlinedTextField(
                        value = titulo,
                        onValueChange = { titulo = it.take(MAX_TITULO) },
                        label = { Text("Título (ej: ☕ Happy hour)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Borde, focusedBorderColor = Ambar),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it.take(MAX_TEXTO) },
                        label = { Text("Mensaje (ej: 2x1 en cafés de 16 a 18 h)") },
                        minLines = 2,
                        maxLines = 5,
                        supportingText = { Text("${texto.length}/$MAX_TEXTO") },
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Borde, focusedBorderColor = Ambar),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    if (imagen.isNotEmpty()) {
                        Box(Modifier.padding(top = 4.dp)) {
                            ImagenPromo(imagen, Modifier.fillMaxWidth().heightIn(max = 260.dp))
                            IconButton(onClick = { imagen = "" }, modifier = Modifier.align(Alignment.TopEnd)) {
                                Surface(shape = RoundedCornerShape(50), color = Tarjeta.copy(alpha = 0.85f)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Quitar imagen", modifier = Modifier.padding(4.dp))
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { elegir.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            enabled = !preparando,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Ambar.copy(alpha = 0.6f)),
                        ) {
                            if (preparando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Outlined.Image, contentDescription = null, tint = Ambar)
                            Spacer(Modifier.width(8.dp))
                            Text("Agregar imagen (opcional)", color = Ambar, fontWeight = FontWeight.Bold)
                        }
                    }
                    aviso?.let { Text(it, color = Perdida, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
                    // Cuándo mandarla: ahora o en un día y hora.
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = cuando == null,
                            onClick = { cuando = null },
                            label = { Text("Mandar ahora") },
                        )
                        InputChip(
                            selected = cuando != null,
                            onClick = { eligiendoCuando = true },
                            leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(cuando?.let { "Programada: ${Formato.fechaHora(it)}" } ?: "Programar") },
                        )
                    }
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                vm.guardarPromo(editando, titulo, texto, imagen, borrador = true, programadaPara = cuando ?: 0)
                                limpiar()
                                aviso = null
                            },
                            enabled = puedeEnviar,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier.weight(1f),
                        ) { Text("Guardar borrador", fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = {
                                if (cuando != null && cuando!! <= System.currentTimeMillis()) aviso = "Esa hora ya pasó. Elegí otra o tocá Mandar ahora."
                                else confirmar = true
                            },
                            enabled = puedeEnviar,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(if (cuando == null) Icons.AutoMirrored.Filled.Send else Icons.Filled.Schedule, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (cuando == null) "Enviar" else "Programar", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        if (pendientes.isNotEmpty()) {
            item { Text("BORRADORES Y PROGRAMADAS", color = TextoSuave, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp) }
        }
        items(pendientes, key = { it.id }) { p ->
            // Si ya está saliendo ("enviando…"), no se toca para no mandarla dos veces.
            val saliendo = !p.borrador && p.programadaPara <= System.currentTimeMillis()
            FilaPromo(
                p,
                alEditar = if (saliendo) null else ({
                    // Mientras se edita queda como borrador, así GitHub no la manda a medio cambiar.
                    if (!p.borrador) vm.guardarPromo(p.id, p.titulo, p.texto, p.imagen, borrador = true, programadaPara = p.programadaPara)
                    editando = p.id; titulo = p.titulo; texto = p.texto; imagen = p.imagen
                    cuando = p.programadaPara.takeIf { it > System.currentTimeMillis() }
                    aviso = null
                }),
                alBorrar = if (saliendo) null else ({ borrar = p }),
            )
        }
        if (enviadas.isNotEmpty()) {
            item { Text("ENVIADAS", color = TextoSuave, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp) }
        }
        items(enviadas, key = { it.id }) { p -> FilaPromo(p, alTerminar = { quitar = p }) }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text(if (cuando == null) "¿Mandar la promo?" else "¿Programar la promo?") },
            text = {
                val aQuien = suscriptos?.let { " a $it ${if (it == 1L) "cliente" else "clientes"}" } ?: ""
                Text(
                    (cuando?.let { "Se manda$aQuien el ${Formato.fechaHora(it)} (puede demorar hasta 30 minutos)" }
                        ?: "Llega como notificación$aQuien en 15 a 30 minutos") +
                        ". Una vez enviada no se puede borrar del celular de los clientes."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.guardarPromo(editando, titulo, texto, imagen, borrador = false, programadaPara = cuando ?: 0)
                    limpiar(); confirmar = false
                }) { Text(if (cuando == null) "Mandar" else "Programar") }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        )
    }

    borrar?.let { p ->
        AlertDialog(
            onDismissRequest = { borrar = null },
            title = { Text("¿Borrar esta promo?") },
            text = { Text(if (p.borrador) "Se borra el borrador." else "Se cancela y no se manda.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.borrarPromo(p)
                    if (editando == p.id) limpiar()
                    borrar = null
                }) { Text("Borrar", color = Perdida) }
            },
            dismissButton = { TextButton(onClick = { borrar = null }) { Text("Cancelar") } },
        )
    }

    if (eligiendoCuando) {
        ElegirFechaHora(
            inicial = cuando,
            alCerrar = { eligiendoCuando = false },
            alElegir = { cuando = it; eligiendoCuando = false; aviso = null },
        )
    }

    quitar?.let { p ->
        AlertDialog(
            onDismissRequest = { quitar = null },
            title = { Text("¿Terminar esta promo?") },
            text = { Text("Deja de verse en el pasaporte de los clientes. La notificación que ya les llegó no se puede borrar.") },
            confirmButton = { TextButton(onClick = { vm.quitarPromo(p); quitar = null }) { Text("Terminar") } },
            dismissButton = { TextButton(onClick = { quitar = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun FilaPromo(p: Promo, alTerminar: (() -> Unit)? = null, alEditar: (() -> Unit)? = null, alBorrar: (() -> Unit)? = null) {
    Surface(shape = RoundedCornerShape(16.dp), color = Tarjeta, border = BorderStroke(1.dp, Borde)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (p.imagen.isNotEmpty()) {
                ImagenPromo(p.imagen, Modifier.size(64.dp), recortar = true)
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(p.titulo.ifBlank { p.texto.ifBlank { "Promo con imagen" } }, fontWeight = FontWeight.Bold, maxLines = 2)
                if (p.titulo.isNotBlank() && p.texto.isNotBlank()) Text(p.texto, color = TextoSuave, fontSize = 13.sp, maxLines = 2)
                Text(
                    listOfNotNull(
                        Formato.fechaHora(p.creada),
                        when {
                            p.borrador -> "borrador"
                            !p.enviada && p.programadaPara > System.currentTimeMillis() -> "programada para ${Formato.fechaHora(p.programadaPara)}"
                            !p.enviada -> "enviando…"
                            p.enviados == 1 -> "llegó a 1 cliente"
                            else -> "llegó a ${p.enviados} clientes"
                        },
                        if (!p.activa) "terminada" else null,
                    ).joinToString(" · "),
                    color = when { p.enviada -> Ganancia; p.borrador -> TextoSuave; else -> Ambar },
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (alEditar != null) TextButton(onClick = alEditar) { Text("Editar", color = Ambar) }
                if (alBorrar != null) TextButton(onClick = alBorrar) { Text("Borrar", color = TextoSuave) }
                if (alTerminar != null && p.activa) TextButton(onClick = alTerminar) { Text("Terminar", color = TextoSuave) }
            }
        }
    }
}

@Composable
private fun ImagenPromo(datos: String, modifier: Modifier, recortar: Boolean = false) {
    val bitmap: ImageBitmap? = remember(datos) {
        runCatching {
            val bytes = Base64.decode(datos.substringAfter("base64,"), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = if (recortar) ContentScale.Crop else ContentScale.Fit,
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
        )
    }
}

/**
 * Achica la foto elegida (lado mayor 1080 px, JPEG) para guardarla dentro de la promo en Firestore,
 * que acepta hasta 1 MB por documento. Devuelve "data:image/jpeg;base64,...".
 */
private fun achicarImagen(contexto: Context, uri: Uri): String {
    val original: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(contexto.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val lado = maxOf(info.size.width, info.size.height)
            if (lado > 1080) {
                val escala = 1080f / lado
                decoder.setTargetSize((info.size.width * escala).toInt(), (info.size.height * escala).toInt())
            }
        }
    } else {
        val bytes = contexto.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, limites)
        var muestra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / (muestra * 2) >= 1080) muestra *= 2
        val b = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = muestra })
        val lado = maxOf(b.width, b.height)
        if (lado > 1080) Bitmap.createScaledBitmap(b, b.width * 1080 / lado, b.height * 1080 / lado, true) else b
    }
    var calidad = 82
    var salida: ByteArray
    do {
        salida = ByteArrayOutputStream().use { o -> original.compress(Bitmap.CompressFormat.JPEG, calidad, o); o.toByteArray() }
        calidad -= 10
    } while (salida.size > 450_000 && calidad >= 40)
    return "data:image/jpeg;base64," + Base64.encodeToString(salida, Base64.NO_WRAP)
}

/** Calendario y después reloj, para programar una promo. Solo deja elegir desde hoy. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElegirFechaHora(inicial: Long?, alCerrar: () -> Unit, alElegir: (Long) -> Unit) {
    val zona = ZoneId.systemDefault()
    val base = inicial?.let { Instant.ofEpochMilli(it).atZone(zona).toLocalDateTime() }
        ?: LocalDateTime.now().plusHours(1).withMinute(0)
    var dia by remember { mutableStateOf<LocalDate?>(null) }
    val hoyUtc = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    if (dia == null) {
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = base.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= hoyUtc
            },
        )
        DatePickerDialog(
            onDismissRequest = alCerrar,
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { dia = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                }) { Text("Siguiente") }
            },
            dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
        ) {
            DatePicker(state = estado, title = { Text("¿Qué día la mandamos?", Modifier.padding(start = 24.dp, top = 16.dp)) })
        }
    } else {
        val reloj = rememberTimePickerState(initialHour = base.hour, initialMinute = base.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = alCerrar,
            title = { Text("¿A qué hora?") },
            text = { TimePicker(state = reloj) },
            confirmButton = {
                TextButton(onClick = {
                    alElegir(dia!!.atTime(LocalTime.of(reloj.hour, reloj.minute)).atZone(zona).toInstant().toEpochMilli())
                }) { Text("Listo") }
            },
            dismissButton = { TextButton(onClick = { dia = null }) { Text("Atrás") } },
        )
    }
}

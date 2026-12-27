package com.cosmica.cafeteria.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cosmica.cafeteria.CafeViewModel
import com.cosmica.cafeteria.data.Cliente
import com.cosmica.cafeteria.data.Pasaporte
import com.cosmica.cafeteria.ui.Formato
import com.cosmica.cafeteria.ui.theme.Ambar
import com.cosmica.cafeteria.ui.theme.Borde
import com.cosmica.cafeteria.ui.theme.Perdida
import com.cosmica.cafeteria.ui.theme.Tarjeta
import com.cosmica.cafeteria.ui.theme.TextoSuave

/** Todos los pasaportes: buscar, sumar o descontar sellos a mano y borrar los duplicados. */
@Composable
fun ClientesScreen(vm: CafeViewModel, modifier: Modifier) {
    val clientes by vm.clientes.collectAsState()
    var buscar by rememberSaveable { mutableStateOf("") }
    var abierto by remember { mutableStateOf<String?>(null) }

    // Mismo nombre en más de un pasaporte: puede ser un duplicado.
    val repetidos = clientes.groupingBy { it.nombre.trim().lowercase() }.eachCount().filter { it.key.isNotEmpty() && it.value > 1 }.keys
    val t = buscar.trim().lowercase()
    val lista = if (t.isEmpty()) clientes else clientes.filter { it.nombre.lowercase().contains(t) || it.codigo.lowercase() == t }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(
                value = buscar,
                onValueChange = { buscar = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Buscar por nombre o código") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Borde, focusedBorderColor = Ambar),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                when (clientes.size) {
                    0 -> "Todavía no hay pasaportes."
                    1 -> "1 pasaporte. Tocalo para sumar o descontar sellos."
                    else -> "${clientes.size} pasaportes. Tocá uno para sumar o descontar sellos."
                },
                color = TextoSuave,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (lista.isEmpty() && t.isNotEmpty()) {
            item { Text("No hay ningún pasaporte con \"$buscar\".", color = TextoSuave) }
        }
        items(lista, key = { it.id }) { c ->
            FilaCliente(c, posibleDuplicado = c.nombre.trim().lowercase() in repetidos) { abierto = c.id }
        }
    }

    // Se busca en la lista viva, así el diálogo muestra los sellos al día.
    clientes.firstOrNull { it.id == abierto }?.let { c ->
        DialogoCliente(
            c = c,
            alCerrar = { abierto = null },
            alAjustar = { cambio -> vm.ajustarSellos(c, cambio); abierto = null },
            alBorrar = { vm.borrarCliente(c); abierto = null },
        )
    }
}

private fun resumen(c: Cliente): String {
    val partes = mutableListOf("${c.sellos} de ${Pasaporte.SELLOS_PARA_PREMIO} sellos")
    if (c.canjes > 0) partes += if (c.canjes == 1) "1 café gratis canjeado" else "${c.canjes} cafés gratis canjeados"
    return partes.joinToString(" · ")
}

@Composable
private fun FilaCliente(c: Cliente, posibleDuplicado: Boolean, alTocar: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Tarjeta,
        border = BorderStroke(1.dp, if (posibleDuplicado) Ambar.copy(alpha = 0.6f) else Borde),
        modifier = Modifier.fillMaxWidth().clickable(onClick = alTocar),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(c.nombre.ifBlank { "Sin nombre" }, fontWeight = FontWeight.Bold)
                Text(resumen(c), color = TextoSuave, fontSize = 13.sp)
                Text(
                    listOfNotNull(
                        "Código ${c.codigo}",
                        if (c.ultimaVisita > 0) "última visita ${Formato.fecha(c.ultimaVisita)}" else "sin visitas",
                        if (posibleDuplicado) "¿duplicado?" else null,
                        if (c.sellos > Pasaporte.SELLOS_PARA_PREMIO) "pasó los ${Pasaporte.SELLOS_PARA_PREMIO}: ¿café gratis sin canjear?" else null,
                    ).joinToString(" · "),
                    color = if (posibleDuplicado || c.sellos > Pasaporte.SELLOS_PARA_PREMIO) Ambar else TextoSuave,
                    fontSize = 12.sp,
                )
            }
            Text(
                if (c.sellos >= Pasaporte.SELLOS_PARA_PREMIO) "☕" else "${c.sellos}/${Pasaporte.SELLOS_PARA_PREMIO}",
                color = Ambar,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
            )
        }
    }
}

@Composable
private fun DialogoCliente(c: Cliente, alCerrar: () -> Unit, alAjustar: (Int) -> Unit, alBorrar: () -> Unit) {
    var cambio by remember(c.id) { mutableIntStateOf(0) }
    var borrar by remember(c.id) { mutableStateOf(false) }
    val nuevo = c.sellos + cambio

    if (borrar) {
        AlertDialog(
            onDismissRequest = { borrar = false },
            title = { Text("¿Eliminar el pasaporte de ${c.nombre.ifBlank { "este cliente" }}?") },
            text = {
                Text(
                    "Se pierden sus ${c.sellos} sellos y no se puede deshacer. Usalo solo si está duplicado: " +
                        "si antes le pasaste los sellos al pasaporte nuevo, no pierde nada. " +
                        "Si el cliente vuelve a abrir este pasaporte, le va a pedir el nombre y arranca en 0."
                )
            },
            confirmButton = { TextButton(onClick = alBorrar) { Text("Eliminar", color = Perdida) } },
            dismissButton = { TextButton(onClick = { borrar = false }) { Text("Cancelar") } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(c.nombre.ifBlank { "Sin nombre" }) },
        text = {
            Column {
                Text(resumen(c), color = TextoSuave)
                Text(
                    listOfNotNull(
                        "Código ${c.codigo}",
                        if (c.creado > 0) "creado ${Formato.fecha(c.creado)}" else null,
                        if (c.ultimaVisita > 0) "última visita ${Formato.fechaHora(c.ultimaVisita)}" else null,
                        if (c.cumple.isNotEmpty()) "cumple ${c.cumple.split("-").reversed().joinToString("/")}" else null,
                        if (c.promos) "recibe promos" else null,
                    ).joinToString("\n"),
                    color = TextoSuave,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text("Sumar o descontar sellos", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { cambio-- }, enabled = nuevo > 0) {
                        Icon(Icons.Filled.Remove, contentDescription = "Descontar un sello")
                    }
                    Text(
                        when {
                            cambio > 0 -> "+$cambio"
                            else -> "$cambio"
                        },
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (cambio < 0) Perdida else Ambar,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalIconButton(onClick = { cambio++ }, enabled = cambio < Pasaporte.SELLOS_PARA_PREMIO) {
                        Icon(Icons.Filled.Add, contentDescription = "Sumar un sello")
                    }
                }
                if (cambio != 0) {
                    Text(
                        "Queda con $nuevo ${if (nuevo == 1) "sello" else "sellos"}.",
                        color = TextoSuave,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    )
                }
                Spacer(Modifier.size(12.dp))
                TextButton(onClick = { borrar = true }) { Text("Eliminar pasaporte (duplicado)", color = Perdida) }
            }
        },
        confirmButton = {
            TextButton(onClick = { alAjustar(cambio) }, enabled = cambio != 0) {
                Text(if (cambio >= 0) "Sumar" else "Descontar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } },
    )
}

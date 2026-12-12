package com.cosmica.cafeteria.data

/** Un producto del menú. Si se quita del menú queda inactivo para no perder el historial. */
data class Producto(
    val id: String = "",
    val nombre: String,
    val categoria: String,
    val precio: Double,
    val costo: Double,
    val activo: Boolean = true,
)

val Producto.ganancia: Double get() = precio - costo
val Producto.margen: Double get() = if (precio > 0) ganancia / precio else 0.0

/** Línea de una venta. Guarda nombre, precio y costo del momento, así el balance no cambia si después se edita el menú. */
data class VentaItem(
    val productoId: String,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val costoUnitario: Double,
)

data class Venta(
    val id: String = "",
    val fecha: Long,
    val total: Double,
    val costoTotal: Double,
    val metodoPago: String,
    val vendedor: String,
    val items: List<VentaItem>,
    /** Plata descontada del subtotal; el total ya la tiene restada. */
    val descuento: Double = 0.0,
    /** Cliente del pasaporte de sellos al que se le sellaron cafés en esta venta (vacío si ninguno). */
    val clienteId: String = "",
    val clienteNombre: String = "",
    /** Sellos que se le sumaron al cliente con esta venta y si canjeó su café gratis (para devolverlos si se borra). */
    val sellos: Int = 0,
    val canje: Boolean = false,
    /** true si con esta venta el cliente usó su café de cumpleaños. */
    val cumple: Boolean = false,
)

val Venta.subtotal: Double get() = items.sumOf { it.cantidad * it.precioUnitario }
val Venta.esConsumo: Boolean get() = metodoPago == Categorias.CONSUMO

/** Cierre de caja de un día. El id es la fecha (2026-11-07), así hay uno solo por día. */
data class Cierre(
    val dia: String,
    val fondoInicial: Double,
    val ventasEfectivo: Double,
    val ventasOtros: Double,
    val contado: Double,
    val cerradoPor: String,
    val nota: String = "",
    val fecha: Long = 0,
) {
    val esperado: Double get() = fondoInicial + ventasEfectivo
    val diferencia: Double get() = contado - esperado
}

/**
 * Un insumo con stock. Si tiene [productoId], se descuenta solo cada vez que se vende ese producto
 * (alfajores, galletas). Si no, se actualiza con compras y conteos (café, leche, vasos).
 */
data class Insumo(
    val id: String = "",
    val nombre: String,
    val unidad: String,
    val cantidad: Double,
    val minimo: Double,
    val productoId: String = "",
)

/** Cambio de stock: compra (+), conteo (lo que había menos lo contado), venta (-) o ajuste. */
data class MovimientoStock(
    val insumoId: String,
    val fecha: Long,
    val tipo: String,
    val cambio: Double,
)

/** Cliente con pasaporte de sellos (se registra solo desde la página del pasaporte). */
data class Cliente(
    val id: String,
    val nombre: String,
    val codigo: String,
    val sellos: Int,
    val canjes: Int,
    /** Cumpleaños "MM-DD" que cargó el cliente en el pasaporte (vacío si no lo cargó). */
    val cumple: String = "",
    /** Año en que usó su último café de cumpleaños (0 si nunca). */
    val cumpleCanjeado: Int = 0,
    /** Última vez que se le sellaron cafés (0 si nunca). */
    val ultimaVisita: Long = 0,
    /** Cuándo creó el pasaporte (0 si no se sabe). */
    val creado: Long = 0,
    /** Si aceptó recibir promos. */
    val promos: Boolean = false,
) {
    /**
     * Si hoy tiene el café de cumpleaños disponible, el año de ese cumple; si no, null.
     * Vale desde el día del cumple y los [Pasaporte.DIAS_CUMPLE] - 1 días siguientes, una vez por año.
     */
    fun cumpleDisponible(hoy: java.time.LocalDate = java.time.LocalDate.now()): Int? {
        val partes = cumple.split("-").mapNotNull { it.toIntOrNull() }
        if (partes.size != 2) return null
        val (mes, dia) = partes
        return listOf(hoy.year, hoy.year - 1).firstOrNull { anio ->
            val ym = java.time.YearMonth.of(anio, mes.coerceIn(1, 12))
            val inicio = ym.atDay(dia.coerceIn(1, ym.lengthOfMonth())) // 29/2 en años no bisiestos = 28/2
            !hoy.isBefore(inicio) && hoy.isBefore(inicio.plusDays(Pasaporte.DIAS_CUMPLE)) && cumpleCanjeado != anio
        }
    }
}

object Pasaporte {
    /** Con 6 sellos, el 7mo café es gratis. Tiene que coincidir con docs/config.js. */
    const val SELLOS_PARA_PREMIO = 6
    /** Días que dura el café de cumpleaños desde el día del cumple. Tiene que coincidir con docs/config.js. */
    const val DIAS_CUMPLE = 7L
}

/** Lo que se le sella a un cliente al cobrar: cafés sellados y si canjea su café gratis. */
data class SelloVenta(
    val cliente: Cliente,
    val sellos: Int,
    val canje: Boolean,
    val descuento: Double,
    /** Usa su café de cumpleaños. */
    val cumple: Boolean = false,
)

/**
 * Promo que se manda por notificación a los clientes que la aceptaron y se muestra en su pasaporte.
 * [imagen] es una foto JPEG achicada, guardada como "data:image/jpeg;base64,..." (vacía si no tiene).
 */
data class Promo(
    val id: String = "",
    val titulo: String,
    val texto: String,
    val imagen: String = "",
    val creada: Long = 0,
    val creadaPor: String = "",
    /** true cuando GitHub ya mandó la notificación. */
    val enviada: Boolean = false,
    val enviados: Int = 0,
    /** false si se quitó del pasaporte. */
    val activa: Boolean = true,
    /** true mientras es un borrador: no se manda ni se ve en el pasaporte. */
    val borrador: Boolean = false,
    /** Cuándo mandarla (milisegundos); 0 = lo antes posible. */
    val programadaPara: Long = 0,
)

data class Gasto(
    val id: String = "",
    val fecha: Long,
    val descripcion: String,
    val categoria: String,
    val monto: Double,
    val cargadoPor: String = "",
    /**
     * Compra de mercadería (leche, pan, mango...). Su costo ya entra en el costo de cada producto vendido,
     * así que el balance la muestra pero no la vuelve a restar. En ese caso [categoria] es el rubro.
     */
    val mercaderia: Boolean = false,
)

data class ResumenProducto(
    val nombre: String,
    val cantidad: Int,
    val ingresos: Double,
    val ganancia: Double,
)

object Categorias {
    val productos = listOf("Cafés", "Bebidas", "Comidas", "Dulces", "Otros")
    /** Categoría vieja de las compras de mercadería (antes de que existieran los rubros). */
    const val MERCADERIA = "Insumos"
    /** Gastos del local: estos sí se restan de la ganancia. */
    val gastos = listOf("Alquiler", "Servicios", "Sueldos", "Impuestos", "Otros")
    /** Rubros de mercadería que vienen de entrada; se pueden crear más desde Gastos. */
    val rubros = listOf("Café y leche", "Panadería", "Sándwich", "Licuados", "Descartables")
    val metodosPago = listOf("Efectivo", "Tarjeta", "Transferencia")
    /** Lo que consume el equipo (desayunos, meriendas): no es venta, se cuenta a costo. */
    const val CONSUMO = "Consumo del equipo"
    val metodosCobro = metodosPago + CONSUMO
    val unidades = listOf("unidades", "kg", "litros", "paquetes")
}

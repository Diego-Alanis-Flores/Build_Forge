package com.example.build_forge

import androidx.compose.animation.AnimatedContent
import androidx.annotation.DrawableRes
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------- PANTALLA 2: ELIGE TU VIDEOJUEGO (paso 1) ----------
@Composable
fun ColumnScope.PantallaVideojuegos(vm: BuildViewModel) {
    var busqueda by remember { mutableStateOf("") }

    Encabezado("Elige tu videojuego", "Escoge el juego del que quieres armar una build")
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(
        value = busqueda,
        onValueChange = { busqueda = it },
        placeholder = { Text("Buscar videojuego") },
        leadingIcon = { IconoLupa(Gris) },
        singleLine = true,
        shape = Esquinas,
        colors = colorCampo(),
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(16.dp))

    val lista = remember(vm.videojuegos, busqueda) { vm.videojuegos.filter { it.nombre.contains(busqueda, ignoreCase = true) } }
    if (lista.isEmpty()) Text("No encontré ese videojuego", color = Gris, modifier = Modifier.padding(top = 24.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
        itemsIndexed(lista) { indice, juego ->
            TarjetaJuego(juego.nombre, juego.armas.size, indice = indice, onClick = { vm.elegirJuego(juego) })
        }
    }
}

// ---------- PANTALLA 3: ELIGE TU ARMA (paso 2) ----------
@Composable
fun ColumnScope.PantallaArmas(vm: BuildViewModel) {
    val juego = vm.juego ?: return
    var busqueda by remember { mutableStateOf("") }
    var grupo by remember { mutableStateOf("Todas") }
    var tipo by remember { mutableStateOf("Todas") }

    // Hay muchas armas, así que se filtra en 3 pasos: buscador, grupo (Primaria, Escudo...) y tipo (Rifle, Katana...)
    // Todo esto se recalcula solo cuando cambia lo que usa (antes se rehacía en cada recomposición, con 598 armas)
    val grupos = remember(juego) { juego.armas.map { it.grupo }.filter { it.isNotEmpty() }.distinct() }
    val hayGrupos = remember(juego) { grupos.size > 1 && juego.armas.any { it.grupo != it.tipo } }   // en Dark Souls grupo = tipo
    val tipos = remember(juego, grupo) {
        juego.armas.filter { grupo == "Todas" || it.grupo == grupo }.map { it.tipo }.distinct()
    }

    Encabezado("Elige tu arma", juego.nombre)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = busqueda,
        onValueChange = { busqueda = it },
        placeholder = { Text("Buscar arma") },
        leadingIcon = { IconoLupa(Gris) },
        singleLine = true,
        shape = Esquinas,
        colors = colorCampo(),
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    if (hayGrupos) {
        FilaChips(listOf("Todas") + grupos, { grupo == it }, { it }) { grupo = it; tipo = "Todas" }
        Spacer(Modifier.height(4.dp))
    }
    FilaChips(listOf("Todas") + tipos, { tipo == it }, { it }) { tipo = it }
    Spacer(Modifier.height(8.dp))

    val lista = remember(juego, grupo, tipo, busqueda) {
        juego.armas.filter {
            (grupo == "Todas" || it.grupo == grupo) &&
                    (tipo == "Todas" || it.tipo == tipo) &&
                    it.nombre.contains(busqueda, ignoreCase = true)
        }
    }
    Text("${lista.size} de ${juego.armas.size} armas", color = Gris, fontSize = 12.sp)
    Spacer(Modifier.height(8.dp))
    if (lista.isEmpty()) Text("No encontré esa arma", color = Gris, modifier = Modifier.padding(top = 24.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
        itemsIndexed(lista) { indice, arma ->
            TarjetaItem(arma.nombre, arma.tipo, { vm.elegirArma(arma) }, indice) {
                if (arma.detalle.isNotEmpty()) {
                    // Datos del catálogo (maestría, requisitos o nivel máximo de mejora)
                    TextoGris(arma.detalle)
                } else {
                    // Juegos de ejemplo: mini barra de daño para comparar rápido
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Daño", color = Gris, fontSize = 12.sp, modifier = Modifier.width(44.dp))
                        BarraStat(arma.base.dano, alto = 6.dp, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    BotonVolver(vm)
}

// ---------- PANTALLA 4: CONOCE TU ARMA (paso 3) ----------
@Composable
fun ColumnScope.PantallaDetalle(vm: BuildViewModel) {
    val arma = vm.arma ?: return

    Encabezado("Conoce tu ${arma.nombre}", arma.tipo)
    Spacer(Modifier.height(16.dp))

    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        // Los juegos con API muestran las estadísticas reales que manda la API
        when {
            vm.esWarframe -> TarjetaApi(vm, vm.statsApi) { TablaStatsApi(it) }
            vm.esEldenRing -> TarjetaApi(vm, vm.statsElden) { TablaStatsElden(it) }
            vm.esDarkSouls -> TarjetaApi(vm, vm.statsSouls) { TablaStatsSouls(it) }
            else -> {
                // Los demás juegos: estadísticas de ejemplo de la app
                Tarjeta("Estadísticas") { TablaStats(arma.base) }
                Spacer(Modifier.height(12.dp))
                Text("Este videojuego no tiene API conectada.", color = Gris)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    BotonPrincipal("Configurar mejoras", enabled = !vm.tieneApi || vm.hayStats) { vm.irAConfigurar() }
    Spacer(Modifier.height(8.dp))
    BotonVolver(vm)
}

// Tarjeta de estadísticas de un juego con API: cargando, error con "Reintentar", o la tabla
@Composable
fun <T : StatsBase> TarjetaApi(vm: BuildViewModel, stats: T?, tabla: @Composable (T) -> Unit) {
    Tarjeta("Estadísticas") {
        if (vm.cargandoApi) CircularProgressIndicator()
        vm.errorApi?.let { ErrorApi(vm, it) }
        if (stats != null) {
            if (stats.desdeCache) AvisoDatosGuardados()
            tabla(stats)
            if (stats.descripcion.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(vm.descripcionEs ?: stats.descripcion, color = Gris)
            }
        }
    }
}

// Mensaje de error de la API con su botón para volver a intentar
@Composable
fun ErrorApi(vm: BuildViewModel, mensaje: String) {
    Text(mensaje, color = MaterialTheme.colorScheme.error)
    Spacer(Modifier.height(8.dp))
    Button(onClick = { vm.reintentarApi() }, shape = Esquinas) { Text("Reintentar") }
}

// ---------- PANTALLA 5: TU ARMA, MEJORADA ----------
// Cada juego tiene su propia lista de mejoras, pero todos usan el mismo esqueleto (PantallaBuildBase)
@Composable
fun ColumnScope.PantallaBuild(vm: BuildViewModel) {
    when {
        vm.esWarframe -> PantallaBuildWarframe(vm)
        vm.esEldenRing -> PantallaBuildElden(vm)
        vm.esDarkSouls -> PantallaBuildSouls(vm)
        else -> PantallaBuildNormal(vm)
    }
}

// Esqueleto de la pantalla: título, el contenido (o el cargando/error si "listo" es false),
// y los botones de abajo
@Composable
fun ColumnScope.PantallaBuildBase(
    vm: BuildViewModel,
    subtitulo: String,
    listo: Boolean = true,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val arma = vm.arma ?: return

    Encabezado("Tu ${arma.nombre}, mejorada", subtitulo)
    Spacer(Modifier.height(12.dp))

    if (listo) contenido() else EsperandoApi(vm)

    Spacer(Modifier.height(8.dp))
    BotonPrincipal(if (vm.editando) "Guardar cambios" else "Guardar build", enabled = listo) { vm.guardarBuild() }
    Spacer(Modifier.height(8.dp))
    BotonVolver(vm)
}

// Lista de mejoras con casilla y, al final, la tarjeta "Antes vs. ahora"
@Composable
fun <T> ColumnScope.ListaConTabla(
    items: List<T>,
    elegidos: List<T>,
    nombre: (T) -> String,
    resumen: (T) -> String,
    onClick: (T) -> Unit,
    bloqueo: (T) -> String? = { null },   // por qué no se puede elegir (null = sí se puede)
    banda: (T) -> Color? = { null },      // color de la franja lateral de cada mod
    stats: List<ResumenStat> = emptyList(), // resumen "antes → ahora" que siempre se ve
    tabla: @Composable ColumnScope.() -> Unit
) {
    // La lista ocupa todo el espacio; el botón "Stats" flota en la esquina de abajo a la derecha
    Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 56.dp),   // para que el botón no tape el último mod
            modifier = Modifier.fillMaxWidth().fillMaxHeight()
        ) {
            itemsIndexed(items) { indice, item ->
                TarjetaMejora(
                    nombre = nombre(item),
                    resumen = resumen(item),
                    puesta = item in elegidos,
                    onClick = { onClick(item) },
                    indice = indice,
                    motivoBloqueo = bloqueo(item),
                    banda = banda(item)
                )
            }
        }
        PanelResumen(stats, Modifier.align(Alignment.BottomEnd), tabla)
    }
}

// Todavía no llegan los datos de la API (o falló)
@Composable
fun ColumnScope.EsperandoApi(vm: BuildViewModel) {
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (vm.cargandoApi) CircularProgressIndicator()
        else ErrorApi(vm, vm.errorApi ?: "No hay estadísticas todavía")
    }
}

// Build de los juegos de ejemplo (sin API)
@Composable
fun ColumnScope.PantallaBuildNormal(vm: BuildViewModel) {
    val arma = vm.arma ?: return
    val resultado = vm.resultado ?: return

    PantallaBuildBase(vm, "Mejoras: ${vm.mejorasElegidas.size}/${vm.maxMejoras}") {
        ListaConTabla(arma.mejoras, vm.mejorasElegidas, { it.nombre }, { resumenCambio(it.cambio) }, vm::alternarMejora, stats = resumenNormal(arma.base, resultado)) {
            TablaStats(arma.base, resultado)
        }
    }
}

// Build de Warframe: los mods suben las estadísticas reales que llegaron de la API
@Composable
fun ColumnScope.PantallaBuildWarframe(vm: BuildViewModel) {
    val base = vm.statsApi
    val final = vm.resultadoApi

    var busqueda by remember { mutableStateOf("") }
    var dialogo by remember { mutableStateOf<ModWarframe?>(null) }   // mod al que se le está eligiendo el rango

    PantallaBuildBase(vm, "Mods: ${vm.modsElegidos.size}/${vm.maxMejoras} ranuras", final != null) {
        if (base != null && final != null) {
            // Ventana para elegir el rango del mod (o quitarlo)
            dialogo?.let { m ->
                DialogoRango(
                    mod = m,
                    puesto = vm.modsElegidos.firstOrNull { it == m },
                    onPoner = { rango -> vm.ponerMod(m, rango); dialogo = null },
                    onQuitar = { vm.quitarMod(m); dialogo = null },
                    onCerrar = { dialogo = null }
                )
            }
            // Las ranuras del arma, como en el juego: 2 filas de 4
            SlotsMejoras(
                total = vm.maxMejoras,
                slots = vm.modsElegidos.map { infoSlot(it) },
                onQuitar = { dialogo = vm.modsElegidos[it] },
                pista = "Toca una ranura para cambiar el rango o quitar el mod"
            )
            Spacer(Modifier.height(12.dp))
            // Son muchos mods, así que hay buscador
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                placeholder = { Text("Buscar mod") },
                leadingIcon = { IconoLupa(Gris) },
                singleLine = true,
                shape = Esquinas,
                colors = colorCampo(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            val disponibles = vm.modsDisponibles
            val mods = remember(disponibles, busqueda) { disponibles.filter { it.nombre.contains(busqueda, ignoreCase = true) } }
            ListaConTabla(
                mods, vm.modsElegidos, { it.nombre },
                { m -> resumenMod(vm.modsElegidos.firstOrNull { it == m } ?: m) },   // si ya está puesto, con su rango
                { m -> if (vm.motivoBloqueoMod(m) == null) dialogo = m },             // al tocar: pregunta el rango
                bloqueo = vm::motivoBloqueoMod,
                banda = { infoSlot(it).color },
                stats = resumenWarframe(base, final)
            ) {
                if (base.desdeCache) AvisoDatosGuardados()
                TablaStatsApi(base, final)
            }
        }
    }
}

// Build de Elden Ring: las mejoras suben (o bajan) el ataque real que llegó de la API
@Composable
fun ColumnScope.PantallaBuildElden(vm: BuildViewModel) {
    val base = vm.statsElden
    val final = vm.resultadoElden

    PantallaBuildBase(vm, "Mejoras: ${vm.modsEldenElegidos.size}/${vm.maxMejoras}", final != null) {
        if (base != null && final != null) {
            SlotsMejoras(
                total = vm.maxMejoras,
                slots = vm.modsEldenElegidos.map { infoSlot(it) },
                onQuitar = { vm.alternarModElden(vm.modsEldenElegidos[it]) }
            )
            Spacer(Modifier.height(12.dp))
            ListaConTabla(
                modsElden, vm.modsEldenElegidos, { it.nombre }, ::resumenModElden, vm::alternarModElden,
                bloqueo = vm::motivoBloqueoElden,
                banda = { infoSlot(it).color },
                stats = resumenDano(base.ataque, final.ataque)
            ) {
                if (base.desdeCache) AvisoDatosGuardados()
                TablaStatsElden(base, final)
            }
        }
    }
}

// Build de Dark Souls: eliges un camino de mejora y un nivel, y el daño cambia con datos reales
@Composable
fun ColumnScope.PantallaBuildSouls(vm: BuildViewModel) {
    val base = vm.statsSouls

    PantallaBuildBase(vm, "Elige un camino de mejora y un nivel", base != null) {
        if (base != null) ContenidoSouls(vm, base)
    }
}

// Color de cada camino de mejora (en las fichas, el deslizador y el nivel)
fun colorCaminoSouls(camino: String?): Color = when (camino) {
    "standard" -> Color(0xFFC9D1D9)
    "crystal" -> Color(0xFF7FD6F0)
    "raw" -> Color(0xFFC49A6C)
    "magic" -> Color(0xFF58A6FF)
    "enchanted" -> Color(0xFFB48EFF)
    "divine" -> Color(0xFFF0D264)
    "occult" -> Color(0xFF9D7BD8)
    "fire" -> Color(0xFFE5603A)
    "chaos" -> Color(0xFFD9472B)
    "lightning" -> Color(0xFFE3C541)
    else -> Gris
}

private fun colorDanoSouls(tipo: String): Color = when (tipo) {
    "Físico" -> Color(0xFFC9D1D9)
    "Mágico" -> ColorMulti
    "Rayo" -> ColorCritico
    "Fuego" -> ColorDano
    else -> Gris
}

// Fichas con color propio (cada camino de Dark Souls tiene el suyo)
@Composable
fun <T> FilaChipsColor(
    opciones: List<T>,
    seleccionada: (T) -> Boolean,
    etiqueta: (T) -> String,
    color: (T) -> Color,
    onClick: (T) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        opciones.forEach {
            val c = color(it)
            FilterChip(
                selected = seleccionada(it),
                onClick = { onClick(it) },
                label = { Text(etiqueta(it)) },
                colors = FilterChipDefaults.filterChipColors(
                    labelColor = c.copy(alpha = 0.8f),
                    selectedContainerColor = c.copy(alpha = 0.28f),
                    selectedLabelColor = c
                )
            )
        }
    }
}

// Barra de un tipo de daño: la parte llena es el daño actual y la rayita blanca marca el daño sin mejorar
@Composable
private fun BarraDanoSouls(ahora: Int, antes: Int, tope: Int, color: Color, modifier: Modifier) {
    val escala = tope * 1.1f
    val relleno by animateFloatAsState((ahora / escala).coerceIn(0f, 1f), tween(300), label = "barraDano")
    val marca = (antes / escala).coerceIn(0f, 1f)
    Box(modifier.height(10.dp).clip(RoundedCornerShape(50)).background(Borde)) {
        Box(Modifier.fillMaxWidth(relleno).fillMaxHeight().clip(RoundedCornerShape(50)).background(color))
        if (antes != ahora && antes > 0) {
            Box(Modifier.fillMaxWidth(marca).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.width(2.dp).fillMaxHeight().background(Color.White))
            }
        }
    }
}

// Tarjeta con el daño total en grande y una barra por cada tipo de daño
@Composable
private fun TarjetaDanoSouls(base: StatsSoulsApi, actual: NivelSouls?, tope: Int) {
    val ahora = actual?.dano ?: base.dano
    val totalAntes = base.dano.values.sum()
    val totalAhora = ahora.values.sum()
    val dif = totalAhora - totalAntes
    Tarjeta("Daño") {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$totalAhora", fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = if (dif > 0) Verde else Color.White)
            if (dif != 0) {
                Text(
                    "  ${if (dif > 0) "+" else ""}$dif",
                    color = if (dif > 0) Verde else Rojo, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 7.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Text("daño total", color = Gris, modifier = Modifier.padding(bottom = 7.dp))
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            base.dano.keys.forEach { tipo ->
                val antes = base.dano[tipo] ?: 0
                val ya = ahora[tipo] ?: 0
                if (tipo == "Físico" || antes > 0 || ya > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tipo, color = Gris, fontSize = 13.sp, modifier = Modifier.width(64.dp))
                        BarraDanoSouls(ya, antes, tope, colorDanoSouls(tipo), Modifier.weight(1f))
                        Text("$ya", fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(44.dp))
                    }
                }
            }
        }
    }
}

// Pastillas cortas tipo "Fue C" o "Des 14"
@Composable
private fun Pastillas(datos: List<Pair<String, String>>, vacio: String) {
    if (datos.isEmpty()) {
        TextoGris(vacio)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        datos.forEach { (nombre, valor) ->
            Text(
                "$nombre $valor", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Borde).padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun DatoChico(nombre: String, valor: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(nombre, color = Gris, fontSize = 11.sp)
        Text(valor, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ColumnScope.ContenidoSouls(vm: BuildViewModel, base: StatsSoulsApi) {
    val camino = vm.caminoSouls
    val niveles = camino?.let { base.mejoras[it] }.orEmpty()
    val actual = vm.resultadoSouls
    val colorCamino = if (camino == null) Azul else colorCaminoSouls(camino)
    // El daño más alto de cualquier tipo, en cualquier camino y nivel: sirve de escala para las barras
    val tope = remember(base) {
        maxOf(
            base.dano.values.maxOrNull() ?: 0,
            base.mejoras.values.maxOfOrNull { l -> l.maxOfOrNull { n -> n.dano.values.maxOrNull() ?: 0 } ?: 0 } ?: 0,
            1
        )
    }

    Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 56.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1) Camino y nivel de mejora
            Tarjeta("Camino de mejora") {
                if (base.mejoras.isEmpty()) {
                    TextoGris("Esta arma no se puede mejorar")
                } else {
                    // El null de la lista es la opción "Sin mejorar"
                    FilaChipsColor(
                        opciones = listOf<String?>(null) + base.mejoras.keys,
                        seleccionada = { camino == it },
                        etiqueta = { if (it == null) "Sin mejorar" else nombreCaminoSouls(it) },
                        color = { if (it == null) Azul else colorCaminoSouls(it) },
                        onClick = { vm.elegirCaminoSouls(it) }
                    )
                    if (camino != null && niveles.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("Nivel de mejora", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("+${vm.nivelSouls}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colorCamino)
                            Text(" / +${niveles.last().nivel}", color = Gris, modifier = Modifier.padding(bottom = 2.dp))
                        }
                        if (niveles.size > 1) {
                            val indice = niveles.indexOfFirst { it.nivel == vm.nivelSouls }.coerceAtLeast(0)
                            Slider(
                                value = indice.toFloat(),
                                onValueChange = { v -> niveles.getOrNull(v.roundToInt())?.let { vm.elegirNivelSouls(it.nivel) } },
                                valueRange = 0f..(niveles.size - 1).toFloat(),
                                steps = (niveles.size - 2).coerceAtLeast(0),
                                colors = SliderDefaults.colors(thumbColor = colorCamino, activeTrackColor = colorCamino)
                            )
                        }
                    }
                }
            }

            // 2) Daño con barras (se llena el espacio y se ve el cambio al mover el nivel)
            TarjetaDanoSouls(base, actual, tope)

            // 3) Escalado, requisitos y datos del arma
            Tarjeta("Atributos") {
                Text("Escalado", color = Gris, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Pastillas((actual?.escalado ?: base.escalado).map { it.key to it.value }, "Sin escalado")
                Spacer(Modifier.height(12.dp))
                Text("Requisitos", color = Gris, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Pastillas(base.requisitos.filter { it.value > 0 }.map { it.key to "${it.value}" }, "Ninguno")
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    DatoChico("Peso", "%.1f".format(base.peso), Modifier.weight(1f))
                    DatoChico("Durabilidad", "${base.durabilidad}", Modifier.weight(1f))
                    DatoChico("Estabilidad", "${base.estabilidad}", Modifier.weight(1f))
                    DatoChico("Crítico", "${base.critico}", Modifier.weight(1f))
                }
            }
        }
        PanelResumen(resumenDano(base.dano, actual?.dano), Modifier.align(Alignment.BottomEnd)) {
            if (base.desdeCache) AvisoDatosGuardados()
            TablaStatsSouls(base, actual)
        }
    }
}

// ---------- PANTALLA 6: MIS BUILDS ----------
@Composable
fun ColumnScope.PantallaMisBuilds(vm: BuildViewModel) {
    val builds = vm.buildsGuardadas
    var renombrando by remember { mutableStateOf<Int?>(null) }   // posición de la build a la que se le cambia el nombre
    var eliminando by remember { mutableStateOf<Int?>(null) }    // posición de la build que se va a eliminar

    Encabezado(
        "Mis builds",
        if (builds.isEmpty()) "Aún no tienes ninguna" else "${builds.size} guardadas · toca una para modificarla"
    )
    Spacer(Modifier.height(16.dp))

    renombrando?.let { i ->
        builds.getOrNull(i)?.let { b ->
            DialogoRenombrar(
                actual = b.nombre,
                onGuardar = { vm.renombrarBuild(i, it); renombrando = null },
                onCerrar = { renombrando = null }
            )
        }
    }
    eliminando?.let { i ->
        builds.getOrNull(i)?.let { b ->
            DialogoConfirmar(
                titulo = "Eliminar build",
                mensaje = "¿Eliminar \"${b.nombre}\"? No se puede deshacer.",
                confirmar = "Eliminar",
                peligro = true,
                onConfirmar = { vm.eliminarBuild(i); eliminando = null },
                onCerrar = { eliminando = null }
            )
        }
    }

    if (builds.isEmpty()) {
        // Pantalla vacía con mensaje bonito
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Todavía no tienes builds", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Arma una y va a aparecer aquí", color = Gris)
        }
        return
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
        itemsIndexed(builds) { indice, build ->
            val juegoNombre = vm.videojuegos.firstOrNull { build.arma in it.armas }?.nombre
            TarjetaItem(
                build.nombre, build.arma.tipo, { vm.editarBuild(indice) }, indice,
                etiqueta = juegoNombre, colorBarra = colorJuego(juegoNombre),
                lateral = {
                    MenuBuild(
                        onEditar = { vm.editarBuild(indice) },
                        onRenombrar = { renombrando = indice },
                        onDuplicar = { vm.duplicarBuild(indice) },
                        onEliminar = { eliminando = indice }
                    )
                }
            ) {
                val nombres = build.mejoras.map { it.nombre } +
                        build.mods.map { if (it.rangoMax > 0 && it.rango < it.rangoMax) "${it.nombre} R${it.rango}" else it.nombre } +
                        build.modsElden.map { it.nombre } +
                        listOfNotNull(build.soulsCamino?.let { "${nombreCaminoSouls(it)} +${build.soulsNivel}" })
                Spacer(Modifier.height(6.dp))
                Text("Mejoras: ${nombres.joinToString().ifEmpty { "ninguna" }}", fontSize = 13.sp)

                build.statsFinal?.let {
                    TextoGris("Daño %.1f  ·  Cadencia %.2f  ·  Crítico %.0f%%".format(it.dano, it.cadencia, it.critProb * 100))
                }
                build.statsEldenFinal?.let { e ->
                    TextoGris(e.ataque.filter { it.key != "Crítico" && it.value > 0 }.texto("  ·  "))
                }
                if (build.soulsDano.isNotEmpty()) {
                    TextoGris(build.soulsDano.filter { it.value > 0 }.texto("  ·  "))
                }
            }
        }
    }
}

// Botón de tres puntitos de cada build con sus opciones
@Composable
private fun MenuBuild(onEditar: () -> Unit, onRenombrar: () -> Unit, onDuplicar: () -> Unit, onEliminar: () -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { abierto = true },
            contentAlignment = Alignment.Center
        ) { IconoPuntos(Gris) }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(text = { Text("Modificar") }, onClick = { abierto = false; onEditar() })
            DropdownMenuItem(text = { Text("Cambiar nombre") }, onClick = { abierto = false; onRenombrar() })
            DropdownMenuItem(text = { Text("Duplicar") }, onClick = { abierto = false; onDuplicar() })
            DropdownMenuItem(text = { Text("Eliminar", color = Rojo) }, onClick = { abierto = false; onEliminar() })
        }
    }
}

// Ventana para escribir el nombre nuevo de una build
@Composable
fun DialogoRenombrar(actual: String, onGuardar: (String) -> Unit, onCerrar: () -> Unit) {
    var texto by remember { mutableStateOf(actual) }
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Panel,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text("Cambiar nombre", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = texto,
                onValueChange = { if (it.length <= 40) texto = it },
                singleLine = true,
                shape = Esquinas,
                colors = colorCampo(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = { TextButton(onClick = { onGuardar(texto) }, enabled = texto.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar", color = Gris) } }
    )
}

// Ventana de "¿seguro?" para lo que no se puede deshacer
@Composable
fun DialogoConfirmar(
    titulo: String,
    mensaje: String,
    confirmar: String,
    peligro: Boolean = false,
    onConfirmar: () -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Panel,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text(titulo, fontWeight = FontWeight.Bold) },
        text = { Text(mensaje) },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(confirmar, color = if (peligro) Rojo else Azul) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar", color = Gris) } }
    )
}

// ---------- PANTALLA 7: AJUSTES ----------
@Composable
fun ColumnScope.PantallaAjustes(vm: BuildViewModel) {
    val contexto = LocalContext.current
    var cambiandoClave by remember { mutableStateOf(false) }
    var confirmando by remember { mutableStateOf<String?>(null) }   // "cache" o "builds"
    LaunchedEffect(Unit) { vm.actualizarTamanoCache() }
    val version = remember {
        runCatching { contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName }.getOrNull() ?: "-"
    }
    val usuario = vm.usuarioActual ?: ""

    Encabezado("Ajustes", "Tu cuenta y la app")
    Spacer(Modifier.height(16.dp))

    if (cambiandoClave) DialogoCambiarClave(vm) { cambiandoClave = false }
    when (confirmando) {
        "cache" -> DialogoConfirmar(
            titulo = "Borrar datos guardados",
            mensaje = "Sin internet no vas a poder ver las armas que ya abriste hasta que las abras otra vez con conexión. Tus builds no se borran.",
            confirmar = "Borrar",
            peligro = true,
            onConfirmar = { vm.borrarCache(); confirmando = null },
            onCerrar = { confirmando = null }
        )
        "builds" -> DialogoConfirmar(
            titulo = "Borrar todas mis builds",
            mensaje = "Se van a eliminar las ${vm.buildsGuardadas.size} builds de $usuario. No se puede deshacer.",
            confirmar = "Borrar todo",
            peligro = true,
            onConfirmar = { vm.borrarTodasMisBuilds(); confirmando = null },
            onCerrar = { confirmando = null }
        )
    }

    Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Tarjeta("Cuenta") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(50)).background(Azul.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(usuario.take(1).uppercase(), color = Azul, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(usuario, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    TextoGris("${vm.buildsGuardadas.size} builds guardadas")
                }
            }
            Spacer(Modifier.height(12.dp))
            BotonSecundario("Cambiar contraseña") { cambiandoClave = true }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { vm.cerrarSesion() },
                shape = Esquinas,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rojo),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cerrar sesión") }
        }

        Tarjeta("Rendimiento") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Animaciones", fontWeight = FontWeight.SemiBold)
                    TextoGris("Desactívalas si tu celular va lento")
                }
                Switch(checked = Ajustes.animaciones, onCheckedChange = { vm.cambiarAnimaciones(it) })
            }
        }

        Tarjeta("Almacenamiento") {
            TextoGris("Datos de armas guardados para usar sin internet: ${formatoTamano(vm.tamanoCache)}")
            Spacer(Modifier.height(10.dp))
            BotonSecundario("Borrar datos guardados") { confirmando = "cache" }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { confirmando = "builds" },
                enabled = vm.buildsGuardadas.isNotEmpty(),
                shape = Esquinas,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rojo),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Borrar todas mis builds") }
        }

        Tarjeta("Acerca de") {
            Text("Build Forge · versión $version", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            TextoGris("Datos de armas: warframestat.us, eldenring.fanapis.com y ds-weapons-api.")
        }
    }
}

private fun formatoTamano(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
}

// Ventana para cambiar la contraseña (pide la actual y la nueva)
@Composable
private fun DialogoCambiarClave(vm: BuildViewModel, onCerrar: () -> Unit) {
    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Panel,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text("Cambiar contraseña", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = actual, onValueChange = { actual = it; error = null },
                    placeholder = { Text("Contraseña actual") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = Esquinas, colors = colorCampo(), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nueva, onValueChange = { nueva = it; error = null },
                    placeholder = { Text("Contraseña nueva") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = Esquinas, colors = colorCampo(), modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = Rojo, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !vm.verificando,
                onClick = { vm.cambiarContrasena(actual, nueva) { e -> if (e == null) onCerrar() else error = e } }
            ) { Text(if (vm.verificando) "Guardando…" else "Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar", color = Gris) } }
    )
}

// ---------- BARRA DE NAVEGACIÓN (Explorar, Mis builds y Ajustes) ----------
@Composable
fun BarraNavegacion(vm: BuildViewModel) {
    val enMisBuilds = vm.pantalla == Pantalla.MIS_BUILDS
    val enAjustes = vm.pantalla == Pantalla.AJUSTES

    NavigationBar(containerColor = Panel) {
        NavigationBarItem(
            selected = !enMisBuilds && !enAjustes,
            onClick = { vm.explorar() },
            icon = { IconoLupa(LocalContentColor.current) },
            label = { Text("Explorar") }
        )
        NavigationBarItem(
            selected = enMisBuilds,
            onClick = { vm.verMisBuilds() },
            icon = { IconoEstrella(LocalContentColor.current) },
            label = { Text("Mis builds") }
        )
        NavigationBarItem(
            selected = enAjustes,
            onClick = { vm.verAjustes() },
            icon = { IconoAjustes(LocalContentColor.current) },
            label = { Text("Ajustes") }
        )
    }
}

// Tres puntitos en vertical (menú de opciones)
@Composable
fun IconoPuntos(color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val r = 2.2.dp.toPx()
        for (i in 0..2) drawCircle(color, r, Offset(size.width / 2f, size.height * (0.2f + 0.3f * i)))
    }
}

// Engrane dibujado a mano: un círculo con ocho dientes
@Composable
fun IconoAjustes(color: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val grosor = 2.dp.toPx()
        val centro = Offset(size.width / 2f, size.height / 2f)
        val lado = size.minDimension
        drawCircle(color, radius = lado * 0.27f, center = centro, style = Stroke(width = grosor))
        drawCircle(color, radius = lado * 0.10f, center = centro)
        for (i in 0 until 8) {
            val angulo = (i * 45f) * (PI.toFloat() / 180f)
            val dx = cos(angulo)
            val dy = sin(angulo)
            drawLine(
                color = color,
                start = Offset(centro.x + dx * lado * 0.34f, centro.y + dy * lado * 0.34f),
                end = Offset(centro.x + dx * lado * 0.46f, centro.y + dy * lado * 0.46f),
                strokeWidth = grosor * 1.3f,
                cap = StrokeCap.Round
            )
        }
    }
}

// ---------- PIEZAS REUTILIZABLES ----------

// Lupa dibujada a mano (así no hace falta la librería de iconos)
@Composable
fun IconoLupa(color: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val grosor = 2.5.dp.toPx()
        drawCircle(
            color = color,
            radius = size.minDimension * 0.30f,
            center = Offset(size.width * 0.42f, size.height * 0.42f),
            style = Stroke(width = grosor)
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.64f, size.height * 0.64f),
            end = Offset(size.width * 0.88f, size.height * 0.88f),
            strokeWidth = grosor,
            cap = StrokeCap.Round
        )
    }
}

// Estrella de 5 puntas dibujada a mano
@Composable
fun IconoEstrella(color: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val grande = size.minDimension / 2 * 0.95f
        val chico = grande * 0.45f
        val estrella = Path()
        for (i in 0 until 10) {
            val radio = if (i % 2 == 0) grande else chico
            val angulo = -PI / 2 + i * PI / 5
            val x = size.width / 2 + (radio * cos(angulo)).toFloat()
            val y = size.height / 2 + (radio * sin(angulo)).toFloat()
            if (i == 0) estrella.moveTo(x, y) else estrella.lineTo(x, y)
        }
        estrella.close()
        drawPath(estrella, color)
    }
}

// Colores del buscador (borde azul al escribir)
@Composable
fun colorCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Azul,
    unfocusedBorderColor = Borde,
    focusedContainerColor = Panel,
    unfocusedContainerColor = Panel
)

// Imagen (portada) de cada videojuego. Los archivos están en res/drawable
fun imagenJuego(nombre: String): Int? = when (nombre) {
    "Warframe" -> R.drawable.juego_warframe
    "Elden Ring" -> R.drawable.juego_eldenring
    "Dark Souls" -> R.drawable.juego_darksouls
    else -> null
}

// Une las estadísticas que cambian en un texto: "+6 Daño   +10 Alcance   -5 Movilidad"
// ("sufijo" es el % de los mods de Warframe)
private fun unirCambios(vararg cambios: Pair<String, Number>, sufijo: String = ""): String =
    cambios.filter { it.second.toDouble() != 0.0 }.joinToString("   ") { (nombre, v) ->
        "${if (v.toDouble() > 0) "+" else ""}${v.toInt()}$sufijo $nombre"
    }

fun resumenCambio(c: Estadisticas) = unirCambios(
    "Daño" to c.dano, "Cadencia" to c.cadencia, "Alcance" to c.alcance,
    "Movilidad" to c.movilidad, "Control" to c.control
)

// "+165% Daño"
// Si el mod no cambia ninguna estadística que la app calcula, se muestra su efecto del catálogo
fun resumenMod(original: ModWarframe): String {
    val m = original.escalado()   // números al rango elegido
    val numeros = unirCambios(
        "Daño" to m.dano, "Cadencia" to m.cadencia, "Prob. crítico" to m.critProb,
        "Mult. crítico" to m.critMult, "Multidisparo" to m.multidisparo, "Cargador" to m.cargador,
        sufijo = "%"
    )
    val texto = numeros.ifEmpty { m.efecto }
    return if (m.rangoMax > 0) "$texto  ·  rango ${original.rango}/${m.rangoMax}" else texto
}

// "+60 Físico   +90 Fuego"
fun resumenModElden(m: ModElden) = unirCambios(
    "Físico" to m.fisico, "Mágico" to m.magico, "Fuego" to m.fuego,
    "Rayo" to m.rayo, "Sagrado" to m.sagrado
)

// Convierte un mapa en texto: "Fue C  Des D" (o "-" si está vacío)
fun Map<String, Any>.texto(separador: String = "  ") =
    if (isEmpty()) "-" else entries.joinToString(separador) { "${it.key} ${it.value}" }

// ---------- BOTONES ----------

@Composable
fun BotonPrincipal(texto: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) { Text(texto) }
}

@Composable
fun BotonSecundario(texto: String, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, shape = Esquinas, modifier = modifier) { Text(texto) }
}

@Composable
fun BotonVolver(vm: BuildViewModel) {
    BotonSecundario("Volver") { vm.volver() }
}

// Fila de chips con scroll horizontal (tipos de arma, caminos y niveles de Dark Souls)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> FilaChips(
    opciones: List<T>,
    seleccionada: (T) -> Boolean,
    etiqueta: (T) -> String,
    onClick: (T) -> Unit
) {
    val colores = FilterChipDefaults.filterChipColors(
        selectedContainerColor = Azul,
        selectedLabelColor = Color.White
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        opciones.forEach {
            FilterChip(
                selected = seleccionada(it),
                onClick = { onClick(it) },
                label = { Text(etiqueta(it)) },
                colors = colores
            )
        }
    }
}

// ---------- TARJETAS ----------

// Card con el estilo de la app (fondo y borde); las demás tarjetas se arman con esta
@Composable
private fun CardPanel(
    modifier: Modifier,
    fondo: Color = Panel,
    borde: Color = Borde,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = EsquinasCard,
        colors = CardDefaults.cardColors(containerColor = fondo),
        border = BorderStroke(1.dp, borde),
        modifier = modifier,
        content = content
    )
}

// Tarjeta simple con borde para agrupar cosas (con título opcional)
@Composable
fun Tarjeta(titulo: String? = null, content: @Composable ColumnScope.() -> Unit) {
    CardPanel(Modifier.fillMaxWidth().animateContentSize(tween(400))) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (titulo != null) {
                Text(titulo, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
            }
            content()
        }
    }
}

// Tarjeta de una mejora (o mod) con casilla: se ilumina en azul cuando está puesta
@Composable
fun TarjetaMejora(
    nombre: String,
    resumen: String,
    puesta: Boolean,
    onClick: () -> Unit,
    indice: Int = 0,
    motivoBloqueo: String? = null,  // si no es null, la tarjeta se apaga y muestra este aviso
    banda: Color? = null            // franja de color a la izquierda (según lo que sube el mod)
) {
    val bloqueada = motivoBloqueo != null
    // El fondo y el borde cambian poco a poco al marcar o desmarcar
    val fondo by animateColorAsState(if (puesta) Azul.copy(alpha = 0.12f) else Panel, tween(300), label = "fondoMejora")
    val borde by animateColorAsState(if (puesta) Azul else Borde, tween(300), label = "bordeMejora")
    CardPanel(
        Modifier.fillMaxWidth().aparece(indice)
            .graphicsLayer { alpha = if (bloqueada) 0.5f else 1f }
            .clickable(enabled = !bloqueada) { onClick() },
        fondo, borde
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(IntrinsicSize.Min).padding(end = 8.dp)
        ) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(banda ?: Color.Transparent))
            Spacer(Modifier.width(3.dp))
            Checkbox(checked = puesta, onCheckedChange = { onClick() }, enabled = !bloqueada)
            Column(Modifier.weight(1f)) {
                Text(nombre, fontWeight = FontWeight.SemiBold)
                Text(motivoBloqueo ?: resumen, color = if (bloqueada) Rojo else Gris, fontSize = 12.sp)
            }
        }
    }
}

// ---------- JUEGO DE CADA BUILD ----------

// Cada juego tiene su color (barra lateral y etiqueta de Mis builds)
fun colorJuego(nombre: String?): Color = when (nombre) {
    "Warframe", "Elden Ring", "Dark Souls" -> paletaDe(nombre).acento   // el mismo color que su tema
    else -> Gris
}

// Etiqueta redondeada con el nombre del juego
@Composable
fun ChipJuego(nombre: String, color: Color) {
    Text(
        nombre.uppercase(),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

// ---------- RESUMEN "ANTES VS. AHORA" SIEMPRE VISIBLE ----------

// Una estadística del resumen. "cambio": 1 sube, -1 baja, 0 igual
data class ResumenStat(val nombre: String, val antes: String, val ahora: String, val cambio: Int)

private fun statDe(nombre: String, antes: Double, ahora: Double, formato: String) =
    ResumenStat(nombre, formato.format(antes), formato.format(ahora), ahora.compareTo(antes))

fun resumenWarframe(b: StatsApi, f: StatsApi) = listOf(
    statDe("Daño", b.dano, f.dano, "%.0f"),
    statDe("Cadencia", b.cadencia, f.cadencia, "%.2f"),
    statDe("Crítico", b.critProb * 100, f.critProb * 100, "%.0f%%"),
    statDe("Mult. crít.", b.critMult, f.critMult, "%.1fx")
)

fun resumenNormal(b: Estadisticas, f: Estadisticas) = listOf(
    statDe("Daño", b.dano.toDouble(), f.dano.toDouble(), "%.0f"),
    statDe("Cadencia", b.cadencia.toDouble(), f.cadencia.toDouble(), "%.0f"),
    statDe("Alcance", b.alcance.toDouble(), f.alcance.toDouble(), "%.0f"),
    statDe("Movilidad", b.movilidad.toDouble(), f.movilidad.toDouble(), "%.0f"),
    statDe("Control", b.control.toDouble(), f.control.toDouble(), "%.0f")
)

// Elden Ring y Dark Souls: un renglón por cada tipo de daño que tiene el arma (máximo 4)
fun resumenDano(base: Map<String, Int>, actual: Map<String, Int>?) =
    base.filter { (tipo, antes) -> tipo != "Crítico" && (tipo == "Físico" || antes > 0 || (actual?.get(tipo) ?: 0) > 0) }
        .map { (tipo, antes) -> statDe(tipo, antes.toDouble(), (actual?.get(tipo) ?: antes).toDouble(), "%.0f") }
        .take(4)

// Cerrado es solo un botoncito "Stats ▲" en la esquina. Al tocarlo se abre una tarjeta con los números
// clave (el valor nuevo grande: verde si sube, rojo si baja) y la tabla completa. El ▼ la vuelve a cerrar.
@Composable
fun PanelResumen(stats: List<ResumenStat>, modifier: Modifier = Modifier, tabla: @Composable ColumnScope.() -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier.animateContentSize(tween(300))) {
        if (!abierto) {
            val forma = RoundedCornerShape(50)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(forma)
                    .background(Panel)
                    .border(1.dp, Azul, forma)
                    .clickable { abierto = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Stats", color = Azul, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(6.dp))
                Text("▲", color = Azul, fontSize = 11.sp)
            }
        } else {
            CardPanel(Modifier.fillMaxWidth(), borde = Azul) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { abierto = false }.padding(vertical = 4.dp)
                    ) {
                        Text("Antes vs. ahora", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("▼", color = Azul, fontSize = 14.sp)
                    }
                    if (stats.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            stats.forEach { st ->
                                val color = when (st.cambio) { 1 -> Verde; -1 -> Rojo; else -> Color.White }
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(st.nombre, color = Gris, fontSize = 10.sp, maxLines = 1)
                                    Text(st.ahora, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(
                                        if (st.cambio != 0) "antes ${st.antes}" else "sin cambio",
                                        color = Gris, fontSize = 10.sp, maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) { tabla() }
                }
            }
        }
    }
}

// ---------- ELEGIR EL RANGO DE UN MOD ----------

// Ventana que sale al tocar un mod: un deslizador de rango 0 al máximo y cómo queda el efecto.
// "puesto" no es null si el mod ya estaba en una ranura (entonces también se puede quitar).
@Composable
fun DialogoRango(
    mod: ModWarframe,
    puesto: ModWarframe?,
    onPoner: (Int) -> Unit,
    onQuitar: () -> Unit,
    onCerrar: () -> Unit
) {
    val max = mod.rangoMax.coerceAtLeast(0)
    var rango by remember { mutableStateOf((puesto?.rango ?: mod.rangoMax).coerceIn(0, max)) }
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Panel,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text(mod.nombre, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                if (max > 0) {
                    Text("Rango $rango de $max", fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = rango.toFloat(),
                        onValueChange = { rango = it.roundToInt() },
                        valueRange = 0f..max.toFloat(),
                        steps = (max - 1).coerceAtLeast(0)
                    )
                }
                Text(resumenMod(mod.copy(rango = rango)), color = Azul, fontWeight = FontWeight.SemiBold)
                if (mod.efecto.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    TextoGris(mod.efecto)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPoner(rango) }) { Text(if (puesto != null) "Guardar rango" else "Poner mod") }
        },
        dismissButton = {
            Row {
                if (puesto != null) TextButton(onClick = onQuitar) { Text("Quitar", color = Rojo) }
                TextButton(onClick = onCerrar) { Text("Cancelar", color = Gris) }
            }
        }
    )
}

// ---------- RANURAS DE MODS (como la pantalla de mods del juego) ----------

// Lo que se dibuja dentro de una ranura llena
data class SlotInfo(val nombre: String, val valor: String, val etiqueta: String, val color: Color)

private val ColorDano = Color(0xFFE5603A)
private val ColorCadencia = Color(0xFF3FB950)
private val ColorCritico = Color(0xFFE3B341)
private val ColorMulti = Color(0xFF58A6FF)
private val ColorCargador = Color(0xFFA371F7)

// Toma la estadística principal del mod: su color, su número grande y su etiqueta
fun infoSlot(m: ModWarframe): SlotInfo {
    val e = m.escalado()   // números ajustados al rango elegido
    val principal = listOf(
        Triple(e.dano, "Daño", ColorDano),
        Triple(e.critProb, "Prob. crít.", ColorCritico),
        Triple(e.critMult, "Mult. crít.", ColorCritico),
        Triple(e.multidisparo, "Multidisp.", ColorMulti),
        Triple(e.cadencia, "Cadencia", ColorCadencia),
        Triple(e.cargador, "Cargador", ColorCargador)
    ).firstOrNull { it.first != 0.0 }
    val rango = if (m.rangoMax > 0 && m.rango < m.rangoMax) " · R${m.rango}" else ""
    return if (principal != null)
        SlotInfo(m.nombre, "${if (principal.first > 0) "+" else ""}${principal.first.toInt()}%", principal.second + rango, principal.third)
    else SlotInfo(m.nombre, "", m.efecto.take(24), Gris)   // mod que la app no calcula
}

fun infoSlot(m: ModElden): SlotInfo {
    val principal = listOf(
        Triple(m.fisico, "Físico", Gris),
        Triple(m.magico, "Mágico", ColorMulti),
        Triple(m.fuego, "Fuego", ColorDano),
        Triple(m.rayo, "Rayo", ColorCritico),
        Triple(m.sagrado, "Sagrado", Color(0xFFF0E6B8))
    ).filter { it.first != 0 }.maxByOrNull { kotlin.math.abs(it.first) }
    return if (principal != null)
        SlotInfo(m.nombre, "${if (principal.first > 0) "+" else ""}${principal.first}", principal.second, principal.third)
    else SlotInfo(m.nombre, "", "", Gris)
}

// Una ranura: vacía (con "+") o con el mod puesto. Al tocarla se quita el mod.
@Composable
private fun RanuraMod(slot: SlotInfo?, modifier: Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(14.dp)
    val color by animateColorAsState(slot?.color ?: Borde, tween(300), label = "colorRanura")
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(forma)
            .background(Brush.verticalGradient(listOf(if (slot != null) color.copy(alpha = 0.30f) else Panel, Panel)))
            .border(if (slot != null) 1.5.dp else 1.dp, color, forma)
            .clickable(enabled = slot != null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (slot == null) {
            Text("+", color = Borde, fontSize = 28.sp, fontWeight = FontWeight.Light)
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (slot.valor.isNotEmpty())
                        Text(slot.valor, color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(slot.etiqueta, color = Gris, fontSize = 9.sp, textAlign = TextAlign.Center,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 11.sp)
                }
                Text(slot.nombre, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 12.sp)
            }
        }
    }
}

// Cuadrícula de ranuras (4 por fila). Las que no tienen mod salen vacías.
@Composable
fun SlotsMejoras(
    total: Int,
    slots: List<SlotInfo>,
    onQuitar: (Int) -> Unit,
    columnas: Int = 4,
    pista: String = "Toca una ranura para quitar la mejora"
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (0 until total).chunked(columnas).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { i -> RanuraMod(slots.getOrNull(i), Modifier.weight(1f)) { onQuitar(i) } }
                repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (slots.isNotEmpty()) Text(pista, color = Gris, fontSize = 11.sp)
    }
}

// Guarda las portadas ya cargadas (máximo 16 MB) para no volver a decodificarlas
private val cacheImagenes = object : LruCache<Int, ImageBitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height * 4
}

// Carga una imagen de res/drawable en segundo plano y a un tamaño que no pase del ancho de la pantalla.
// (Una portada grande decodificada completa puede ocupar decenas de MB: en celulares de 4 GB eso se siente lento.)
@Composable
private fun ImagenReducida(@DrawableRes id: Int, descripcion: String, modifier: Modifier) {
    val contexto = LocalContext.current
    val anchoPantalla = contexto.resources.displayMetrics.widthPixels
    val imagen by produceState<ImageBitmap?>(cacheImagenes.get(id), id) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                // 1) solo leer las medidas, 2) decodificar achicando por mitades sin quedar menor a la pantalla
                val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true; inScaled = false }
                BitmapFactory.decodeResource(contexto.resources, id, medidas)
                var mitades = 1
                while (medidas.outWidth / (mitades * 2) >= anchoPantalla) mitades *= 2
                val opciones = BitmapFactory.Options().apply { inSampleSize = mitades; inScaled = false }
                BitmapFactory.decodeResource(contexto.resources, id, opciones)?.asImageBitmap()
                    ?.also { cacheImagenes.put(id, it) }
            }
        }
    }
    val lista = imagen
    if (lista != null) {
        Image(bitmap = lista, contentDescription = descripcion, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(Panel))   // mientras carga
    }
}

// Tarjeta de un videojuego: portada arriba y nombre abajo
@Composable
fun TarjetaJuego(nombre: String, armas: Int, onClick: () -> Unit, indice: Int = 0) {
    val imagen = imagenJuego(nombre)
    CardPanel(Modifier.fillMaxWidth().aparece(indice).clickable { onClick() }) {
        if (imagen != null) {
            ImagenReducida(imagen, nombre, Modifier.fillMaxWidth().aspectRatio(2f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text(nombre, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("$armas armas", color = Gris)
            }
            Text("›", fontSize = 28.sp, color = Gris)
        }
    }
}

// Tarjeta de lista (armas y builds): franja azul a la izquierda, texto y flechita si se puede tocar
@Composable
fun TarjetaItem(
    titulo: String,
    detalle: String,
    onClick: (() -> Unit)? = null,
    indice: Int = 0,
    etiqueta: String? = null,       // por ejemplo el juego de la build
    colorBarra: Color = Azul,
    lateral: (@Composable () -> Unit)? = null,   // en vez de la flechita (por ejemplo el menú de opciones)
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    CardPanel(Modifier.fillMaxWidth().aparece(indice).clickable(enabled = onClick != null) { onClick?.invoke() }) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(colorBarra))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(16.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    if (etiqueta != null) {
                        ChipJuego(etiqueta, colorBarra)
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(titulo, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(detalle, color = Gris)
                    extra()
                }
                if (lateral != null) lateral()
                else if (onClick != null) Text("›", fontSize = 28.sp, color = Gris)
            }
        }
    }
}

// ---------- TABLAS DE ESTADÍSTICAS ----------

// Todas las estadísticas de un arma de la API.
// Si se pasa "final" (con mods puestos), las que suben se muestran "antes → ahora" en verde
@Composable
fun TablaStatsApi(base: StatsApi, final: StatsApi? = null) {
    val f = final ?: base
    FilaTexto("Tipo", base.tipo)
    FilaCambio("Daño total", base.dano, f.dano, "%.1f")
    FilaCambio("Cadencia de fuego", base.cadencia, f.cadencia, "%.2f")
    FilaCambio("Prob. de crítico", base.critProb * 100, f.critProb * 100, "%.0f%%")
    FilaCambio("Mult. de crítico", base.critMult, f.critMult, "%.1fx")
    FilaTexto("Precisión", "%.1f".format(base.precision))
    FilaCambio("Cargador", base.cargador, f.cargador)
    FilaCambio("Multidisparo", base.multidisparo, f.multidisparo, "%.1f")
    FilaTexto("Rango de maestría", "${base.maestria}")
}

// Estadísticas de un arma de Elden Ring. Si se pasa "final" (con mejoras puestas),
// las que cambian se muestran "antes → ahora" (verde si suben, rojo si bajan)
@Composable
fun TablaStatsElden(base: StatsEldenApi, final: StatsEldenApi? = null) {
    FilaTexto("Categoría", base.categoria)
    FilasDano("Ataque", base.ataque, final?.ataque)
    // Los escudos tienen defensa (guardia); las armas no la necesitan
    if (base.categoria.contains("shield", ignoreCase = true) && base.defensa.isNotEmpty()) {
        FilaTexto("Defensa", base.defensa.filter { it.value > 0 }.texto())
    }
    FilaTexto("Escalado", base.escalado.texto())
    FilaTexto("Requisitos", base.requisitos.texto())
    FilaTexto("Peso", "%.1f".format(base.peso))
}

// Estadísticas de un arma de Dark Souls. Si se pasa "actual" (camino y nivel elegidos),
// el daño y el escalado se muestran "antes → ahora" (verde si sube, rojo si baja)
@Composable
fun TablaStatsSouls(base: StatsSoulsApi, actual: NivelSouls? = null) {
    FilaTexto("Tipo", base.tipo.replaceFirstChar { it.uppercase() })
    FilasDano("Daño", base.dano, actual?.dano)
    FilaTexto("Escalado", (actual?.escalado ?: base.escalado).texto())
    FilaTexto("Requisitos", base.requisitos.texto())
    FilaTexto("Peso", "%.1f".format(base.peso))
    FilaTexto("Durabilidad", "${base.durabilidad}")
    FilaTexto("Estabilidad", "${base.estabilidad}")
    FilaTexto("Crítico", "${base.critico}")
}

// Una fila por cada tipo de daño que el arma tiene (el físico siempre)
@Composable
fun FilasDano(prefijo: String, base: Map<String, Int>, actual: Map<String, Int>?) {
    for ((tipo, antes) in base) {
        val ahora = actual?.get(tipo) ?: antes
        if (tipo == "Físico" || antes > 0 || ahora > 0) FilaCambio("$prefijo $tipo", antes, ahora)
    }
}

// Fila "antes → ahora" (verde si sube, rojo si baja). Si no cambió solo muestra el valor.
// "formato" dice cómo escribir el número, por ejemplo "%.1f"
@Composable
fun FilaCambio(nombre: String, antes: Double, ahora: Double, formato: String = "%.0f") {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(nombre)
        AnimatedContent(
            targetState = ahora,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "valor"
        ) { valor ->
            Text(
                if (valor == antes) formato.format(antes) else "${formato.format(antes)} → ${formato.format(valor)}",
                fontWeight = FontWeight.SemiBold,
                color = when {
                    valor > antes -> Verde
                    valor < antes -> Rojo
                    else -> Color.Unspecified
                }
            )
        }
    }
}

// Lo mismo con números enteros
@Composable
fun FilaCambio(nombre: String, antes: Int, ahora: Int) {
    FilaCambio(nombre, antes.toDouble(), ahora.toDouble())
}

// Fila sencilla con texto: nombre a la izquierda y valor a la derecha
@Composable
fun FilaTexto(nombre: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(nombre)
        Text(valor, fontWeight = FontWeight.SemiBold)
    }
}

// Estadísticas de ejemplo (0 a 100) con barras
@Composable
fun TablaStats(base: Estadisticas, final: Estadisticas? = null) {
    FilaStat("Daño", base.dano, final?.dano)
    FilaStat("Cadencia", base.cadencia, final?.cadencia)
    FilaStat("Alcance", base.alcance, final?.alcance)
    FilaStat("Movilidad", base.movilidad, final?.movilidad)
    FilaStat("Control", base.control, final?.control)
}

@Composable
fun FilaStat(nombre: String, antes: Int, ahora: Int? = null) {
    val diferencia = if (ahora == null) 0 else ahora - antes

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(nombre)
            if (ahora == null) {
                Text("$antes", fontWeight = FontWeight.SemiBold)
            } else {
                Text(
                    "$antes → $ahora (${"%+d".format(diferencia)})",
                    fontWeight = FontWeight.SemiBold,
                    // Verde si sube, rojo si baja, gris si no cambia
                    color = when {
                        diferencia > 0 -> Verde
                        diferencia < 0 -> Rojo
                        else -> Gris
                    }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        BarraStat(
            ahora ?: antes,
            color = when {
                diferencia > 0 -> Verde
                diferencia < 0 -> Rojo
                else -> Azul
            }
        )
    }
}

// Barra de una estadística (0 a 100)
@Composable
fun BarraStat(
    valor: Int,
    modifier: Modifier = Modifier,
    color: Color = Azul,
    alto: Dp = 8.dp
) {
    // Empieza vacía y se llena; cuando el valor cambia, crece o se encoge suave
    var listo by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { listo = true }
    val relleno by animateFloatAsState(
        targetValue = if (listo) valor.coerceIn(0, 100) / 100f else 0f,
        animationSpec = tween(700),
        label = "barra"
    )
    val colorAnimado by animateColorAsState(color, tween(400), label = "colorBarra")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .clip(RoundedCornerShape(50))
            .background(Borde)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(relleno)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(colorAnimado)
        )
    }
}

// ---------- TEXTOS Y AVISOS ----------

// Título de cada pantalla: título grande y subtítulo
@Composable
fun Encabezado(titulo: String, subtitulo: String? = null) {
    Text(titulo, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
    if (subtitulo != null) Text(subtitulo, color = Gris)
}

// Texto chico y gris (datos de cada build en "Mis builds")
@Composable
fun TextoGris(texto: String) {
    Text(texto, color = Gris, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
}

// Aviso que sale cuando no hay internet y se muestran los últimos datos guardados de la API
@Composable
fun AvisoDatosGuardados() {
    Text(
        "Sin conexión: mostrando los últimos datos guardados",
        color = Color(0xFFD29922),
        fontSize = 12.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

// ---------- ANIMACIONES ----------

// Ajuste global: las animaciones de entrada se pueden apagar desde Ajustes (útil en celulares lentos)
object Ajustes {
    var animaciones by mutableStateOf(true)
}

// Hace que un elemento aparezca subiendo y desvaneciéndose.
// Solo los primeros 7 de una lista se animan (uno tras otro). Los demás, al hacer scroll, salen directo:
// así no se crean cientos de animaciones al deslizar la lista de 598 armas.
@Composable
fun Modifier.aparece(indice: Int = 0): Modifier {
    if (indice > 6 || !Ajustes.animaciones) return this
    var listo by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (indice in 1..6) delay(indice * 70L)
        listo = true
    }
    val avance by animateFloatAsState(
        targetValue = if (listo) 1f else 0f,
        animationSpec = tween(450),
        label = "aparece"
    )
    return this.graphicsLayer {
        alpha = avance
        translationY = (1f - avance) * 40f
    }
}

// Valor de 0 a 1 que sube lentamente al abrir una pantalla (para la entrada de las pantallas de login)
@Composable
fun rememberEntrada(): Float {
    var listo by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { listo = true }
    val avance by animateFloatAsState(
        targetValue = if (listo) 1f else 0f,
        animationSpec = tween(700),
        label = "entrada"
    )
    return avance
}
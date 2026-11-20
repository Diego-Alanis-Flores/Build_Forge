package com.example.build_forge

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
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

    val lista = vm.videojuegos.filter { it.nombre.contains(busqueda, ignoreCase = true) }
    if (lista.isEmpty()) {
        Text("No encontré ese videojuego", color = Gris, modifier = Modifier.padding(top = 24.dp))
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
        itemsIndexed(lista) { indice, juego ->
            TarjetaJuego(
                nombre = juego.nombre,
                armas = juego.armas.size,
                indice = indice,
                onClick = { vm.elegirJuego(juego) }
            )
        }
    }
}

// ---------- PANTALLA 3: ELIGE TU ARMA (paso 2) ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnScope.PantallaArmas(vm: BuildViewModel) {
    val juego = vm.juego ?: return
    var filtro by remember { mutableStateOf("Todas") }

    Encabezado("Elige tu arma", juego.nombre)
    Spacer(Modifier.height(16.dp))

    // Filtro por tipo (Asalto, Pistola, etc.)
    val tipos = listOf("Todas") + juego.armas.map { it.tipo }.distinct()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        tipos.forEach { tipo ->
            FilterChip(
                selected = filtro == tipo,
                onClick = { filtro = tipo },
                label = { Text(tipo) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Azul,
                    selectedLabelColor = Color.White
                )
            )
        }
    }
    Spacer(Modifier.height(16.dp))

    val lista = if (filtro == "Todas") juego.armas else juego.armas.filter { it.tipo == filtro }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
        itemsIndexed(lista) { indice, arma ->
            TarjetaItem(
                titulo = arma.nombre,
                detalle = arma.tipo,
                indice = indice,
                onClick = { vm.elegirArma(arma) }
            ) {
                // Mini barra de daño para comparar rápido
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Daño", color = Gris, fontSize = 12.sp, modifier = Modifier.width(44.dp))
                    BarraStat(arma.base.dano, alto = 6.dp, modifier = Modifier.weight(1f))
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// ---------- PANTALLA 4: CONOCE TU ARMA (paso 3) ----------
@Composable
fun ColumnScope.PantallaDetalle(vm: BuildViewModel) {
    val arma = vm.arma ?: return

    Encabezado("Conoce tu ${arma.nombre}", arma.tipo)
    Spacer(Modifier.height(16.dp))

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
    ) {
        if (vm.juego?.nombre == "Warframe") {
            // Warframe: solo las estadísticas reales que manda la API
            Tarjeta {
                Text("Estadísticas", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))

                if (vm.cargandoApi) {
                    CircularProgressIndicator()
                }

                val error = vm.errorApi
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.reintentarApi() }, shape = Esquinas) { Text("Reintentar") }
                }

                val s = vm.statsApi
                if (s != null) {
                    if (s.desdeCache) AvisoDatosGuardados()
                    TablaStatsApi(s)
                    if (s.descripcion.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.descripcion, color = Gris)
                    }
                }
            }
        } else if (vm.esEldenRing) {
            // Elden Ring: estadísticas reales que manda la API
            Tarjeta {
                Text("Estadísticas", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))

                if (vm.cargandoApi) {
                    CircularProgressIndicator()
                }

                val error = vm.errorApi
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.reintentarApi() }, shape = Esquinas) { Text("Reintentar") }
                }

                val s = vm.statsElden
                if (s != null) {
                    if (s.desdeCache) AvisoDatosGuardados()
                    TablaStatsElden(s)
                    if (s.descripcion.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.descripcion, color = Gris)
                    }
                }
            }
        } else if (vm.esDarkSouls) {
            // Dark Souls: estadísticas reales que manda la API
            Tarjeta {
                Text("Estadísticas", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))

                if (vm.cargandoApi) {
                    CircularProgressIndicator()
                }

                val error = vm.errorApi
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.reintentarApi() }, shape = Esquinas) { Text("Reintentar") }
                }

                val s = vm.statsSouls
                if (s != null) {
                    if (s.desdeCache) AvisoDatosGuardados()
                    TablaStatsSouls(s)
                    if (s.descripcion.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.descripcion, color = Gris)
                    }
                }
            }
        } else {
            // Los demás juegos: estadísticas de ejemplo de la app
            Tarjeta {
                Text("Estadísticas", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                TablaStats(arma.base)
            }
            Spacer(Modifier.height(12.dp))
            Text("Este videojuego no tiene API conectada.", color = Gris)
        }
    }

    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { vm.irAConfigurar() },
        enabled = when {
            vm.esWarframe -> vm.statsApi != null
            vm.esEldenRing -> vm.statsElden != null
            vm.esDarkSouls -> vm.statsSouls != null
            else -> true
        },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) { Text("Configurar mejoras") }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// ---------- PANTALLA 5: TU ARMA, MEJORADA ----------
@Composable
fun ColumnScope.PantallaBuild(vm: BuildViewModel) {
    // Warframe usa las estadísticas reales de la API y sus propios mods
    if (vm.esWarframe) {
        PantallaBuildWarframe(vm)
        return
    }

    // Elden Ring usa las estadísticas reales de su API y sus propias mejoras
    if (vm.esEldenRing) {
        PantallaBuildElden(vm)
        return
    }

    // Dark Souls usa las estadísticas reales de su API y sus caminos de mejora
    if (vm.esDarkSouls) {
        PantallaBuildSouls(vm)
        return
    }

    val arma = vm.arma ?: return
    val resultado = vm.resultado ?: return

    Encabezado("Tu ${arma.nombre}, mejorada", "Mejoras: ${vm.mejorasElegidas.size}/${vm.maxMejoras}")
    Spacer(Modifier.height(12.dp))

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
        itemsIndexed(arma.mejoras) { indice, mejora ->
            TarjetaMejora(
                indice = indice,
                nombre = mejora.nombre,
                resumen = resumenCambio(mejora.cambio),
                puesta = mejora in vm.mejorasElegidas,
                onClick = { vm.alternarMejora(mejora) }
            )
        }
        item {
            Spacer(Modifier.height(8.dp))
            Tarjeta {
                Text("Antes vs. ahora", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                TablaStats(arma.base, resultado)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { vm.guardarBuild() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) { Text(if (vm.editando) "Guardar cambios" else "Guardar build") }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// Build de Warframe: los mods suben las estadísticas reales que llegaron de la API
@Composable
fun ColumnScope.PantallaBuildWarframe(vm: BuildViewModel) {
    val arma = vm.arma ?: return
    val base = vm.statsApi
    val final = vm.resultadoApi

    Encabezado("Tu ${arma.nombre}, mejorada", "Mods: ${vm.modsElegidos.size}/${vm.maxMejoras}")
    Spacer(Modifier.height(12.dp))

    if (base == null || final == null) {
        // Todavía no llegan los datos de la API (o falló)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (vm.cargandoApi) {
                CircularProgressIndicator()
            } else {
                Text(vm.errorApi ?: "No hay estadísticas todavía", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.reintentarApi() }, shape = Esquinas) { Text("Reintentar") }
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            itemsIndexed(modsWarframe) { indice, mod ->
                TarjetaMejora(
                    indice = indice,
                    nombre = mod.nombre,
                    resumen = resumenMod(mod),
                    puesta = mod in vm.modsElegidos,
                    onClick = { vm.alternarMod(mod) }
                )
            }
            item {
                Spacer(Modifier.height(8.dp))
                Tarjeta {
                    Text("Antes vs. ahora", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    if (base.desdeCache) AvisoDatosGuardados()
                    TablaStatsApi(base, final)
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { vm.guardarBuild() },
        enabled = final != null,
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) { Text(if (vm.editando) "Guardar cambios" else "Guardar build") }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// Build de Elden Ring: las mejoras suben (o bajan) el ataque real que llegó de la API
@Composable
fun ColumnScope.PantallaBuildElden(vm: BuildViewModel) {
    val arma = vm.arma ?: return
    val base = vm.statsElden
    val final = vm.resultadoElden

    Encabezado("Tu ${arma.nombre}, mejorada", "Mejoras: ${vm.modsEldenElegidos.size}/${vm.maxMejoras}")
    Spacer(Modifier.height(12.dp))

    if (base == null || final == null) {
        // Todavía no llegan los datos de la API (o falló)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (vm.cargandoApi) {
                CircularProgressIndicator()
            } else {
                Text(vm.errorApi ?: "No hay estadísticas todavía", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.reintentarApi() }, shape = Esquinas) { Text("Reintentar") }
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            itemsIndexed(modsElden) { indice, mod ->
                TarjetaMejora(
                    indice = indice,
                    nombre = mod.nombre,
                    resumen = resumenModElden(mod),
                    puesta = mod in vm.modsEldenElegidos,
                    onClick = { vm.alternarModElden(mod) }
                )
            }
            item {
                Spacer(Modifier.height(8.dp))
                Tarjeta {
                    Text("Antes vs. ahora", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    if (base.desdeCache) AvisoDatosGuardados()
                    TablaStatsElden(base, final)
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { vm.guardarBuild() },
        enabled = final != null,
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) { Text(if (vm.editando) "Guardar cambios" else "Guardar build") }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// Build de Dark Souls: eliges un camino de mejora y un nivel, y el daño cambia con datos reales
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnScope.PantallaBuildSouls(vm: BuildViewModel) {
    val arma = vm.arma ?: return
    val base = vm.statsSouls

    Encabezado("Tu ${arma.nombre}, mejorada", "Elige un camino de mejora y un nivel")
    Spacer(Modifier.height(12.dp))

    if (base == null) {
        // Todavía no llegan los datos de la API (o falló)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (vm.cargandoApi) {
                CircularProgressIndicator()
            } else {
                Text(vm.errorApi ?: "No hay estadísticas todavía", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.reintentarApi() }, shape = Esquinas) { Text("Reintentar") }
            }
        }
    } else {
        val camino = vm.caminoSouls
        val niveles = if (camino != null) base.mejoras[camino].orEmpty() else emptyList()
        val colores = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Azul,
            selectedLabelColor = Color.White
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Camino de mejora", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = camino == null,
                    onClick = { vm.elegirCaminoSouls(null) },
                    label = { Text("Sin mejorar") },
                    colors = colores
                )
                base.mejoras.keys.forEach { c ->
                    FilterChip(
                        selected = camino == c,
                        onClick = { vm.elegirCaminoSouls(c) },
                        label = { Text(nombreCaminoSouls(c)) },
                        colors = colores
                    )
                }
            }

            if (camino != null) {
                Spacer(Modifier.height(16.dp))
                Text("Nivel", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    niveles.forEach { n ->
                        FilterChip(
                            selected = vm.nivelSouls == n.nivel,
                            onClick = { vm.elegirNivelSouls(n.nivel) },
                            label = { Text("+${n.nivel}") },
                            colors = colores
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Tarjeta {
                Text("Antes vs. ahora", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                if (base.desdeCache) AvisoDatosGuardados()
                TablaStatsSouls(base, vm.resultadoSouls)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { vm.guardarBuild() },
        enabled = base != null,
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) { Text(if (vm.editando) "Guardar cambios" else "Guardar build") }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// ---------- PANTALLA 6: MIS BUILDS ----------
@Composable
fun ColumnScope.PantallaMisBuilds(vm: BuildViewModel) {
    Encabezado(
        "Mis builds",
        if (vm.buildsGuardadas.isEmpty()) "Aún no tienes ninguna"
        else "${vm.buildsGuardadas.size} guardadas · toca una para modificarla"
    )
    Spacer(Modifier.height(16.dp))

    if (vm.buildsGuardadas.isEmpty()) {
        // Pantalla vacía con mensaje bonito
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Todavía no tienes builds", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Arma una y va a aparecer aquí", color = Gris)
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
            itemsIndexed(vm.buildsGuardadas) { indice, build ->
                TarjetaItem(
                    titulo = build.nombre,
                    detalle = build.arma.tipo,
                    indice = indice,
                    onClick = { vm.editarBuild(indice) }
                ) {
                    Spacer(Modifier.height(6.dp))
                    val nombres = build.mejoras.map { it.nombre } +
                            build.mods.map { it.nombre } +
                            build.modsElden.map { it.nombre } +
                            (build.soulsCamino?.let { listOf("${nombreCaminoSouls(it)} +${build.soulsNivel}") }
                                ?: emptyList())
                    val texto = if (nombres.isEmpty()) "ninguna" else nombres.joinToString()
                    Text("Mejoras: $texto", fontSize = 13.sp)
                    val f = build.statsFinal
                    if (f != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Daño %.1f  ·  Cadencia %.2f  ·  Crítico %.0f%%".format(f.dano, f.cadencia, f.critProb * 100),
                            color = Gris,
                            fontSize = 12.sp
                        )
                    }
                    val e = build.statsEldenFinal
                    if (e != null) {
                        Spacer(Modifier.height(4.dp))
                        val ataque = e.ataque.filter { it.key != "Crítico" && it.value > 0 }
                            .entries.joinToString("  ·  ") { "${it.key} ${it.value}" }
                        Text(ataque, color = Gris, fontSize = 12.sp)
                    }
                    if (build.soulsDano.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        val dano = build.soulsDano.filter { it.value > 0 }
                            .entries.joinToString("  ·  ") { "${it.key} ${it.value}" }
                        Text(dano, color = Gris, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ---------- BARRA DE NAVEGACIÓN (Explorar y Mis builds) ----------
@Composable
fun BarraNavegacion(vm: BuildViewModel) {
    val enMisBuilds = vm.pantalla == Pantalla.MIS_BUILDS

    NavigationBar(containerColor = Panel) {
        NavigationBarItem(
            selected = !enMisBuilds,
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
        val cx = size.width / 2
        val cy = size.height / 2
        val grande = size.minDimension / 2 * 0.95f
        val chico = grande * 0.45f
        val estrella = Path()
        for (i in 0 until 10) {
            val radio = if (i % 2 == 0) grande else chico
            val angulo = -PI / 2 + i * PI / 5
            val x = cx + (radio * cos(angulo)).toFloat()
            val y = cy + (radio * sin(angulo)).toFloat()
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

// Convierte los cambios de una mejora en texto: "+6 Daño  +10 Alcance  -5 Movilidad"
fun resumenCambio(c: Estadisticas): String {
    val partes = mutableListOf<String>()
    fun agregar(nombre: String, v: Int) {
        if (v != 0) partes.add("${if (v > 0) "+" else ""}$v $nombre")
    }
    agregar("Daño", c.dano)
    agregar("Cadencia", c.cadencia)
    agregar("Alcance", c.alcance)
    agregar("Movilidad", c.movilidad)
    agregar("Control", c.control)
    return partes.joinToString("   ")
}

// Convierte un mod de Warframe en texto: "+165% Daño"
fun resumenMod(m: ModWarframe): String {
    val partes = mutableListOf<String>()
    fun agregar(nombre: String, v: Double) {
        if (v != 0.0) partes.add("${if (v > 0) "+" else ""}${v.toInt()}% $nombre")
    }
    agregar("Daño", m.dano)
    agregar("Cadencia", m.cadencia)
    agregar("Prob. crítico", m.critProb)
    agregar("Mult. crítico", m.critMult)
    agregar("Multidisparo", m.multidisparo)
    agregar("Cargador", m.cargador)
    return partes.joinToString("   ")
}

// Convierte una mejora de Elden Ring en texto: "+60 Físico   +90 Fuego"
fun resumenModElden(m: ModElden): String {
    val partes = mutableListOf<String>()
    fun agregar(nombre: String, v: Int) {
        if (v != 0) partes.add("${if (v > 0) "+" else ""}$v $nombre")
    }
    agregar("Físico", m.fisico)
    agregar("Mágico", m.magico)
    agregar("Fuego", m.fuego)
    agregar("Rayo", m.rayo)
    agregar("Sagrado", m.sagrado)
    return partes.joinToString("   ")
}

// Tarjeta de una mejora (o mod) con casilla: se ilumina en azul cuando está puesta
@Composable
fun TarjetaMejora(
    nombre: String,
    resumen: String,
    puesta: Boolean,
    onClick: () -> Unit,
    indice: Int = 0
) {
    // El fondo y el borde cambian poco a poco al marcar o desmarcar
    val fondo by animateColorAsState(
        if (puesta) Azul.copy(alpha = 0.12f) else Panel, tween(300), label = "fondoMejora"
    )
    val borde by animateColorAsState(
        if (puesta) Azul else Borde, tween(300), label = "bordeMejora"
    )
    Card(
        shape = EsquinasCard,
        colors = CardDefaults.cardColors(containerColor = fondo),
        border = BorderStroke(1.dp, borde),
        modifier = Modifier.fillMaxWidth().aparece(indice).clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Checkbox(checked = puesta, onCheckedChange = { onClick() })
            Column(Modifier.weight(1f)) {
                Text(nombre, fontWeight = FontWeight.SemiBold)
                Text(resumen, color = Gris, fontSize = 12.sp)
            }
        }
    }
}

// Todas las estadísticas de un arma de la API.
// Si se pasa "final" (con mods puestos), las que suben se muestran "antes → ahora" en verde
@Composable
fun TablaStatsApi(base: StatsApi, final: StatsApi? = null) {
    val f = final ?: base
    FilaTexto("Tipo", base.tipo)
    FilaCambio("Daño total", "%.1f".format(base.dano), "%.1f".format(f.dano), f.dano > base.dano)
    FilaCambio("Cadencia de fuego", "%.2f".format(base.cadencia), "%.2f".format(f.cadencia), f.cadencia > base.cadencia)
    FilaCambio("Prob. de crítico", "%.0f%%".format(base.critProb * 100), "%.0f%%".format(f.critProb * 100), f.critProb > base.critProb)
    FilaCambio("Mult. de crítico", "%.1fx".format(base.critMult), "%.1fx".format(f.critMult), f.critMult > base.critMult)
    FilaTexto("Precisión", "%.1f".format(base.precision))
    FilaCambio("Cargador", "${base.cargador}", "${f.cargador}", f.cargador > base.cargador)
    FilaCambio("Multidisparo", "%.1f".format(base.multidisparo), "%.1f".format(f.multidisparo), f.multidisparo > base.multidisparo)
    FilaTexto("Rango de maestría", "${base.maestria}")
}

// Estadísticas de un arma de Elden Ring. Si se pasa "final" (con mejoras puestas),
// las que cambian se muestran "antes → ahora" (verde si suben, rojo si bajan)
@Composable
fun TablaStatsElden(base: StatsEldenApi, final: StatsEldenApi? = null) {
    val f = final ?: base
    FilaTexto("Categoría", base.categoria)
    for ((tipo, antes) in base.ataque) {
        val ahora = f.ataque[tipo] ?: antes
        // Solo se muestran los tipos de daño que el arma tiene (el físico siempre)
        if (tipo == "Físico" || antes > 0 || ahora > 0) {
            FilaCambioNum("Ataque $tipo", antes, ahora)
        }
    }
    val escalado = if (base.escalado.isEmpty()) "-"
    else base.escalado.entries.joinToString("  ") { "${it.key} ${it.value}" }
    FilaTexto("Escalado", escalado)
    val requisitos = if (base.requisitos.isEmpty()) "-"
    else base.requisitos.entries.joinToString("  ") { "${it.key} ${it.value}" }
    FilaTexto("Requisitos", requisitos)
    FilaTexto("Peso", "%.1f".format(base.peso))
}

// Estadísticas de un arma de Dark Souls. Si se pasa "actual" (camino y nivel elegidos),
// el daño y el escalado se muestran "antes → ahora" (verde si sube, rojo si baja)
@Composable
fun TablaStatsSouls(base: StatsSoulsApi, actual: NivelSouls? = null) {
    FilaTexto("Tipo", base.tipo.replaceFirstChar { it.uppercase() })
    for ((tipo, antes) in base.dano) {
        val ahora = actual?.dano?.get(tipo) ?: antes
        // Solo se muestran los tipos de daño que el arma tiene (el físico siempre)
        if (tipo == "Físico" || antes > 0 || ahora > 0) {
            FilaCambioNum("Daño $tipo", antes, ahora)
        }
    }
    val escalado = actual?.escalado ?: base.escalado
    val textoEscalado = if (escalado.isEmpty()) "-"
    else escalado.entries.joinToString("  ") { "${it.key} ${it.value}" }
    FilaTexto("Escalado", textoEscalado)
    FilaTexto("Requisitos", base.requisitos.entries.joinToString("  ") { "${it.key} ${it.value}" })
    FilaTexto("Peso", "%.1f".format(base.peso))
    FilaTexto("Durabilidad", "${base.durabilidad}")
    FilaTexto("Estabilidad", "${base.estabilidad}")
    FilaTexto("Crítico", "${base.critico}")
}

// Fila "antes → ahora" con números enteros (verde si sube, rojo si baja)
@Composable
fun FilaCambioNum(nombre: String, antes: Int, ahora: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(nombre)
        AnimatedContent(
            targetState = ahora,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "valorNum"
        ) { valor ->
            if (valor == antes) {
                Text("$antes", fontWeight = FontWeight.SemiBold)
            } else {
                Text(
                    "$antes → $valor",
                    fontWeight = FontWeight.SemiBold,
                    color = if (valor > antes) Verde else Rojo
                )
            }
        }
    }
}

// Fila "antes → ahora" para las estadísticas de la API (verde si subió)
@Composable
fun FilaCambio(nombre: String, antes: String, ahora: String, subio: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(nombre)
        AnimatedContent(
            targetState = ahora,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "valorTexto"
        ) { valor ->
            if (subio) {
                Text("$antes → $valor", fontWeight = FontWeight.SemiBold, color = Verde)
            } else {
                Text(antes, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// Título de cada pantalla: título grande y subtítulo
@Composable
fun Encabezado(titulo: String, subtitulo: String? = null) {
    Text(titulo, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
    if (subtitulo != null) {
        Text(subtitulo, color = Gris)
    }
}

// Tarjeta simple con borde para agrupar cosas
@Composable
fun Tarjeta(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = EsquinasCard,
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = BorderStroke(1.dp, Borde),
        modifier = Modifier.fillMaxWidth().animateContentSize(tween(400))
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

// Tarjeta de un videojuego: portada arriba y nombre abajo
@Composable
fun TarjetaJuego(nombre: String, armas: Int, onClick: () -> Unit, indice: Int = 0) {
    val imagen = imagenJuego(nombre)
    Card(
        shape = EsquinasCard,
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = BorderStroke(1.dp, Borde),
        modifier = Modifier.fillMaxWidth().aparece(indice).clickable { onClick() }
    ) {
        if (imagen != null) {
            Image(
                painter = painterResource(imagen),
                contentDescription = nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(2f)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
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
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    val mod = if (onClick != null) {
        Modifier.fillMaxWidth().aparece(indice).clickable { onClick() }
    } else {
        Modifier.fillMaxWidth().aparece(indice)
    }
    Card(
        shape = EsquinasCard,
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = BorderStroke(1.dp, Borde),
        modifier = mod
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(Azul))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(16.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(titulo, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(detalle, color = Gris)
                    extra()
                }
                if (onClick != null) {
                    Text("›", fontSize = 28.sp, color = Gris)
                }
            }
        }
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
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(nombre)
            if (ahora == null) {
                Text("$antes", fontWeight = FontWeight.SemiBold)
            } else {
                val diferencia = ahora - antes
                val signo = if (diferencia >= 0) "+" else ""
                // Verde si sube, rojo si baja, gris si no cambia
                val colorCambio = when {
                    diferencia > 0 -> Verde
                    diferencia < 0 -> Rojo
                    else -> Gris
                }
                Text(
                    "$antes → $ahora ($signo$diferencia)",
                    fontWeight = FontWeight.SemiBold,
                    color = colorCambio
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val colorBarra = if (ahora == null) Azul else when {
            ahora > antes -> Verde
            ahora < antes -> Rojo
            else -> Azul
        }
        BarraStat(ahora ?: antes, color = colorBarra)
    }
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
// ---------- ANIMACIONES ----------

// Hace que un elemento aparezca subiendo y desvaneciéndose.
// Los primeros de una lista entran uno tras otro (con un pequeño retraso cada uno).
fun Modifier.aparece(indice: Int = 0): Modifier = composed {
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
    graphicsLayer {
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
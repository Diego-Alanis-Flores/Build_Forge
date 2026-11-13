package com.example.build_forge

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- PANTALLA 2: ELIGE TU VIDEOJUEGO (01/03) ----------
@Composable
fun ColumnScope.PantallaVideojuegos(vm: BuildViewModel) {
    var busqueda by remember { mutableStateOf("") }

    Text("01/03", color = Gris)
    Text("Elige tu videojuego", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = busqueda,
        onValueChange = { busqueda = it },
        label = { Text("Buscar videojuego") },
        singleLine = true,
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(12.dp))

    val lista = vm.videojuegos.filter { it.nombre.contains(busqueda, ignoreCase = true) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
        items(lista) { juego ->
            Card(
                shape = Esquinas,
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth().clickable { vm.elegirJuego(juego) }
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(juego.nombre, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    if (juego.nombre == NOMBRE_TEST_API) {
                        Text("GET, POST, PUT y DELETE", color = Gris)
                    } else {
                        Text("${juego.armas.size} armas", color = Gris)
                    }
                }
            }
        }
    }
}

// ---------- PANTALLA 3: ELIGE TU ARMA (02/03) ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnScope.PantallaArmas(vm: BuildViewModel) {
    val juego = vm.juego ?: return
    var filtro by remember { mutableStateOf("Todas") }

    Text("02/03", color = Gris)
    Text("Elige tu arma", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text(juego.nombre, color = Gris)
    Spacer(Modifier.height(12.dp))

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
                label = { Text(tipo) }
            )
        }
    }
    Spacer(Modifier.height(12.dp))

    val lista = if (filtro == "Todas") juego.armas else juego.armas.filter { it.tipo == filtro }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
        items(lista) { arma ->
            Card(
                shape = Esquinas,
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth().clickable { vm.elegirArma(arma) }
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(arma.nombre, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(arma.tipo, color = Gris)
                }
            }
        }
    }
    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// ---------- PANTALLA 4: CONOCE TU ARMA (03/03) ----------
@Composable
fun ColumnScope.PantallaDetalle(vm: BuildViewModel) {
    val arma = vm.arma ?: return

    Text("03/03", color = Gris)
    Text("Conoce tu ${arma.nombre}", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text(arma.tipo, color = Gris)
    Spacer(Modifier.height(16.dp))

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
    ) {
        if (vm.juego?.nombre == "Warframe") {
            Text(
                "Estadísticas reales (API)",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Azul
            )
            Spacer(Modifier.height(8.dp))

            // Botón GET
            Button(
                onClick = { vm.enviarGet() },
                enabled = !vm.cargandoHttp,
                shape = Esquinas,
                modifier = Modifier.fillMaxWidth()
            ) { Text("GET") }
            Spacer(Modifier.height(8.dp))

            if (vm.cargandoApi || vm.cargandoHttp) {
                CircularProgressIndicator()
            }

            val error = vm.errorApi
            if (error != null) {
                Text(error, color = MaterialTheme.colorScheme.error)
            }

            // Respuesta de la última petición
            val r = vm.respuestaHttp
            if (r != null) {
                TarjetaRespuesta(r)
                Spacer(Modifier.height(8.dp))
            }

            val s = vm.statsApi
            if (s != null) {
                FilaTexto("Nombre", s.nombre)
                FilaTexto("Tipo", s.tipo)
                FilaTexto("Daño total", "%.1f".format(s.dano))
                FilaTexto("Cadencia de fuego", "%.2f".format(s.cadencia))
                FilaTexto("Prob. de crítico", "%.0f%%".format(s.critProb * 100))
                FilaTexto("Mult. de crítico", "%.1fx".format(s.critMult))
                FilaTexto("Precisión", "%.1f".format(s.precision))
                FilaTexto("Cargador", "${s.cargador}")
                FilaTexto("Multidisparo", "%.1f".format(s.multidisparo))
                FilaTexto("Rango de maestría", "${s.maestria}")
                if (s.descripcion.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(s.descripcion, color = Gris)
                }
            }
        } else {
            Text("Este videojuego no tiene API conectada.", color = Gris)
        }
    }

    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { vm.irAConfigurar() },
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

// ---------- PANTALLA TEST API: GET, POST, PUT, DELETE ----------
@Composable
fun ColumnScope.PantallaTestApi(vm: BuildViewModel) {
    var id by remember { mutableStateOf("") }
    var titulo by remember { mutableStateOf("") }
    var cuerpo by remember { mutableStateOf("") }

    // Cuando un POST crea algo, pone su ID solo en el campo
    LaunchedEffect(vm.ultimoId) {
        if (vm.ultimoId.isNotEmpty()) id = vm.ultimoId
    }

    Text("Test API", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text("restful-api.dev (API pública que sí guarda los datos)", color = Gris)
    Spacer(Modifier.height(12.dp))

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
    ) {
        OutlinedTextField(
            value = id,
            onValueChange = { id = it },
            label = { Text("ID del objeto") },
            singleLine = true,
            shape = Esquinas,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = titulo,
            onValueChange = { titulo = it },
            label = { Text("Nombre") },
            singleLine = true,
            shape = Esquinas,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = cuerpo,
            onValueChange = { cuerpo = it },
            label = { Text("Contenido") },
            shape = Esquinas,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("GET", "POST", "PUT", "DELETE").forEach { metodo ->
                Button(
                    onClick = { vm.enviarTest(metodo, id, titulo, cuerpo) },
                    enabled = !vm.cargandoTest,
                    shape = Esquinas,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.weight(1f)
                ) { Text(metodo, fontSize = 12.sp, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "1) POST crea un objeto y llena el ID solo. 2) GET con ese ID lo trae. " +
                    "3) PUT lo cambia. 4) DELETE lo borra. GET sin ID trae la lista.",
            color = Gris,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))

        if (vm.cargandoTest) {
            CircularProgressIndicator()
        }

        val error = vm.errorTest
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        val r = vm.respuestaTest
        if (r != null) {
            TarjetaRespuesta(r)
        }
    }

    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// ---------- PANTALLA GIRO: ÓVALO + CONTADOR ----------
@Composable
fun ColumnScope.PantallaGiro(vm: BuildViewModel) {
    // Gira suave hasta el ángulo del ViewModel, con la misma duración que tarda el contador
    val grados by animateFloatAsState(
        targetValue = vm.angulo,
        animationSpec = tween(durationMillis = vm.velocidadMs, easing = LinearEasing),
        label = "giro"
    )

    Text("Giro", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text("Cada número que cambia gira el óvalo", color = Gris)

    Column(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("${vm.contador}", fontSize = 64.sp, fontWeight = FontWeight.Bold, color = Azul)
        Spacer(Modifier.height(40.dp))

        Box(
            modifier = Modifier
                .size(180.dp, 90.dp)
                .rotate(grados)
                .clip(CircleShape)
                .background(Azul),
            contentAlignment = Alignment.CenterEnd
        ) {
            // Puntito blanco para que se note hacia dónde gira
            Box(
                Modifier
                    .padding(end = 14.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }

    OutlinedButton(
        onClick = { vm.volver() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Volver") }
}

// ---------- PANTALLA MOVIMIENTO: personaje de PokéAPI que se mueve con el teléfono ----------
@Composable
fun ColumnScope.PantallaMovimiento(vm: BuildViewModel) {
    val context = LocalContext.current
    var consulta by remember { mutableStateOf("") }

    // Lo que mide el acelerómetro (m/s²) en cada eje
    var ax by remember { mutableStateOf(0f) }
    var ay by remember { mutableStateOf(0f) }
    var hayAcelerometro by remember { mutableStateOf(true) }

    // Posición del personaje: -1 (borde) a 1 (borde opuesto), 0 es el centro
    var x by remember { mutableStateOf(0f) }
    var y by remember { mutableStateOf(0f) }

    // Se conecta al sensor al entrar y se desconecta al salir
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor == null) {
            hayAcelerometro = false
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    ax = e.values[0]
                    ay = e.values[1]
                }
                override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    // Mueve al personaje como una bolita que rueda
    LaunchedEffect(Unit) {
        var vx = 0f
        var vy = 0f
        while (true) {
            withFrameNanos { }
            // AQUÍ CAMBIAS LA SENSIBILIDAD: 0.004f (más alto = más rápido)
            vx += -ax * 0.008f
            vy += ay * 0.008f
            vx *= 0.85f
            vy *= 0.85f
            x += vx
            y += vy
            if (x > 1f) { x = 1f; vx = -vx * 0.3f }
            if (x < -1f) { x = -1f; vx = -vx * 0.3f }
            if (y > 1f) { y = 1f; vy = -vy * 0.3f }
            if (y < -1f) { y = -1f; vy = -vy * 0.3f }
        }
    }

    Text("Movimiento", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text("Personaje de PokéAPI. Inclina el teléfono para moverlo", color = Gris)
    Spacer(Modifier.height(8.dp))

    // Buscador: hace el GET a la API
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = consulta,
            onValueChange = { consulta = it },
            label = { Text("Nombre o número") },
            singleLine = true,
            shape = Esquinas,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = { vm.buscarPersonaje(consulta) },
            enabled = !vm.cargandoPersonaje,
            shape = Esquinas
        ) { Text("Buscar") }
    }
    Spacer(Modifier.height(4.dp))
    OutlinedButton(
        onClick = { vm.personajeAleatorio() },
        enabled = !vm.cargandoPersonaje,
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Aleatorio") }
    Spacer(Modifier.height(8.dp))

    if (vm.cargandoPersonaje) CircularProgressIndicator()

    val errorP = vm.errorPersonaje
    if (errorP != null) Text(errorP, color = MaterialTheme.colorScheme.error)

    if (!hayAcelerometro) {
        Text("Este dispositivo no tiene acelerómetro.", color = MaterialTheme.colorScheme.error)
    }

    // Datos que regresó la API
    val p = vm.personaje
    if (p != null) {
        Text(
            "#${p.id} ${p.nombre.replaceFirstChar { it.uppercase() }}",
            fontWeight = FontWeight.SemiBold,
            color = Azul
        )
        Text("Tipo: ${p.tipos}   HP: ${p.hp}   Ataque: ${p.ataque}", color = Gris, fontSize = 12.sp)
    }
    Spacer(Modifier.height(8.dp))

    // Zona de juego
    BoxWithConstraints(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .clip(Esquinas)
            .background(Panel)
    ) {
        val tamano = 96.dp
        val rangoX = (maxWidth - tamano) / 2
        val rangoY = (maxHeight - tamano) / 2

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = rangoX * x, y = rangoY * y)
                .size(tamano),
            contentAlignment = Alignment.Center
        ) {
            if (p?.imagen != null) {
                Image(
                    bitmap = p.imagen.asImageBitmap(),
                    contentDescription = p.nombre,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(tamano)
                )
            } else {
                Text("🤖", fontSize = 40.sp)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { x = 0f; y = 0f },
            shape = Esquinas,
            modifier = Modifier.weight(1f)
        ) { Text("Centrar") }
        OutlinedButton(
            onClick = { vm.volver() },
            shape = Esquinas,
            modifier = Modifier.weight(1f)
        ) { Text("Volver") }
    }
}

// ---------- PANTALLA 5: TU ARMA, MEJORADA ----------
@Composable
fun ColumnScope.PantallaBuild(vm: BuildViewModel) {
    val arma = vm.arma ?: return
    val resultado = vm.resultado ?: return

    Text("Tu ${arma.nombre}, mejorada", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text("Mejoras: ${vm.mejorasElegidas.size}/${vm.maxMejoras}", color = Gris)
    Spacer(Modifier.height(8.dp))

    LazyColumn(modifier = Modifier.weight(1f)) {
        items(arma.mejoras) { mejora ->
            val puesta = mejora in vm.mejorasElegidas
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable { vm.alternarMejora(mejora) }
            ) {
                Checkbox(
                    checked = puesta,
                    onCheckedChange = { vm.alternarMejora(mejora) }
                )
                Text(mejora.nombre)
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Text("Antes vs. ahora", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            TablaStats(arma.base, resultado)
        }
    }

    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { vm.guardarBuild() },
        shape = Esquinas,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) { Text("Guardar build") }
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
    Text("Mis builds", fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))

    if (vm.buildsGuardadas.isEmpty()) {
        Text(
            "Todavía no has guardado ninguna build.",
            color = Gris,
            modifier = Modifier.weight(1f)
        )
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(vm.buildsGuardadas) { build ->
                Card(
                    shape = Esquinas,
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text(build.nombre, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(build.arma.tipo, color = Gris)
                        Spacer(Modifier.height(4.dp))
                        val texto = if (build.mejoras.isEmpty()) {
                            "ninguna"
                        } else {
                            build.mejoras.joinToString { it.nombre }
                        }
                        Text("Mejoras: $texto")
                    }
                }
            }
        }
    }
}

// ---------- BARRA DE NAVEGACIÓN (Explorar, Mis builds, A api, Giro y Mover) ----------
@Composable
fun BarraNavegacion(vm: BuildViewModel) {
    val enMisBuilds = vm.pantalla == Pantalla.MIS_BUILDS
    val enApi = vm.pantalla == Pantalla.TEST_API
    val enGiro = vm.pantalla == Pantalla.GIRO
    val enMov = vm.pantalla == Pantalla.MOVIMIENTO

    NavigationBar(containerColor = Panel) {
        NavigationBarItem(
            // Explorar se apaga cuando estás en cualquiera de las otras
            selected = !enMisBuilds && !enApi && !enGiro && !enMov,
            onClick = { vm.explorar() },
            icon = { Text("🔍") },
            label = { Text("Explorar") }
        )
        NavigationBarItem(
            selected = enMisBuilds,
            onClick = { vm.verMisBuilds() },
            icon = { Text("⭐") },
            label = { Text("Mis builds") }
        )
        NavigationBarItem(
            selected = enApi,
            onClick = { vm.irApi() },
            icon = { Text("🧪") },
            label = { Text("A api") }
        )
        NavigationBarItem(
            selected = enGiro,
            onClick = { vm.irAGiro() },
            icon = { Text("🔄") },
            label = { Text("Giro") }
        )
        NavigationBarItem(
            selected = enMov,
            onClick = { vm.irAMovimiento() },
            icon = { Text("🎮") },
            label = { Text("Mover") }
        )
    }
}

// ---------- PIEZAS REUTILIZABLES ----------

// Tarjeta que muestra el método, el código y el cuerpo de una respuesta HTTP
@Composable
fun TarjetaRespuesta(r: RespuestaHttp) {
    Card(
        shape = Esquinas,
        colors = CardDefaults.cardColors(containerColor = Panel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "${r.metodo}  →  código ${r.codigo}",
                fontWeight = FontWeight.Bold,
                color = if (r.codigo in 200..299) Verde else MaterialTheme.colorScheme.error
            )
            Text(r.url, color = Gris, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                if (r.cuerpo.length > 800) r.cuerpo.take(800) + "..." else r.cuerpo.ifEmpty { "(sin contenido)" },
                fontSize = 12.sp
            )
        }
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
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(nombre)
        if (ahora == null) {
            Text("$antes", fontWeight = FontWeight.SemiBold)
        } else {
            val diferencia = ahora - antes
            val signo = if (diferencia >= 0) "+" else ""
            Text("$antes → $ahora ($signo$diferencia)", fontWeight = FontWeight.SemiBold)
        }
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
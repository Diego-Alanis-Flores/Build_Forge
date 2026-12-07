package com.example.build_forge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ---------- TEMA (oscuro; cambia de color según el videojuego) ----------

// Los colores que cambian con el juego. "arriba" es el color de arriba del degradado de fondo.
class Paleta(
    val acento: Color,      // botones, títulos, bordes marcados
    val arriba: Color,      // arriba del degradado de fondo
    val fondo: Color,       // abajo del degradado
    val panel: Color,       // tarjetas
    val borde: Color,       // borde de las tarjetas
    val contenedor: Color   // fondo de lo seleccionado (barra de abajo)
)

// Colores de la app cuando no hay un juego elegido (inicio, login y Mis builds)
val PaletaBase = Paleta(
    acento = Color(0xFF2F81F7), arriba = Color(0xFF12213B), fondo = Color(0xFF0D1117),
    panel = Color(0xFF161B22), borde = Color(0xFF30363D), contenedor = Color(0xFF1F3A5F)
)

// Para dar a un juego nuevo su tema, agrégalo aquí.
// Las paletas se crean UNA vez (no en cada llamada) para que cambiar de tema sea una sola recomposición.
private val Paletas = mapOf(
    // Warframe: cian "Tenno" sobre azul petróleo
    "Warframe" to Paleta(
        acento = Color(0xFF38C9E0), arriba = Color(0xFF0D3042), fondo = Color(0xFF071118),
        panel = Color(0xFF0F1D27), borde = Color(0xFF1F4052), contenedor = Color(0xFF124F63)
    ),
    // Elden Ring: dorado del Árbol Áureo sobre marrón oscuro
    "Elden Ring" to Paleta(
        acento = Color(0xFFD9AE4B), arriba = Color(0xFF30250F), fondo = Color(0xFF0E0B07),
        panel = Color(0xFF1A160E), borde = Color(0xFF3F3422), contenedor = Color(0xFF55421A)
    ),
    // Dark Souls: naranja de hoguera sobre rojo ceniza
    "Dark Souls" to Paleta(
        acento = Color(0xFFE2662B), arriba = Color(0xFF301812), fondo = Color(0xFF0C0807),
        panel = Color(0xFF1A1311), borde = Color(0xFF402C26), contenedor = Color(0xFF5E2B17)
    )
)

fun paletaDe(juego: String?): Paleta = Paletas[juego] ?: PaletaBase

// La paleta que se está usando ahora (BuildForgeApp la va animando al cambiar de juego)
object TemaJuego {
    var paleta by mutableStateOf(PaletaBase)
}

// Estos colores se usan también en los otros archivos. Los que cambian con el juego leen la paleta actual,
// así que el resto de la app no tuvo que cambiar.
val Azul: Color get() = TemaJuego.paleta.acento
val Fondo: Color get() = TemaJuego.paleta.fondo
val Panel: Color get() = TemaJuego.paleta.panel
val Borde: Color get() = TemaJuego.paleta.borde
val Gris = Color(0xFF8B949E)
val Verde = Color(0xFF3FB950)
val Rojo = Color(0xFFF85149)
val Esquinas = RoundedCornerShape(28.dp)      // botones y campos
val EsquinasCard = RoundedCornerShape(20.dp)  // tarjetas

// Degradado de fondo: color del juego arriba que se va a casi negro abajo
val FondoDegradado: Brush
    get() = Brush.verticalGradient(listOf(TemaJuego.paleta.arriba, TemaJuego.paleta.fondo))

@Composable
fun TemaBuildForge(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Azul,
            onPrimary = Color.White,
            background = Fondo,
            surface = Fondo,
            onBackground = Color.White,
            onSurface = Color.White,
            secondaryContainer = TemaJuego.paleta.contenedor,
            onSecondaryContainer = Color.White
        ),
        content = content
    )
}

class MainActivity : ComponentActivity() {

    private val vm: BuildViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaBuildForge {
                BuildForgeApp(vm)
            }
        }
    }
}

// Animación al cambiar de pantalla: si avanza entra desde la derecha, si regresa desde la izquierda
private fun AnimatedContentTransitionScope<Pantalla>.transicionPantallas(): ContentTransform {
    // Con las animaciones apagadas (Ajustes) las pantallas cambian directo
    if (!Ajustes.animaciones) return EnterTransition.None togetherWith ExitTransition.None
    val adelante = targetState.ordinal > initialState.ordinal
    val entra = slideInHorizontally(tween(400)) { if (adelante) it / 3 else -it / 3 } +
            fadeIn(tween(400))
    val sale = slideOutHorizontally(tween(400)) { if (adelante) -it / 3 else it / 3 } +
            fadeOut(tween(250))
    return entra togetherWith sale
}

// Decide qué pantalla mostrar según el estado del ViewModel
@Composable
fun BuildForgeApp(vm: BuildViewModel) {
    // El botón "atrás" del celular regresa a la pantalla anterior
    BackHandler(enabled = vm.pantalla != Pantalla.BIENVENIDA) { vm.volver() }

    // Al elegir un juego (armas, detalle y build) la app toma sus colores; en las demás pantallas vuelve a los normales
    val conTema = vm.pantalla == Pantalla.ARMAS || vm.pantalla == Pantalla.DETALLE || vm.pantalla == Pantalla.BUILD
    val destino = if (conTema) paletaDe(vm.juego?.nombre) else PaletaBase
    // Los colores de tarjetas y botones cambian de golpe (una sola recomposición) mientras la pantalla se desliza.
    // Solo el degradado de fondo cambia poco a poco, y eso se dibuja sin recomponer nada (mucho más ligero).
    SideEffect { TemaJuego.paleta = destino }
    val arriba by animateColorAsState(destino.arriba, tween(600), label = "tArriba")
    val abajo by animateColorAsState(destino.fondo, tween(600), label = "tFondo")

    Surface(
        modifier = Modifier.fillMaxSize().drawBehind { drawRect(Brush.verticalGradient(listOf(arriba, abajo))) },
        color = Color.Transparent,
        contentColor = Color.White   // texto blanco por defecto
    ) {
        val enLogin = vm.pantalla == Pantalla.BIENVENIDA || vm.pantalla == Pantalla.REGISTRO

        // Al pasar del login a la app (y al revés) las pantallas se funden
        Crossfade(targetState = enLogin, animationSpec = tween(400), label = "loginOApp") { esLogin ->
            if (esLogin) {
                AnimatedContent(
                    targetState = vm.pantalla,
                    transitionSpec = { transicionPantallas() },
                    label = "login"
                ) { pantalla ->
                    if (pantalla == Pantalla.REGISTRO) {
                        PantallaRegistro(
                            error = vm.errorRegistro,
                            verificando = vm.verificando,
                            onRegistrar = { usuario, contrasena -> vm.registrarUsuario(usuario, contrasena) },
                            onEscribir = { vm.limpiarError() },
                            onVolver = { vm.volver() }
                        )
                    } else {
                        PantallaBienvenida(
                            error = vm.errorLogin,
                            verificando = vm.verificando,
                            cuentaCreada = vm.cuentaCreada,
                            onEntrar = { usuario, contrasena -> vm.iniciarSesion(usuario, contrasena) },
                            onEscribir = { vm.limpiarError() },
                            onCrearCuenta = { vm.irARegistro() }
                        )
                    }
                }
            } else {
                // La barra de abajo se queda quieta; solo cambia el contenido de arriba
                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    bottomBar = { BarraNavegacion(vm) }
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = vm.pantalla,
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        transitionSpec = { transicionPantallas() },
                        label = "pantallas"
                    ) { pantalla ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            when (pantalla) {
                                Pantalla.VIDEOJUEGOS -> PantallaVideojuegos(vm)
                                Pantalla.ARMAS -> PantallaArmas(vm)
                                Pantalla.DETALLE -> PantallaDetalle(vm)
                                Pantalla.BUILD -> PantallaBuild(vm)
                                Pantalla.MIS_BUILDS -> PantallaMisBuilds(vm)
                                Pantalla.AJUSTES -> PantallaAjustes(vm)
                                else -> {}   // BIENVENIDA y REGISTRO ya se muestran arriba
                            }
                        }
                    }
                }
            }
        }
    }
}
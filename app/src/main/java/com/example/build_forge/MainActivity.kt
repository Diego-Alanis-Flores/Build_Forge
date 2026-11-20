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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ---------- TEMA (oscuro con azul, como en el Figma) ----------
// Estos colores se usan también en los otros archivos
val Azul = Color(0xFF2F81F7)
val Fondo = Color(0xFF0D1117)
val Panel = Color(0xFF161B22)
val Gris = Color(0xFF8B949E)
val Verde = Color(0xFF3FB950)
val Rojo = Color(0xFFF85149)
val Borde = Color(0xFF30363D)
val Esquinas = RoundedCornerShape(28.dp)      // botones y campos
val EsquinasCard = RoundedCornerShape(20.dp)  // tarjetas

// Degradado de fondo: azul oscuro arriba que se va a negro abajo
val FondoDegradado = Brush.verticalGradient(listOf(Color(0xFF12213B), Fondo))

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
            secondaryContainer = Color(0xFF1F3A5F),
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

    Surface(
        modifier = Modifier.fillMaxSize().background(FondoDegradado),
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
                            onRegistrar = { usuario, contrasena -> vm.registrarUsuario(usuario, contrasena) },
                            onEscribir = { vm.limpiarError() },
                            onVolver = { vm.volver() }
                        )
                    } else {
                        PantallaBienvenida(
                            error = vm.errorLogin,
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
                                Pantalla.BIENVENIDA -> {}
                                Pantalla.REGISTRO -> {}
                            }
                        }
                    }
                }
            }
        }
    }
}
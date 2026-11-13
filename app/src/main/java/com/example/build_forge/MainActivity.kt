package com.example.build_forge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ---------- TEMA (oscuro con azul, como en el Figma) ----------
// Estos colores se usan también en los otros archivos
val Azul = Color(0xFF2F81F7)
val Fondo = Color(0xFF0D1117)
val Panel = Color(0xFF161B22)
val Gris = Color(0xFF8B949E)
val Verde = Color(0xFF3FB950)
val Esquinas = RoundedCornerShape(28.dp)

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

// Decide qué pantalla mostrar según el estado del ViewModel
@Composable
fun BuildForgeApp(vm: BuildViewModel) {
    // El botón "atrás" del celular regresa a la pantalla anterior
    BackHandler(enabled = vm.pantalla != Pantalla.BIENVENIDA) { vm.volver() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (vm.pantalla == Pantalla.BIENVENIDA) {
            PantallaBienvenida(
                error = vm.errorLogin,
                cuentaCreada = vm.cuentaCreada,
                onEntrar = { usuario, contrasena -> vm.iniciarSesion(usuario, contrasena) },
                onEscribir = { vm.limpiarError() },
                onCrearCuenta = { vm.irARegistro() }
            )
        } else if (vm.pantalla == Pantalla.REGISTRO) {
            PantallaRegistro(
                error = vm.errorRegistro,
                onRegistrar = { usuario, contrasena -> vm.registrarUsuario(usuario, contrasena) },
                onEscribir = { vm.limpiarError() },
                onVolver = { vm.volver() }
            )
        } else {
            Scaffold(
                containerColor = Fondo,
                bottomBar = { BarraNavegacion(vm) }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp)
                ) {
                    when (vm.pantalla) {
                        Pantalla.VIDEOJUEGOS -> PantallaVideojuegos(vm)
                        Pantalla.ARMAS -> PantallaArmas(vm)
                        Pantalla.DETALLE -> PantallaDetalle(vm)
                        Pantalla.BUILD -> PantallaBuild(vm)
                        Pantalla.MIS_BUILDS -> PantallaMisBuilds(vm)
                        Pantalla.TEST_API -> PantallaTestApi(vm)
                        Pantalla.GIRO -> PantallaGiro(vm)
                        Pantalla.MOVIMIENTO -> PantallaMovimiento(vm)
                        Pantalla.BIENVENIDA -> {}
                        Pantalla.REGISTRO -> {}
                    }
                }
            }
        }
    }
}
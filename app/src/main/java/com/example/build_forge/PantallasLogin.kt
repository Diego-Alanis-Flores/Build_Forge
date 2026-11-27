package com.example.build_forge

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- PIEZAS QUE USAN LAS DOS PANTALLAS ----------

// Columna centrada que aparece subiendo y desvaneciéndose
@Composable
private fun ContenedorLogin(content: @Composable ColumnScope.() -> Unit) {
    val entrada = rememberEntrada()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp)
            .graphicsLayer {
                alpha = entrada
                translationY = (1f - entrada) * 60f
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content
    )
}

// Fila con el texto a la izquierda y el campo a un lado
@Composable
private fun CampoLogin(
    etiqueta: String,
    valor: String,
    placeholder: String,
    oculto: Boolean = false,
    onCambio: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(etiqueta, modifier = Modifier.width(100.dp))
        OutlinedTextField(
            value = valor,
            onValueChange = onCambio,
            placeholder = { Text(placeholder) },
            singleLine = true,
            visualTransformation = if (oculto) PasswordVisualTransformation() else VisualTransformation.None,
            shape = Esquinas,
            modifier = Modifier.weight(1f)
        )
    }
}

// Mensaje debajo de los campos (no se muestra si es null)
@Composable
private fun MensajeLogin(texto: String?, color: Color) {
    if (texto != null) {
        Spacer(Modifier.height(12.dp))
        Text(texto, color = color)
    }
}

// ---------- PANTALLA 1: BIENVENIDA / LOGIN ----------
@Composable
fun PantallaBienvenida(
    error: String?,
    cuentaCreada: Boolean,
    verificando: Boolean = false,
    onEntrar: (String, String) -> Unit,
    onEscribir: () -> Unit,
    onCrearCuenta: () -> Unit
) {
    var usuario by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }

    ContenedorLogin {
        // Logo de la app (archivo logo_build_forge.png en res/drawable)
        Image(
            painter = painterResource(R.drawable.logo_build_forge),
            contentDescription = "Logo",
            modifier = Modifier.size(80.dp).clip(CircleShape)
        )
        Spacer(Modifier.height(12.dp))
        Text("BUILD FORGE", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Azul)
        Spacer(Modifier.height(8.dp))
        Text(
            "Mejora tus armas y compara cómo cambian sus estadísticas",
            color = Gris,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))

        CampoLogin("Usuario:", usuario, "Usuario") { usuario = it; onEscribir() }
        Spacer(Modifier.height(12.dp))
        CampoLogin("Contraseña:", contrasena, "••••••", oculto = true) { contrasena = it; onEscribir() }

        // Aviso rojo si se equivocan y aviso verde cuando acaban de crear su cuenta
        MensajeLogin(error, MaterialTheme.colorScheme.error)
        MensajeLogin(if (cuentaCreada) "Cuenta creada, ya puedes iniciar sesión" else null, Verde)

        Spacer(Modifier.height(24.dp))
        BotonPrincipal(if (verificando) "Entrando…" else "Entrar", enabled = !verificando) { onEntrar(usuario, contrasena) }
        Spacer(Modifier.height(12.dp))
        BotonSecundario("Crear cuenta", Modifier.fillMaxWidth().height(52.dp)) { onCrearCuenta() }
    }
}

// ---------- PANTALLA DE REGISTRO: CREAR CUENTA ----------
@Composable
fun PantallaRegistro(
    error: String?,
    verificando: Boolean = false,
    onRegistrar: (String, String) -> Unit,
    onEscribir: () -> Unit,
    onVolver: () -> Unit
) {
    var usuario by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }

    ContenedorLogin {
        Text("CREAR CUENTA", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Azul)
        Spacer(Modifier.height(8.dp))
        Text("Escribe tu usuario y contraseña nuevos", color = Gris, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))

        CampoLogin("Usuario:", usuario, "Usuario nuevo") { usuario = it; onEscribir() }
        Spacer(Modifier.height(12.dp))
        CampoLogin("Contraseña:", contrasena, "••••••", oculto = true) { contrasena = it; onEscribir() }

        // Aviso si algo sale mal (campos vacíos o usuario repetido)
        MensajeLogin(error, MaterialTheme.colorScheme.error)

        Spacer(Modifier.height(24.dp))
        BotonPrincipal(if (verificando) "Registrando…" else "Registrar", enabled = !verificando) { onRegistrar(usuario, contrasena) }
        Spacer(Modifier.height(12.dp))
        BotonSecundario("Volver", Modifier.fillMaxWidth().height(52.dp)) { onVolver() }
    }
}
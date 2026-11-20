package com.example.build_forge

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- PANTALLA 1: BIENVENIDA / LOGIN ----------
@Composable
fun PantallaBienvenida(
    error: String?,
    cuentaCreada: Boolean,
    onEntrar: (String, String) -> Unit,
    onEscribir: () -> Unit,
    onCrearCuenta: () -> Unit
) {
    var usuario by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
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
        verticalArrangement = Arrangement.Center
    ) {
        // Logo de la app (archivo logo_build_forge.png en res/drawable)
        Image(
            painter = painterResource(R.drawable.logo_build_forge),
            contentDescription = "Logo",
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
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

        // Fila de usuario: texto a la izquierda y campo a un lado
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Usuario:", modifier = Modifier.width(100.dp))
            OutlinedTextField(
                value = usuario,
                onValueChange = { usuario = it; onEscribir() },
                placeholder = { Text("Usuario") },
                singleLine = true,
                shape = Esquinas,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))

        // Fila de contraseña: igual, texto a la izquierda y campo a un lado
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Contraseña:", modifier = Modifier.width(100.dp))
            OutlinedTextField(
                value = contrasena,
                onValueChange = { contrasena = it; onEscribir() },
                placeholder = { Text("••••••") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = Esquinas,
                modifier = Modifier.weight(1f)
            )
        }

        // Aviso si se equivocan
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        // Aviso verde cuando acaban de crear su cuenta
        if (cuentaCreada) {
            Spacer(Modifier.height(12.dp))
            Text("Cuenta creada, ya puedes iniciar sesión", color = Verde)
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onEntrar(usuario, contrasena) },
            shape = Esquinas,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Entrar") }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { onCrearCuenta() },
            shape = Esquinas,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Crear cuenta") }
    }
}

// ---------- PANTALLA DE REGISTRO: CREAR CUENTA ----------
@Composable
fun PantallaRegistro(
    error: String?,
    onRegistrar: (String, String) -> Unit,
    onEscribir: () -> Unit,
    onVolver: () -> Unit
) {
    var usuario by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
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
        verticalArrangement = Arrangement.Center
    ) {
        Text("CREAR CUENTA", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Azul)
        Spacer(Modifier.height(8.dp))
        Text(
            "Escribe tu usuario y contraseña nuevos",
            color = Gris,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Usuario:", modifier = Modifier.width(100.dp))
            OutlinedTextField(
                value = usuario,
                onValueChange = { usuario = it; onEscribir() },
                placeholder = { Text("Usuario nuevo") },
                singleLine = true,
                shape = Esquinas,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Contraseña:", modifier = Modifier.width(100.dp))
            OutlinedTextField(
                value = contrasena,
                onValueChange = { contrasena = it; onEscribir() },
                placeholder = { Text("••••••") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = Esquinas,
                modifier = Modifier.weight(1f)
            )
        }

        // Aviso si algo sale mal (campos vacíos o usuario repetido)
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onRegistrar(usuario, contrasena) },
            shape = Esquinas,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Registrar") }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { onVolver() },
            shape = Esquinas,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Volver") }
    }
}
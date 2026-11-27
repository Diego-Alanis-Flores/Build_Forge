package com.example.build_forge

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

// Petición GET que usan las tres APIs (antes cada cliente tenía su copia)
object Http {

    // Regresa el texto de la respuesta. Si el código no es 2xx lanza un error
    fun get(url: String): String {
        val conexion = URL(url).openConnection() as HttpURLConnection
        try {
            conexion.connectTimeout = 15000
            conexion.readTimeout = 30000
            conexion.setRequestProperty("Accept", "application/json")

            val codigo = conexion.responseCode
            val flujo = if (codigo in 200..299) conexion.inputStream else conexion.errorStream
            val texto = flujo?.bufferedReader()?.use { it.readText() } ?: ""

            if (codigo !in 200..299) throw Exception("Error $codigo: ${texto.take(100)}")
            return texto
        } finally {
            conexion.disconnect()
        }
    }

    // Convierte el texto a formato de URL (espacios -> %20)
    fun codificar(texto: String): String = URLEncoder.encode(texto, "UTF-8").replace("+", "%20")
}
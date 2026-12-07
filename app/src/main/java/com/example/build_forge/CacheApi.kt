package com.example.build_forge

import java.io.File

// Guarda en el celular la última respuesta de la API de cada arma (un archivo por arma),
// para poder mostrarla cuando no hay internet. Sobrevive aunque cierres la app.
class CacheApi(private val carpeta: File) {

    init {
        carpeta.mkdirs()
    }

    // Convierte la clave en un nombre de archivo seguro: "elden_uchigatana" -> elden_uchigatana.json
    private fun archivo(clave: String) =
        File(carpeta, clave.lowercase().replace(Regex("[^a-z0-9_-]"), "_") + ".json")

    // Si no se puede guardar no pasa nada: la app sigue funcionando
    fun guardar(clave: String, texto: String) {
        runCatching { archivo(clave).writeText(texto) }
    }

    // Cuánto ocupan en total los datos guardados (en bytes)
    fun tamano(): Long = carpeta.listFiles()?.sumOf { it.length() } ?: 0L

    // Borra todos los datos guardados de las armas (se vuelven a guardar al abrirlas con internet)
    fun limpiar() {
        carpeta.listFiles()?.forEach { runCatching { it.delete() } }
    }

    // Regresa el texto guardado, o null si no hay nada guardado de esa arma
    fun leer(clave: String): String? =
        runCatching { archivo(clave).takeIf { it.exists() }?.readText() }.getOrNull()
}

// Pide la respuesta a internet y la guarda. Si falla, usa la última que se guardó.
// Regresa el texto y un true si vino del cache (sin internet).
fun CacheApi?.pedirConRespaldo(clave: String, pedir: () -> String): Pair<String, Boolean> =
    try {
        Pair(pedir().also { this?.guardar(clave, it) }, false)
    } catch (e: Exception) {
        Pair(this?.leer(clave) ?: throw e, true)
    }
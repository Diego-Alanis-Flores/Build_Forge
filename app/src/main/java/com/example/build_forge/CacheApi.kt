package com.example.build_forge

import java.io.File

// Guarda en el celular la última respuesta de la API de cada arma (un archivo por arma),
// para poder mostrarla cuando no hay internet. Sobrevive aunque cierres la app.
class CacheApi(private val carpeta: File) {

    init {
        carpeta.mkdirs()
    }

    // Convierte la clave en un nombre de archivo seguro: "elden_uchigatana" -> elden_uchigatana.json
    private fun archivo(clave: String): File {
        val limpia = clave.lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return File(carpeta, "$limpia.json")
    }

    fun guardar(clave: String, texto: String) {
        try {
            archivo(clave).writeText(texto)
        } catch (e: Exception) {
            // Si no se puede guardar no pasa nada: la app sigue funcionando
        }
    }

    // Regresa el texto guardado, o null si no hay nada guardado de esa arma
    fun leer(clave: String): String? {
        return try {
            val f = archivo(clave)
            if (f.exists()) f.readText() else null
        } catch (e: Exception) {
            null
        }
    }
}
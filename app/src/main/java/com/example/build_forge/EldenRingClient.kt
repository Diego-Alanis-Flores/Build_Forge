package com.example.build_forge

import org.json.JSONArray
import org.json.JSONObject

// Estadísticas reales de un arma de Elden Ring que regresa la API
data class StatsEldenApi(
    val nombre: String,
    val categoria: String,
    override val descripcion: String,
    val peso: Double,
    val ataque: Map<String, Int>,        // Físico, Mágico, Fuego, Rayo, Sagrado, Crítico
    val defensa: Map<String, Int>,
    val escalado: Map<String, String>,   // Str -> "D", Dex -> "C"
    val requisitos: Map<String, Int>,    // Str -> 11, Dex -> 15
    override val desdeCache: Boolean = false      // true = datos guardados (no había internet)
) : StatsBase

// La API manda los nombres abreviados en inglés (Phy, Mag, Fire, Ligt, Holy, Crit).
// Aquí se pasan a español para que toda la app use los mismos nombres.
fun tipoAtaque(nombre: String): String {
    val n = nombre.lowercase().trim()
    return when {
        n.startsWith("phy") -> "Físico"
        n.startsWith("mag") -> "Mágico"
        n.startsWith("fire") -> "Fuego"
        n.startsWith("lig") -> "Rayo"
        n.startsWith("hol") -> "Sagrado"
        n.startsWith("crit") -> "Crítico"
        n.startsWith("boost") || n.startsWith("bst") -> "Impulso"
        else -> nombre
    }
}

// Convierte un JSONArray (que puede ser null) en una lista de objetos
private fun JSONArray?.objetos(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

class EldenRingClient(
    private val baseUrl: String = "https://eldenring.fanapis.com",
    private val cache: CacheApi? = null
) {

    /// GET /api/weapons?name=Uchigatana   (los escudos están en /api/shields)
    // Si hay internet pide la respuesta; si no, usa la última que se guardó
    fun buscarStats(nombreIngles: String, escudo: Boolean = false): StatsEldenApi {
        val ruta = if (escudo) "shields" else "weapons"
        val clave = (if (escudo) "elden_escudo_" else "elden_") + nombreIngles.trim()
        val (texto, guardado) = cache.pedirConRespaldo(clave) {
            Http.get("$baseUrl/api/$ruta?name=${Http.codificar(nombreIngles)}")
        }
        val data = JSONObject(texto).optJSONArray("data")
        if (data == null || data.length() == 0) {
            throw Exception("No se encontró \"$nombreIngles\" en la API")
        }
        // La API busca por parte del nombre: si hay uno idéntico, se queda con ese
        val exacto = data.objetos().firstOrNull { it.optString("name").equals(nombreIngles, ignoreCase = true) }
        return desdeJson(exacto ?: data.getJSONObject(0), guardado)
    }

    // Lista [{name, amount}] -> mapa con nombres ya traducidos
    private fun aMapa(arr: JSONArray?): Map<String, Int> =
        arr.objetos().associate { tipoAtaque(it.optString("name")) to it.optInt("amount", 0) }

    // El ataque siempre trae los 6 tipos (los que la API no manda valen 0)
    private fun ataqueCompleto(arr: JSONArray?): Map<String, Int> {
        val crudo = aMapa(arr)
        return listOf("Físico", "Mágico", "Fuego", "Rayo", "Sagrado", "Crítico")
            .associateWith { crudo[it] ?: 0 }
    }

    // Convierte el JSON de un arma a StatsEldenApi
    private fun desdeJson(j: JSONObject, desdeCache: Boolean) = StatsEldenApi(
        nombre = j.optString("name"),
        categoria = j.optString("category", "-"),
        descripcion = j.optString("description", ""),
        peso = j.optDouble("weight", 0.0),
        ataque = ataqueCompleto(j.optJSONArray("attack")),
        defensa = aMapa(j.optJSONArray("defence")),
        escalado = j.optJSONArray("scalesWith").objetos()
            .associate { it.optString("name") to it.optString("scaling", "-") },
        // Requisitos: Str, Dex, Int, Fai, Arc (se dejan como los manda la API)
        requisitos = j.optJSONArray("requiredAttributes").objetos()
            .associate { it.optString("name") to it.optInt("amount", 0) },
        desdeCache = desdeCache
    )
}
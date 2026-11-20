package com.example.build_forge

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

// Estadísticas reales de un arma de Elden Ring que regresa la API
data class StatsEldenApi(
    val nombre: String,
    val categoria: String,
    val descripcion: String,
    val peso: Double,
    val ataque: Map<String, Int>,        // Físico, Mágico, Fuego, Rayo, Sagrado, Crítico
    val defensa: Map<String, Int>,
    val escalado: Map<String, String>,   // Str -> "D", Dex -> "C"
    val requisitos: Map<String, Int>,    // Str -> 11, Dex -> 15
    val desdeCache: Boolean = false      // true = datos guardados (no había internet)
)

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

class EldenRingClient(
    private val baseUrl: String = "https://eldenring.fanapis.com",
    private val cache: CacheApi? = null
) {

    // Método general: todas las peticiones pasan por aquí
    private fun get(path: String): JSONObject {
        val conexion = URL(baseUrl + path).openConnection() as HttpURLConnection
        try {
            conexion.requestMethod = "GET"
            conexion.connectTimeout = 15000
            conexion.readTimeout = 30000
            conexion.setRequestProperty("Accept", "application/json")

            val codigo = conexion.responseCode
            val flujo = if (codigo in 200..299) conexion.inputStream else conexion.errorStream
            val texto = flujo?.bufferedReader()?.use { it.readText() } ?: ""

            if (codigo !in 200..299) {
                throw Exception("Error $codigo: $texto")
            }
            return JSONObject(texto)
        } finally {
            conexion.disconnect()
        }
    }

    // Convierte el texto a formato de URL (espacios -> %20)
    private fun codificar(texto: String): String {
        return URLEncoder.encode(texto, "UTF-8").replace("+", "%20")
    }

    /// GET /api/weapons?name=Uchigatana
    fun buscarStats(nombreIngles: String): StatsEldenApi {
        val clave = "elden_" + nombreIngles.trim()
        // Si hay internet pide la respuesta; si no, usa la última que se guardó
        val (respuesta, guardado) = try {
            Pair(get("/api/weapons?name=${codificar(nombreIngles)}"), false)
        } catch (e: Exception) {
            val texto = cache?.leer(clave) ?: throw e
            Pair(JSONObject(texto), true)
        }
        val data = respuesta.optJSONArray("data")
        if (data == null || data.length() == 0) {
            throw Exception("No se encontró \"$nombreIngles\" en la API")
        }
        if (!guardado) cache?.guardar(clave, respuesta.toString())
        return desdeJson(data.getJSONObject(0), guardado)
    }

    // Lista [{name, amount}] -> mapa con nombres ya traducidos
    private fun aMapa(arr: JSONArray?): Map<String, Int> {
        val mapa = LinkedHashMap<String, Int>()
        if (arr == null) return mapa
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            mapa[tipoAtaque(o.optString("name"))] = o.optInt("amount", 0)
        }
        return mapa
    }

    // El ataque siempre trae los 6 tipos (los que la API no manda valen 0)
    private fun ataqueCompleto(arr: JSONArray?): Map<String, Int> {
        val crudo = aMapa(arr)
        val orden = listOf("Físico", "Mágico", "Fuego", "Rayo", "Sagrado", "Crítico")
        val mapa = LinkedHashMap<String, Int>()
        for (tipo in orden) mapa[tipo] = crudo[tipo] ?: 0
        return mapa
    }

    // Requisitos: Str, Dex, Int, Fai, Arc (se dejan como los manda la API)
    private fun requisitos(arr: JSONArray?): Map<String, Int> {
        val mapa = LinkedHashMap<String, Int>()
        if (arr == null) return mapa
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            mapa[o.optString("name")] = o.optInt("amount", 0)
        }
        return mapa
    }

    // Convierte el JSON de un arma a StatsEldenApi
    private fun desdeJson(j: JSONObject, desdeCache: Boolean): StatsEldenApi {
        val escalado = LinkedHashMap<String, String>()
        val arr = j.optJSONArray("scalesWith")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                escalado[o.optString("name")] = o.optString("scaling", "-")
            }
        }
        return StatsEldenApi(
            nombre = j.optString("name"),
            categoria = j.optString("category", "-"),
            descripcion = j.optString("description", ""),
            peso = j.optDouble("weight", 0.0),
            ataque = ataqueCompleto(j.optJSONArray("attack")),
            defensa = aMapa(j.optJSONArray("defence")),
            escalado = escalado,
            requisitos = requisitos(j.optJSONArray("requiredAttributes")),
            desdeCache = desdeCache
        )
    }
}
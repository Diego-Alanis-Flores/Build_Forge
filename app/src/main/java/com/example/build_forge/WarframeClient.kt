package com.example.build_forge

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

// Estadísticas reales que regresa la API de Warframe
data class StatsApi(
    val nombre: String,
    val tipo: String,
    val descripcion: String,
    val dano: Double,
    val cadencia: Double,
    val critProb: Double,
    val critMult: Double,
    val precision: Double,
    val cargador: Int,
    val multidisparo: Double,
    val maestria: Int,
    val desdeCache: Boolean = false   // true = datos guardados (no había internet)
)

class WarframeClient(
    private val baseUrl: String = "https://api.warframestat.us",
    private val cache: CacheApi? = null
) {

    // Método general: todas las peticiones pasan por aquí
    private fun sendRequest(method: String, path: String): Any {
        val conexion = URL(baseUrl + path).openConnection() as HttpURLConnection
        try {
            conexion.requestMethod = method
            conexion.connectTimeout = 15000
            conexion.readTimeout = 30000
            conexion.setRequestProperty("Accept", "application/json")

            val codigo = conexion.responseCode
            val flujo = if (codigo in 200..299) conexion.inputStream else conexion.errorStream
            val texto = flujo?.bufferedReader()?.use { it.readText() } ?: ""

            if (codigo !in 200..299) {
                throw Exception("Error $codigo: $texto")
            }

            // Regresa un JSONObject o un JSONArray según lo que mande la API
            return JSONTokener(texto).nextValue()
        } finally {
            conexion.disconnect()
        }
    }

    // Convierte el texto a formato de URL (espacios -> %20)
    private fun codificar(texto: String): String {
        return URLEncoder.encode(texto, "UTF-8").replace("+", "%20")
    }

    /// GET /weapons  (todas las armas, es una lista grande)
    fun getWeapons(): JSONArray {
        return sendRequest("GET", "/weapons") as JSONArray
    }

    /// GET /weapons/{query}  (el arma que más se parezca al nombre)
    fun getWeapon(nombre: String): JSONObject {
        return sendRequest("GET", "/weapons/${codificar(nombre)}") as JSONObject
    }

    /// GET /weapons/search/{query}  (todas las armas que coincidan)
    fun searchWeapons(texto: String): JSONArray {
        return sendRequest("GET", "/weapons/search/${codificar(texto)}") as JSONArray
    }

    /// GET /warframes  (todos los warframes)
    fun getWarframes(): JSONArray {
        return sendRequest("GET", "/warframes") as JSONArray
    }

    // Convierte el JSON de un arma a StatsApi
    fun statsDesdeJson(j: JSONObject, nombre: String): StatsApi {
        return StatsApi(
            nombre = j.optString("name", nombre),
            tipo = j.optString("type", "-"),
            descripcion = j.optString("description", ""),
            dano = j.optDouble("totalDamage", 0.0),
            cadencia = j.optDouble("fireRate", 0.0),
            critProb = j.optDouble("criticalChance", 0.0),
            critMult = j.optDouble("criticalMultiplier", 0.0),
            precision = j.optDouble("accuracy", 0.0),
            cargador = j.optInt("magazineSize", 0),
            multidisparo = j.optDouble("multishot", 0.0),
            maestria = j.optInt("masteryReq", 0)
        )
    }

    // Pide un arma y la convierte a StatsApi (lo que usa la pantalla de detalle)
    // Si hay internet, guarda la respuesta; si no, usa la última que se guardó
    fun buscarStats(nombre: String): StatsApi {
        val clave = "warframe_" + nombre.trim()
        return try {
            val json = getWeapon(nombre)
            cache?.guardar(clave, json.toString())
            statsDesdeJson(json, nombre)
        } catch (e: Exception) {
            val guardado = cache?.leer(clave) ?: throw e
            statsDesdeJson(JSONObject(guardado), nombre).copy(desdeCache = true)
        }
    }
}
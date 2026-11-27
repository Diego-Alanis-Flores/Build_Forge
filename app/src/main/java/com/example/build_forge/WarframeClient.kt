package com.example.build_forge

import org.json.JSONArray
import org.json.JSONObject

// Estadísticas reales que regresa la API de Warframe
data class StatsApi(
    val nombre: String,
    val tipo: String,
    override val descripcion: String,
    val dano: Double,
    val cadencia: Double,
    val critProb: Double,
    val critMult: Double,
    val precision: Double,
    val cargador: Int,
    val multidisparo: Double,
    val maestria: Int,
    override val desdeCache: Boolean = false   // true = datos guardados (no había internet)
) : StatsBase

class WarframeClient(
    private val baseUrl: String = "https://api.warframestat.us",
    private val cache: CacheApi? = null
) {

    /// GET /weapons  (todas las armas, es una lista grande)
    fun getWeapons() = JSONArray(Http.get("$baseUrl/weapons"))

    /// GET /weapons/{query}  (el arma que más se parezca al nombre)
    fun getWeapon(nombre: String) = JSONObject(Http.get("$baseUrl/weapons/${Http.codificar(nombre)}"))

    /// GET /weapons/search/{query}  (todas las armas que coincidan)
    fun searchWeapons(texto: String) = JSONArray(Http.get("$baseUrl/weapons/search/${Http.codificar(texto)}"))

    /// GET /warframes  (todos los warframes)
    fun getWarframes() = JSONArray(Http.get("$baseUrl/warframes"))

    // Convierte el JSON de un arma a StatsApi
    fun statsDesdeJson(j: JSONObject, nombre: String) = StatsApi(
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

    // Pide un arma y la convierte a StatsApi (lo que usa la pantalla de detalle)
    // Si hay internet, guarda la respuesta; si no, usa la última que se guardó
    fun buscarStats(nombre: String): StatsApi {
        val (texto, guardado) = cache.pedirConRespaldo("warframe_" + nombre.trim()) {
            Http.get("$baseUrl/weapons/${Http.codificar(nombre)}")
        }
        return statsDesdeJson(JSONObject(texto), nombre).copy(desdeCache = guardado)
    }
}
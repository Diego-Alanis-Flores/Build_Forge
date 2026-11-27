package com.example.build_forge

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

// Lee los catálogos que están en app/src/main/assets (generados desde Build_Forge_Catalogo.xlsx):
//   catalogo.json       -> todas las armas de cada videojuego + sus límites
//   mods_warframe.json  -> mods de Warframe con sus números reales (al rango máximo)
// Si algún archivo falta o está mal, la app usa la lista corta de ejemplo (Modelo.kt) y no se cae.

private fun Context.leerAsset(nombre: String) = assets.open(nombre).bufferedReader().use { it.readText() }

private fun JSONArray.objetos() = (0 until length()).map { getJSONObject(it) }

// Cuántas mejoras (mods) se pueden poner a la vez en cada juego
private fun maxMejorasDe(juego: String) = when (juego) {
    "Warframe" -> 8      // 8 ranuras de mod por arma
    else -> 5
}

fun cargarCatalogo(context: Context): List<Videojuego> = try {
    JSONObject(context.leerAsset("catalogo.json")).getJSONArray("juegos").objetos().map { j ->
        val nombre = j.getString("nombre")
        Videojuego(
            nombre = nombre,
            armas = j.getJSONArray("armas").objetos().map { armaDesdeJson(nombre, it) },
            maxMejoras = maxMejorasDe(nombre),
            nota = j.optJSONObject("limites")?.optString("nota").orEmpty()
        )
    }
} catch (e: Exception) {
    Log.e("CATALOGO", "No se pudo leer catalogo.json", e)   // búscalo en Logcat con el filtro CATALOGO
    videojuegosEjemplo
}

// Un renglón corto con lo más útil de cada arma para la lista
private fun armaDesdeJson(juego: String, a: JSONObject): Arma {
    val detalle = when (juego) {
        "Warframe" -> "Maestría ${a.optInt("r")}" + if (a.optBoolean("p")) " · Prime" else ""
        "Elden Ring" -> a.optString("req").takeIf { it.isNotEmpty() && it != "null" }?.let { "Req: $it" } ?: ""
        else -> a.optJSONObject("max")?.let { m ->
            val tope = m.keys().asSequence().maxOfOrNull { m.getInt(it) }
            if (tope == null) "" else "Mejora hasta +$tope · ${m.length()} caminos"
        } ?: ""
    }
    return Arma(
        nombre = a.getString("n"),
        tipo = a.optString("t"),
        base = Estadisticas(0, 0, 0, 0, 0),   // en estos juegos las estadísticas reales llegan de la API
        mejoras = emptyList(),
        nombreApi = a.optString("api", a.getString("n")),
        grupo = a.optString("g"),
        detalle = detalle
    )
}

fun cargarModsWarframe(context: Context): List<ModWarframe> = try {
    JSONObject(context.leerAsset("mods_warframe.json")).getJSONArray("mods").objetos().map { m ->
        val v = m.getJSONObject("v")
        ModWarframe(
            nombre = m.getString("n"),
            dano = v.optDouble("dano", 0.0),
            cadencia = v.optDouble("cadencia", 0.0),
            critProb = v.optDouble("critProb", 0.0),
            critMult = v.optDouble("critMult", 0.0),
            multidisparo = v.optDouble("multidisparo", 0.0),
            cargador = v.optDouble("cargador", 0.0),
            tipoMod = m.optString("tipo"),
            compat = m.optString("compat"),
            rangoMax = m.optInt("max"),
            efecto = m.optString("e"),
            familia = m.optString("f", m.getString("n"))
        )
    }
} catch (e: Exception) {
    Log.e("CATALOGO", "No se pudo leer mods_warframe.json", e)
    modsWarframe
}

// Dos mods de la misma familia no se pueden poner juntos (Serration y Amalgam Serration, por ejemplo)
fun ModWarframe.chocaCon(otro: ModWarframe) = this != otro && familia == otro.familia
fun ModElden.chocaCon(otro: ModElden) = this != otro && familia == otro.familia

// Deja solo los mods que sí se pueden poner en esa arma (por su tipo o porque es exclusivo de ella)
fun modsCompatibles(arma: Arma, mods: List<ModWarframe>): List<ModWarframe> {
    val etiquetas = when (arma.tipo) {
        "Rifle" -> setOf("Rifle", "Assault Rifle", "PRIMARY")
        "Sniper" -> setOf("Rifle", "Sniper", "PRIMARY")
        "Bow" -> setOf("Bow", "PRIMARY")
        "Shotgun" -> setOf("Shotgun", "PRIMARY")
        "Launcher" -> setOf("PRIMARY")
        "Pistol", "Dual Pistols", "Throwing" -> setOf("Pistol")
        "Melee" -> setOf("Melee")
        "Arch-Gun" -> setOf("Archgun")
        "Arch-Melee" -> setOf("Archmelee")
        else -> emptySet()
    }
    // Los mods exclusivos de un arma también sirven para sus variantes (Grakata -> Grakata Prime)
    fun esDeEstaArma(c: String) = arma.nombre.equals(c, true) ||
            arma.nombre.startsWith("$c ", true) || arma.nombre.endsWith(" $c", true)
    return mods.filter { it.compat in etiquetas || esDeEstaArma(it.compat) }
        .ifEmpty { mods }
}
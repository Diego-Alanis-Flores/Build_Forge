package com.example.build_forge

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// Un nivel de mejora de un camino (por ejemplo Cristal +5) con el daño y escalado que da
data class NivelSouls(
    val nivel: Int,
    val dano: Map<String, Int>,          // Físico, Mágico, Rayo, Fuego
    val escalado: Map<String, String>    // Fue -> "C", Des -> "D"
)

// Estadísticas reales de un arma de Dark Souls que regresa la API
data class StatsSoulsApi(
    val nombre: String,
    val tipo: String,
    val descripcion: String,
    val peso: Double,
    val durabilidad: Int,
    val estabilidad: Int,
    val critico: Int,
    val dano: Map<String, Int>,          // daño del arma sin mejorar
    val escalado: Map<String, String>,
    val requisitos: Map<String, Int>,    // Fue, Des, Int, Fe
    val mejoras: Map<String, List<NivelSouls>>,  // camino -> niveles (+0, +1, ...)
    val desdeCache: Boolean = false              // true = datos guardados (no había internet)
)

// Nombre bonito en español de cada camino de mejora
fun nombreCaminoSouls(camino: String): String = when (camino) {
    "standard" -> "Estándar"
    "crystal" -> "Cristal"
    "raw" -> "Crudo"
    "magic" -> "Mágico"
    "enchanted" -> "Encantado"
    "divine" -> "Divino"
    "occult" -> "Oculto"
    "fire" -> "Fuego"
    "chaos" -> "Caos"
    "lightning" -> "Rayo"
    else -> camino.replaceFirstChar { it.uppercase() }
}

// API estática de armas de Dark Souls (alojada en GitHub Pages)
class DarkSoulsClient(
    private val baseUrl: String = "https://jgalat.github.io/ds-weapons-api",
    private val cache: CacheApi? = null
) {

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
                throw Exception("Error $codigo al pedir $path")
            }
            return JSONObject(texto)
        } finally {
            conexion.disconnect()
        }
    }

    /// GET /weapon/{slug}/  (por ejemplo "zweihander" o "short-bow")
    // Si hay internet, guarda la respuesta; si no, usa la última que se guardó
    fun buscarStats(slug: String): StatsSoulsApi {
        val clave = "souls_$slug"
        val (json, guardado) = try {
            val nuevo = get("/weapon/$slug/")
            cache?.guardar(clave, nuevo.toString())
            Pair(nuevo, false)
        } catch (e: Exception) {
            val texto = cache?.leer(clave) ?: throw e
            Pair(JSONObject(texto), true)
        }
        return desdeJson(json, guardado)
    }

    private val tiposDano = listOf(
        "physical" to "Físico", "magic" to "Mágico", "lightning" to "Rayo", "fire" to "Fuego"
    )
    private val atributos = listOf(
        "strength" to "Fue", "dexterity" to "Des", "intelligence" to "Int", "faith" to "Fe"
    )

    private fun leerDano(o: JSONObject?): Map<String, Int> {
        val mapa = LinkedHashMap<String, Int>()
        for ((llave, nombre) in tiposDano) mapa[nombre] = o?.optInt(llave, 0) ?: 0
        return mapa
    }

    // Solo guarda los atributos con escalado (la API manda null en los demás)
    private fun leerEscalado(o: JSONObject?): Map<String, String> {
        val mapa = LinkedHashMap<String, String>()
        if (o == null) return mapa
        for ((llave, nombre) in atributos) {
            if (!o.isNull(llave) && o.has(llave)) mapa[nombre] = o.optString(llave)
        }
        return mapa
    }

    private fun leerRequisitos(o: JSONObject?): Map<String, Int> {
        val mapa = LinkedHashMap<String, Int>()
        for ((llave, nombre) in atributos) mapa[nombre] = o?.optInt(llave, 0) ?: 0
        return mapa
    }

    private fun leerMejoras(up: JSONObject?): Map<String, List<NivelSouls>> {
        val resultado = LinkedHashMap<String, List<NivelSouls>>()
        if (up == null) return resultado
        val orden = listOf(
            "standard", "crystal", "raw", "magic", "enchanted",
            "divine", "occult", "fire", "chaos", "lightning"
        )
        val llaves = orden.filter { up.has(it) } + up.keys().asSequence().filter { it !in orden }
        for (camino in llaves) {
            val niveles = up.optJSONObject(camino) ?: continue
            val lista = mutableListOf<NivelSouls>()
            val etiquetas = niveles.keys()
            while (etiquetas.hasNext()) {
                val etiqueta = etiquetas.next()               // "+5"
                val numero = etiqueta.removePrefix("+").toIntOrNull() ?: continue
                val datos = niveles.optJSONObject(etiqueta) ?: continue
                lista.add(
                    NivelSouls(
                        nivel = numero,
                        dano = leerDano(datos.optJSONObject("damage")),
                        escalado = leerEscalado(datos.optJSONObject("bonus"))
                    )
                )
            }
            if (lista.isNotEmpty()) resultado[camino] = lista.sortedBy { it.nivel }
        }
        return resultado
    }

    private fun desdeJson(j: JSONObject, desdeCache: Boolean): StatsSoulsApi {
        return StatsSoulsApi(
            nombre = j.optString("name"),
            tipo = j.optString("weapon_type", "-").replace("-", " "),
            descripcion = j.optString("description", ""),
            peso = j.optDouble("weight", 0.0),
            durabilidad = j.optInt("durability", 0),
            estabilidad = j.optInt("stability", 0),
            critico = j.optInt("critical", 0),
            dano = leerDano(j.optJSONObject("damage")),
            escalado = leerEscalado(j.optJSONObject("bonus")),
            requisitos = leerRequisitos(j.optJSONObject("requirements")),
            mejoras = leerMejoras(j.optJSONObject("upgrades")),
            desdeCache = desdeCache
        )
    }
}
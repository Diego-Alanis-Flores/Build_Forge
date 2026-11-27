package com.example.build_forge

import org.json.JSONObject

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
    override val descripcion: String,
    val peso: Double,
    val durabilidad: Int,
    val estabilidad: Int,
    val critico: Int,
    val dano: Map<String, Int>,          // daño del arma sin mejorar
    val escalado: Map<String, String>,
    val requisitos: Map<String, Int>,    // Fue, Des, Int, Fe
    val mejoras: Map<String, List<NivelSouls>>,  // camino -> niveles (+0, +1, ...)
    override val desdeCache: Boolean = false     // true = datos guardados (no había internet)
) : StatsBase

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

private val tiposDano = listOf(
    "physical" to "Físico", "magic" to "Mágico", "lightning" to "Rayo", "fire" to "Fuego"
)
private val atributos = listOf(
    "strength" to "Fue", "dexterity" to "Des", "intelligence" to "Int", "faith" to "Fe"
)
private val ordenCaminos = listOf(
    "standard", "crystal", "raw", "magic", "enchanted",
    "divine", "occult", "fire", "chaos", "lightning"
)

// API estática de armas de Dark Souls (alojada en GitHub Pages)
class DarkSoulsClient(
    private val baseUrl: String = "https://jgalat.github.io/ds-weapons-api",
    private val cache: CacheApi? = null
) {

    /// GET /weapon/{slug}/  (por ejemplo "zweihander" o "short-bow")
    // Si hay internet, guarda la respuesta; si no, usa la última que se guardó
    fun buscarStats(slug: String): StatsSoulsApi {
        val (texto, guardado) = cache.pedirConRespaldo("souls_$slug") {
            Http.get("$baseUrl/weapon/$slug/")
        }
        return desdeJson(JSONObject(texto), guardado)
    }

    private fun leerDano(o: JSONObject?): Map<String, Int> =
        tiposDano.associate { (llave, nombre) -> nombre to (o?.optInt(llave, 0) ?: 0) }

    private fun leerRequisitos(o: JSONObject?): Map<String, Int> =
        atributos.associate { (llave, nombre) -> nombre to (o?.optInt(llave, 0) ?: 0) }

    // Solo guarda los atributos con escalado (la API manda null en los demás)
    private fun leerEscalado(o: JSONObject?): Map<String, String> =
        if (o == null) emptyMap()
        else atributos.filter { !o.isNull(it.first) }.associate { (llave, nombre) -> nombre to o.optString(llave) }

    private fun leerMejoras(up: JSONObject?): Map<String, List<NivelSouls>> {
        if (up == null) return emptyMap()
        val resultado = LinkedHashMap<String, List<NivelSouls>>()
        val caminos = ordenCaminos.filter { up.has(it) } + up.keys().asSequence().filter { it !in ordenCaminos }
        for (camino in caminos) {
            val niveles = up.optJSONObject(camino) ?: continue
            val lista = niveles.keys().asSequence().mapNotNull { etiqueta ->   // etiqueta = "+5"
                val numero = etiqueta.removePrefix("+").toIntOrNull() ?: return@mapNotNull null
                val datos = niveles.optJSONObject(etiqueta) ?: return@mapNotNull null
                NivelSouls(
                    nivel = numero,
                    dano = leerDano(datos.optJSONObject("damage")),
                    escalado = leerEscalado(datos.optJSONObject("bonus"))
                )
            }.sortedBy { it.nivel }.toList()
            if (lista.isNotEmpty()) resultado[camino] = lista
        }
        return resultado
    }

    private fun desdeJson(j: JSONObject, desdeCache: Boolean) = StatsSoulsApi(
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
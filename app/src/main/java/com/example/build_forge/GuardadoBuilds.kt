package com.example.build_forge

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

// Guarda las builds de cada usuario en su propio archivo (carpeta privada de la app).
// Cada usuario tiene el suyo: "usuarios.json" dice quién es quién y aquí se guardan sus builds.
// Sobrevive aunque cierres la app. Si un archivo está dañado, ese usuario empieza sin builds y la app no se cae.
class AlmacenBuilds(private val carpeta: File) {

    init {
        carpeta.mkdirs()
    }

    // El nombre del archivo sale del usuario (en hexadecimal para que no haya caracteres raros ni choques):
    // "Diego" y "diego" son el mismo usuario, así que comparten archivo
    private fun archivo(usuario: String) =
        File(carpeta, usuario.trim().lowercase().toByteArray().joinToString("") { "%02x".format(it) } + ".json")

    fun guardar(usuario: String, builds: List<Build>, videojuegos: List<Videojuego>) {
        runCatching {
            val arreglo = JSONArray()
            builds.forEach { b -> aJson(b, videojuegos)?.let { arreglo.put(it) } }
            val destino = archivo(usuario)
            val temporal = File(carpeta, destino.name + ".tmp")
            temporal.writeText(arreglo.toString())   // primero a un temporal, para no dejar un archivo a medias
            if (!temporal.renameTo(destino)) {
                destino.writeText(arreglo.toString())
                temporal.delete()
            }
        }
    }

    fun leer(usuario: String, videojuegos: List<Videojuego>): List<Build> = runCatching {
        val f = archivo(usuario)
        if (!f.exists()) return@runCatching emptyList<Build>()
        val arreglo = JSONArray(f.readText())
        (0 until arreglo.length()).mapNotNull { runCatching { desdeJson(arreglo.getJSONObject(it), videojuegos) }.getOrNull() }
    }.getOrDefault(emptyList())

    // ---------- Build -> JSON ----------

    private fun aJson(b: Build, videojuegos: List<Videojuego>): JSONObject? {
        // Se guarda el juego para encontrar el arma otra vez en el catálogo (hay nombres repetidos entre juegos)
        val juego = videojuegos.firstOrNull { b.arma in it.armas }?.nombre ?: return null
        return JSONObject()
            .put("nombre", b.nombre)
            .put("juego", juego)
            .put("arma", JSONObject().put("n", b.arma.nombre).put("api", b.arma.nombreApi).put("g", b.arma.grupo))
            .put("mejoras", JSONArray().also { a -> b.mejoras.forEach { a.put(mejoraAJson(it)) } })
            .put("mods", JSONArray().also { a -> b.mods.forEach { a.put(modAJson(it)) } })
            .put("modsElden", JSONArray().also { a -> b.modsElden.forEach { a.put(modEldenAJson(it)) } })
            .apply {
                b.statsFinal?.let { put("statsFinal", statsApiAJson(it)) }
                b.statsEldenFinal?.let { put("statsEldenFinal", statsEldenAJson(it)) }
                b.soulsCamino?.let { put("soulsCamino", it) }
                put("soulsNivel", b.soulsNivel)
                put("soulsDano", mapaAJson(b.soulsDano))
            }
    }

    private fun mapaAJson(m: Map<String, Any>) = JSONObject().also { o -> m.forEach { (k, v) -> o.put(k, v) } }

    private fun mejoraAJson(m: Mejora) = JSONObject().put("n", m.nombre).put(
        "c", JSONObject().put("dano", m.cambio.dano).put("cadencia", m.cambio.cadencia)
            .put("alcance", m.cambio.alcance).put("movilidad", m.cambio.movilidad).put("control", m.cambio.control)
    )

    private fun modAJson(m: ModWarframe) = JSONObject()
        .put("n", m.nombre).put("dano", m.dano).put("cadencia", m.cadencia).put("critProb", m.critProb)
        .put("critMult", m.critMult).put("multidisparo", m.multidisparo).put("cargador", m.cargador)
        .put("tipo", m.tipoMod).put("compat", m.compat).put("max", m.rangoMax).put("e", m.efecto)
        .put("f", m.familia).put("rango", m.rango)

    private fun modEldenAJson(m: ModElden) = JSONObject()
        .put("n", m.nombre).put("fisico", m.fisico).put("magico", m.magico)
        .put("fuego", m.fuego).put("rayo", m.rayo).put("sagrado", m.sagrado)

    private fun statsApiAJson(s: StatsApi) = JSONObject()
        .put("nombre", s.nombre).put("tipo", s.tipo).put("descripcion", s.descripcion).put("dano", s.dano)
        .put("cadencia", s.cadencia).put("critProb", s.critProb).put("critMult", s.critMult)
        .put("precision", s.precision).put("cargador", s.cargador).put("multidisparo", s.multidisparo)
        .put("maestria", s.maestria)

    private fun statsEldenAJson(s: StatsEldenApi) = JSONObject()
        .put("nombre", s.nombre).put("categoria", s.categoria).put("descripcion", s.descripcion)
        .put("peso", s.peso).put("ataque", mapaAJson(s.ataque)).put("defensa", mapaAJson(s.defensa))
        .put("escalado", mapaAJson(s.escalado)).put("requisitos", mapaAJson(s.requisitos))

    // ---------- JSON -> Build ----------

    private fun desdeJson(j: JSONObject, videojuegos: List<Videojuego>): Build? {
        val a = j.getJSONObject("arma")
        // El arma tiene que ser la misma del catálogo (así "editar build" sigue funcionando)
        val arma = videojuegos.firstOrNull { it.nombre == j.getString("juego") }?.armas?.firstOrNull {
            it.nombre == a.getString("n") && it.nombreApi == a.getString("api") && it.grupo == a.optString("g")
        } ?: return null
        return Build(
            nombre = j.getString("nombre"),
            arma = arma,
            mejoras = j.optJSONArray("mejoras").objetos().map { mejoraDesdeJson(it) },
            mods = j.optJSONArray("mods").objetos().map { modDesdeJson(it) },
            statsFinal = j.optJSONObject("statsFinal")?.let { statsApiDesdeJson(it) },
            modsElden = j.optJSONArray("modsElden").objetos().map { modEldenDesdeJson(it) },
            statsEldenFinal = j.optJSONObject("statsEldenFinal")?.let { statsEldenDesdeJson(it) },
            soulsCamino = if (j.has("soulsCamino")) j.getString("soulsCamino") else null,
            soulsNivel = j.optInt("soulsNivel", 0),
            soulsDano = mapaInt(j.optJSONObject("soulsDano"))
        )
    }

    private fun JSONArray?.objetos(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun mapaInt(o: JSONObject?): Map<String, Int> =
        if (o == null) emptyMap() else o.keys().asSequence().associateWith { o.getInt(it) }

    private fun mapaTexto(o: JSONObject?): Map<String, String> =
        if (o == null) emptyMap() else o.keys().asSequence().associateWith { o.getString(it) }

    private fun mejoraDesdeJson(j: JSONObject): Mejora {
        val c = j.getJSONObject("c")
        return Mejora(
            j.getString("n"),
            Estadisticas(c.getInt("dano"), c.getInt("cadencia"), c.getInt("alcance"), c.getInt("movilidad"), c.getInt("control"))
        )
    }

    private fun modDesdeJson(j: JSONObject) = ModWarframe(
        nombre = j.getString("n"),
        dano = j.optDouble("dano", 0.0),
        cadencia = j.optDouble("cadencia", 0.0),
        critProb = j.optDouble("critProb", 0.0),
        critMult = j.optDouble("critMult", 0.0),
        multidisparo = j.optDouble("multidisparo", 0.0),
        cargador = j.optDouble("cargador", 0.0),
        tipoMod = j.optString("tipo"),
        compat = j.optString("compat"),
        rangoMax = j.optInt("max"),
        efecto = j.optString("e"),
        familia = j.optString("f", j.getString("n")),
        rango = j.optInt("rango", j.optInt("max"))
    )

    private fun modEldenDesdeJson(j: JSONObject) = ModElden(
        nombre = j.getString("n"),
        fisico = j.optInt("fisico"), magico = j.optInt("magico"), fuego = j.optInt("fuego"),
        rayo = j.optInt("rayo"), sagrado = j.optInt("sagrado")
    )

    private fun statsApiDesdeJson(j: JSONObject) = StatsApi(
        nombre = j.optString("nombre"), tipo = j.optString("tipo", "-"), descripcion = j.optString("descripcion"),
        dano = j.optDouble("dano"), cadencia = j.optDouble("cadencia"), critProb = j.optDouble("critProb"),
        critMult = j.optDouble("critMult"), precision = j.optDouble("precision"), cargador = j.optInt("cargador"),
        multidisparo = j.optDouble("multidisparo"), maestria = j.optInt("maestria")
    )

    private fun statsEldenDesdeJson(j: JSONObject) = StatsEldenApi(
        nombre = j.optString("nombre"), categoria = j.optString("categoria", "-"), descripcion = j.optString("descripcion"),
        peso = j.optDouble("peso"), ataque = mapaInt(j.optJSONObject("ataque")), defensa = mapaInt(j.optJSONObject("defensa")),
        escalado = mapaTexto(j.optJSONObject("escalado")), requisitos = mapaInt(j.optJSONObject("requisitos"))
    )
}
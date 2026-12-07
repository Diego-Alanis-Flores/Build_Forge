package com.example.build_forge

import androidx.compose.runtime.Immutable

// ---------- PANTALLAS ----------
enum class Pantalla { BIENVENIDA, REGISTRO, VIDEOJUEGOS, ARMAS, DETALLE, BUILD, MIS_BUILDS, AJUSTES }

// ---------- MODEL (datos de ejemplo, luego se cambian por Room) ----------

// Lo que tienen en común las estadísticas de las 3 APIs (así la pantalla las trata igual)
interface StatsBase {
    val descripcion: String
    val desdeCache: Boolean
}

@Immutable
data class Estadisticas(
    val dano: Int,
    val cadencia: Int,
    val alcance: Int,
    val movilidad: Int,
    val control: Int
)

// "cambio" es cuánto suma o resta la mejora a cada estadística
@Immutable
data class Mejora(val nombre: String, val cambio: Estadisticas)

// "nombreApi" es el nombre que se manda a la API (en inglés). Si no se pone, usa "nombre"
@Immutable
data class Arma(
    val nombre: String,
    val tipo: String,
    val base: Estadisticas,
    val mejoras: List<Mejora>,
    val nombreApi: String = nombre,
    val grupo: String = "",     // Primaria, Secundaria, Arma, Escudo... (para filtrar la lista)
    val detalle: String = ""    // renglón corto del catálogo: maestría, requisitos, nivel máximo...
)

// "maxMejoras" es el límite de mejoras a la vez; "nota" explica los límites del juego
@Immutable
data class Videojuego(
    val nombre: String,
    val armas: List<Arma>,
    val maxMejoras: Int = 5,
    val nota: String = ""
)

// Mod de Warframe: los números son porcentajes que suben las estadísticas REALES de la API
// (165.0 = +165%). Solo se llenan las estadísticas que el mod modifica.
@Immutable
data class ModWarframe(
    val nombre: String,
    val dano: Double = 0.0,
    val cadencia: Double = 0.0,
    val critProb: Double = 0.0,
    val critMult: Double = 0.0,
    val multidisparo: Double = 0.0,
    val cargador: Double = 0.0,
    val tipoMod: String = "",   // del catálogo: Primary Mod, Melee Mod...
    val compat: String = "",    // del catálogo: a qué tipo de arma (o arma) se puede poner
    val rangoMax: Int = 0,      // rango máximo del mod (los números ya son a este rango)
    val efecto: String = "",    // texto del efecto, como viene en el catálogo (en inglés)
    val familia: String = nombre,  // dos mods de la misma familia no se pueden poner juntos
    val rango: Int = rangoMax      // rango que eligió el usuario (por defecto el máximo)
) {
    // Los números del catálogo son al rango máximo. En el juego el efecto crece parejo con el rango:
    // rango 0 = 1/(máx+1) del efecto, rango máximo = el efecto completo
    val factor: Double
        get() = if (rangoMax <= 0) 1.0 else (rango.coerceIn(0, rangoMax) + 1.0) / (rangoMax + 1.0)

    // Dos mods son el mismo si se llaman igual, aunque tengan distinto rango
    override fun equals(other: Any?) = other is ModWarframe && other.nombre == nombre
    override fun hashCode() = nombre.hashCode()

    // Copia con los números ya ajustados al rango elegido
    fun escalado() = copy(
        dano = dano * factor, cadencia = cadencia * factor, critProb = critProb * factor,
        critMult = critMult * factor, multidisparo = multidisparo * factor, cargador = cargador * factor
    )
}

// Mejora de Elden Ring: los números se SUMAN al ataque real de la API
// (por ejemplo fisico = 60 sube 60 puntos el ataque físico). Pueden ser negativos.
@Immutable
data class ModElden(
    val nombre: String,
    val fisico: Int = 0,
    val magico: Int = 0,
    val fuego: Int = 0,
    val rayo: Int = 0,
    val sagrado: Int = 0
) {
    // Solo se puede poner una afinidad a la vez
    val familia: String get() = if (nombre.startsWith("Afinidad")) "afinidad" else nombre
}

// "mods" y "statsFinal" solo se usan en las builds de Warframe
// "modsElden" y "statsEldenFinal" solo se usan en las builds de Elden Ring
// "soulsCamino", "soulsNivel" y "soulsDano" solo se usan en las builds de Dark Souls
@Immutable
data class Build(
    val nombre: String,
    val arma: Arma,
    val mejoras: List<Mejora>,
    val mods: List<ModWarframe> = emptyList(),
    val statsFinal: StatsApi? = null,
    val modsElden: List<ModElden> = emptyList(),
    val statsEldenFinal: StatsEldenApi? = null,
    val soulsCamino: String? = null,
    val soulsNivel: Int = 0,
    val soulsDano: Map<String, Int> = emptyMap()
)

// ---------- DATOS DE EJEMPLO ----------

private val mejorasComunes = listOf(
    Mejora("Cañón largo", Estadisticas(6, 0, 10, -5, 2)),
    Mejora("Acople vertical", Estadisticas(0, 0, 0, -2, 8)),
    Mejora("Empuñadura", Estadisticas(0, 0, 0, 3, 6)),
    Mejora("Mira óptica", Estadisticas(0, 0, 8, -3, 4)),
    Mejora("Cargador extendido", Estadisticas(2, 3, 0, -4, 0)),
    Mejora("Culata ligera", Estadisticas(0, 0, -3, 8, -2))
)

// Mejoras de Elden Ring (armas cuerpo a cuerpo y arco)
private val mejorasEldenRing = listOf(
    Mejora("Piedra de forja", Estadisticas(8, 0, 0, -2, 0)),
    Mejora("Afinidad afilada", Estadisticas(4, 3, 0, 0, 6)),
    Mejora("Afinidad pesada", Estadisticas(10, -5, 0, -4, -2)),
    Mejora("Ceniza de guerra", Estadisticas(5, 0, 3, -2, 2)),
    Mejora("Talismán de espada", Estadisticas(6, 0, 0, 0, 0)),
    Mejora("Armadura ligera", Estadisticas(0, 0, 0, 10, -2))
)

// Mods de Warframe (valores aproximados a los del juego al máximo rango)
val modsWarframe = listOf(
    ModWarframe("Serration", dano = 165.0),
    ModWarframe("Split Chamber", multidisparo = 90.0),
    ModWarframe("Point Strike", critProb = 150.0),
    ModWarframe("Vital Sense", critMult = 120.0),
    ModWarframe("Speed Trigger", cadencia = 60.0),
    ModWarframe("Magazine Warp", cargador = 30.0)
)

// Mejoras de Elden Ring (valores aproximados a los del juego)
val modsElden = listOf(
    ModElden("Piedra de forja", fisico = 60),
    ModElden("Afinidad afilada", fisico = 20),
    ModElden("Afinidad de magia", fisico = -40, magico = 90),
    ModElden("Afinidad de fuego", fisico = -40, fuego = 90),
    ModElden("Afinidad de rayo", fisico = -40, rayo = 90),
    ModElden("Afinidad sagrada", fisico = -40, sagrado = 90),
    ModElden("Talismán de espada", fisico = 12)
)

val videojuegosEjemplo = listOf(
    Videojuego(
        "Warframe",
        listOf(
            Arma("Braton", "Asalto", Estadisticas(40, 72, 50, 65, 58), mejorasComunes),
            Arma("Soma", "Asalto", Estadisticas(35, 90, 55, 55, 40), mejorasComunes),
            Arma("Lato", "Pistola", Estadisticas(28, 60, 30, 80, 70), mejorasComunes),
            Arma("Lanka", "Francotirador", Estadisticas(95, 10, 98, 25, 35), mejorasComunes)
        )
    ),
    Videojuego(
        "Elden Ring",
        listOf(
            Arma("Espada larga", "Espada", Estadisticas(48, 55, 40, 60, 65), mejorasEldenRing, nombreApi = "Longsword"),
            Arma("Uchigatana", "Katana", Estadisticas(52, 70, 45, 70, 60), mejorasEldenRing),
            Arma("Gran espada", "Espadón", Estadisticas(80, 25, 60, 30, 45), mejorasEldenRing, nombreApi = "Greatsword"),
            Arma("Arco largo", "Arco", Estadisticas(55, 40, 90, 60, 50), mejorasEldenRing, nombreApi = "Longbow")
        )
    ),
    Videojuego(
        "Dark Souls",
        listOf(
            Arma("Espada larga", "Espada", Estadisticas(46, 55, 40, 62, 64), emptyList(), nombreApi = "longsword"),
            Arma("Uchigatana", "Katana", Estadisticas(50, 70, 45, 70, 58), emptyList(), nombreApi = "uchigatana"),
            Arma("Claymore", "Espadón", Estadisticas(70, 30, 58, 35, 50), emptyList(), nombreApi = "claymore"),
            Arma("Zweihander", "Espadón", Estadisticas(85, 22, 62, 28, 42), emptyList(), nombreApi = "zweihander"),
            Arma("Daga", "Daga", Estadisticas(28, 90, 15, 90, 60), emptyList(), nombreApi = "dagger"),
            Arma("Arco corto", "Arco", Estadisticas(40, 50, 85, 65, 55), emptyList(), nombreApi = "short-bow")
        )
    )
)

// ---------- LÓGICA ----------

// Hace las cuentas: suma los cambios de las mejoras a las estadísticas base
object CalculadoraMejoras {
    fun calcular(base: Estadisticas, mejoras: List<Mejora>): Estadisticas {
        // Las estadísticas se quedan entre 0 y 100
        fun total(valor: Int, cambio: (Estadisticas) -> Int) =
            (valor + mejoras.sumOf { cambio(it.cambio) }).coerceIn(0, 100)
        return Estadisticas(
            total(base.dano) { it.dano },
            total(base.cadencia) { it.cadencia },
            total(base.alcance) { it.alcance },
            total(base.movilidad) { it.movilidad },
            total(base.control) { it.control }
        )
    }
}

// Hace las cuentas con los datos reales de la API: cada estadística sube
// según la suma de los porcentajes de los mods elegidos
object CalculadoraWarframe {
    fun calcular(base: StatsApi, mods: List<ModWarframe>): StatsApi {
        fun sube(valor: Double, porcentaje: (ModWarframe) -> Double) =
            valor * (1 + mods.sumOf { porcentaje(it) * it.factor } / 100)
        return base.copy(
            dano = sube(base.dano) { it.dano },
            cadencia = sube(base.cadencia) { it.cadencia },
            critProb = sube(base.critProb) { it.critProb },
            critMult = sube(base.critMult) { it.critMult },
            multidisparo = sube(base.multidisparo) { it.multidisparo },
            cargador = Math.round(sube(base.cargador.toDouble()) { it.cargador }).toInt()
        )
    }
}

// Suma los puntos de las mejoras al ataque real que mandó la API de Elden Ring
object CalculadoraElden {
    fun calcular(base: StatsEldenApi, mods: List<ModElden>): StatsEldenApi {
        val ataque = base.ataque.toMutableMap()
        for (m in mods) {
            mapOf("Físico" to m.fisico, "Mágico" to m.magico, "Fuego" to m.fuego,
                "Rayo" to m.rayo, "Sagrado" to m.sagrado)
                .forEach { (tipo, puntos) -> ataque[tipo] = ((ataque[tipo] ?: 0) + puntos).coerceAtLeast(0) }
        }
        return base.copy(ataque = ataque)
    }
}
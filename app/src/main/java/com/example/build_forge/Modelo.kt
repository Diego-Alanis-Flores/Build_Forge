package com.example.build_forge

// ---------- PANTALLAS ----------
enum class Pantalla { BIENVENIDA, REGISTRO, VIDEOJUEGOS, ARMAS, DETALLE, BUILD, MIS_BUILDS }

// ---------- MODEL (datos de ejemplo, luego se cambian por Room) ----------

data class Estadisticas(
    val dano: Int,
    val cadencia: Int,
    val alcance: Int,
    val movilidad: Int,
    val control: Int
)

// "cambio" es cuánto suma o resta la mejora a cada estadística
data class Mejora(val nombre: String, val cambio: Estadisticas)

// "nombreApi" es el nombre que se manda a la API (en inglés). Si no se pone, usa "nombre"
data class Arma(
    val nombre: String,
    val tipo: String,
    val base: Estadisticas,
    val mejoras: List<Mejora>,
    val nombreApi: String = nombre
)

data class Videojuego(val nombre: String, val armas: List<Arma>)

// Mod de Warframe: los números son porcentajes que suben las estadísticas REALES de la API
// (165.0 = +165%). Solo se llenan las estadísticas que el mod modifica.
data class ModWarframe(
    val nombre: String,
    val dano: Double = 0.0,
    val cadencia: Double = 0.0,
    val critProb: Double = 0.0,
    val critMult: Double = 0.0,
    val multidisparo: Double = 0.0,
    val cargador: Double = 0.0
)

// Mejora de Elden Ring: los números se SUMAN al ataque real de la API
// (por ejemplo fisico = 60 sube 60 puntos el ataque físico). Pueden ser negativos.
data class ModElden(
    val nombre: String,
    val fisico: Int = 0,
    val magico: Int = 0,
    val fuego: Int = 0,
    val rayo: Int = 0,
    val sagrado: Int = 0
)

// "mods" y "statsFinal" solo se usan en las builds de Warframe
// "modsElden" y "statsEldenFinal" solo se usan en las builds de Elden Ring
// "soulsCamino", "soulsNivel" y "soulsDano" solo se usan en las builds de Dark Souls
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
        var dano = base.dano
        var cadencia = base.cadencia
        var alcance = base.alcance
        var movilidad = base.movilidad
        var control = base.control
        for (m in mejoras) {
            dano += m.cambio.dano
            cadencia += m.cambio.cadencia
            alcance += m.cambio.alcance
            movilidad += m.cambio.movilidad
            control += m.cambio.control
        }
        // Las estadísticas se quedan entre 0 y 100
        return Estadisticas(
            dano.coerceIn(0, 100),
            cadencia.coerceIn(0, 100),
            alcance.coerceIn(0, 100),
            movilidad.coerceIn(0, 100),
            control.coerceIn(0, 100)
        )
    }
}

// Hace las cuentas con los datos reales de la API: cada estadística sube
// según la suma de los porcentajes de los mods elegidos
object CalculadoraWarframe {
    fun calcular(base: StatsApi, mods: List<ModWarframe>): StatsApi {
        val dano = mods.sumOf { it.dano }
        val cadencia = mods.sumOf { it.cadencia }
        val critProb = mods.sumOf { it.critProb }
        val critMult = mods.sumOf { it.critMult }
        val multi = mods.sumOf { it.multidisparo }
        val cargador = mods.sumOf { it.cargador }
        return base.copy(
            dano = base.dano * (1 + dano / 100),
            cadencia = base.cadencia * (1 + cadencia / 100),
            critProb = base.critProb * (1 + critProb / 100),
            critMult = base.critMult * (1 + critMult / 100),
            multidisparo = base.multidisparo * (1 + multi / 100),
            cargador = Math.round(base.cargador * (1 + cargador / 100)).toInt()
        )
    }
}
// Suma los puntos de las mejoras al ataque real que mandó la API de Elden Ring
object CalculadoraElden {
    fun calcular(base: StatsEldenApi, mods: List<ModElden>): StatsEldenApi {
        val ataque = LinkedHashMap(base.ataque)
        fun sumar(tipo: String, puntos: Int) {
            ataque[tipo] = ((ataque[tipo] ?: 0) + puntos).coerceAtLeast(0)
        }
        for (m in mods) {
            sumar("Físico", m.fisico)
            sumar("Mágico", m.magico)
            sumar("Fuego", m.fuego)
            sumar("Rayo", m.rayo)
            sumar("Sagrado", m.sagrado)
        }
        return base.copy(ataque = ataque)
    }
}
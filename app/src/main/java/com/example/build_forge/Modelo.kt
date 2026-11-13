package com.example.build_forge

// ---------- PANTALLAS ----------
enum class Pantalla { BIENVENIDA, REGISTRO, VIDEOJUEGOS, ARMAS, DETALLE, BUILD, MIS_BUILDS, TEST_API, GIRO, MOVIMIENTO }

// Nombre del "videojuego" especial para probar la API
const val NOMBRE_TEST_API = "Test API"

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

data class Arma(
    val nombre: String,
    val tipo: String,
    val base: Estadisticas,
    val mejoras: List<Mejora>
)

data class Videojuego(val nombre: String, val armas: List<Arma>)

data class Build(val nombre: String, val arma: Arma, val mejoras: List<Mejora>)

// ---------- DATOS DE EJEMPLO ----------

private val mejorasComunes = listOf(
    Mejora("Cañón largo", Estadisticas(6, 0, 10, -5, 2)),
    Mejora("Acople vertical", Estadisticas(0, 0, 0, -2, 8)),
    Mejora("Empuñadura", Estadisticas(0, 0, 0, 3, 6)),
    Mejora("Mira óptica", Estadisticas(0, 0, 8, -3, 4)),
    Mejora("Cargador extendido", Estadisticas(2, 3, 0, -4, 0)),
    Mejora("Culata ligera", Estadisticas(0, 0, -3, 8, -2))
)

val videojuegosEjemplo = listOf(
    Videojuego(
        "Call of Duty",
        listOf(
            Arma("M4", "Asalto", Estadisticas(45, 70, 55, 60, 62), mejorasComunes),
            Arma("AK-47", "Asalto", Estadisticas(58, 60, 60, 50, 48), mejorasComunes),
            Arma("MP5", "SMG", Estadisticas(38, 80, 35, 78, 65), mejorasComunes),
            Arma("Kar98k", "Francotirador", Estadisticas(90, 15, 95, 30, 40), mejorasComunes),
            Arma("Glock 18", "Pistola", Estadisticas(30, 85, 20, 85, 55), mejorasComunes)
        )
    ),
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
        "Fortnite",
        listOf(
            Arma("Rifle de asalto", "Asalto", Estadisticas(36, 65, 55, 60, 55), mejorasComunes),
            Arma("Escopeta táctica", "Escopeta", Estadisticas(85, 30, 15, 55, 45), mejorasComunes),
            Arma("Pistola", "Pistola", Estadisticas(25, 70, 30, 80, 60), mejorasComunes)
        )
    ),
    // Lugar especial para probar GET, POST, PUT y DELETE
    Videojuego(NOMBRE_TEST_API, emptyList())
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
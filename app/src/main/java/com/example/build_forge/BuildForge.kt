package com.example.build_forge

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.mindrot.jbcrypt.BCrypt
import java.io.File
import java.io.IOException

class BuildViewModel(application: Application) : AndroidViewModel(application) {

    // Archivo donde se guardan los usuarios (carpeta privada de la app)
    private val archivo = File(application.filesDir, "usuarios.json")

    // Clientes de las APIs
    // Carpeta donde se guardan las últimas respuestas de las APIs (para usarlas sin internet)
    private val cache = CacheApi(File(application.filesDir, "cache_api"))
    private val warframeClient = WarframeClient(cache = cache)
    private val eldenClient = EldenRingClient(cache = cache)
    private val soulsClient = DarkSoulsClient(cache = cache)

    var pantalla by mutableStateOf(Pantalla.BIENVENIDA)
        private set
    var juego by mutableStateOf<Videojuego?>(null)
        private set
    var arma by mutableStateOf<Arma?>(null)
        private set

    // Mensaje de error del login (null = no hay error)
    var errorLogin by mutableStateOf<String?>(null)
        private set

    // Mensaje de error del registro (null = no hay error)
    var errorRegistro by mutableStateOf<String?>(null)
        private set

    // true cuando acaban de crear una cuenta (para mostrar aviso en el login)
    var cuentaCreada by mutableStateOf(false)
        private set

    // ---------- ESTADO DE LAS APIS ----------
    // Warframe
    var statsApi by mutableStateOf<StatsApi?>(null)
        private set
    // Elden Ring
    var statsElden by mutableStateOf<StatsEldenApi?>(null)
        private set
    // Dark Souls
    var statsSouls by mutableStateOf<StatsSoulsApi?>(null)
        private set
    // Camino y nivel de mejora elegidos (Dark Souls). camino null = arma sin mejorar
    var caminoSouls by mutableStateOf<String?>(null)
        private set
    var nivelSouls by mutableStateOf(0)
        private set
    // Compartidos por las tres APIs
    var cargandoApi by mutableStateOf(false)
        private set
    var errorApi by mutableStateOf<String?>(null)
        private set

    val videojuegos: List<Videojuego> = videojuegosEjemplo
    val mejorasElegidas = mutableStateListOf<Mejora>()

    // Mods elegidos (solo Warframe)
    val modsElegidos = mutableStateListOf<ModWarframe>()
    // Mejoras elegidas (solo Elden Ring)
    val modsEldenElegidos = mutableStateListOf<ModElden>()
    val buildsGuardadas = mutableStateListOf<Build>()

    val maxMejoras = 5

    // Posición de la build que se está modificando (null = es una build nueva)
    var editandoIndice by mutableStateOf<Int?>(null)
        private set
    val editando: Boolean
        get() = editandoIndice != null

    // Estadísticas finales con las mejoras puestas
    val resultado: Estadisticas?
        get() = arma?.let { CalculadoraMejoras.calcular(it.base, mejorasElegidas) }

    // true cuando el juego elegido es Warframe (usa la API y sus propios mods)
    val esWarframe: Boolean
        get() = juego?.nombre == "Warframe"

    // true cuando el juego elegido es Elden Ring (usa su API para las estadísticas reales)
    val esEldenRing: Boolean
        get() = juego?.nombre == "Elden Ring"

    // true cuando el juego elegido es Dark Souls (estadísticas reales de su API)
    val esDarkSouls: Boolean
        get() = juego?.nombre == "Dark Souls"

    // Estadísticas reales de la API con los mods puestos
    val resultadoApi: StatsApi?
        get() = statsApi?.let { CalculadoraWarframe.calcular(it, modsElegidos) }

    // Estadísticas reales de Elden Ring con las mejoras puestas
    val resultadoElden: StatsEldenApi?
        get() = statsElden?.let { CalculadoraElden.calcular(it, modsEldenElegidos) }

    // Daño real de Dark Souls con el camino y nivel elegidos (null = sin mejorar)
    val resultadoSouls: NivelSouls?
        get() {
            val s = statsSouls ?: return null
            val c = caminoSouls ?: return null
            return s.mejoras[c]?.firstOrNull { it.nivel == nivelSouls }
        }

    // ---------- USUARIOS EN JSON + BCRYPT ----------

    init {
        // Si el archivo no existe todavía, lo crea con el usuario admin / 123
        if (!archivo.exists()) {
            val lista = JSONArray()
            lista.put(crearUsuarioJson("admin", "123"))
            guardarUsuarios(lista)
        }
    }

    // Convierte la contraseña en hash bcrypt y arma el objeto JSON del usuario
    private fun crearUsuarioJson(usuario: String, contrasena: String): JSONObject {
        val hash = BCrypt.hashpw(contrasena, BCrypt.gensalt())
        // "Print" en la terminal: búscalo en Logcat con el filtro BCRYPT
        Log.d("BCRYPT", "Usuario: $usuario | Hash: $hash")
        return JSONObject().put("usuario", usuario).put("hash", hash)
    }

    private fun leerUsuarios(): JSONArray {
        if (!archivo.exists()) return JSONArray()
        return try {
            JSONArray(archivo.readText())
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun guardarUsuarios(lista: JSONArray) {
        archivo.writeText(lista.toString(2))
    }

    // Revisa usuario y contraseña contra el JSON. Si están bien, entra a la app
    fun iniciarSesion(usuario: String, contrasena: String) {
        val nombre = usuario.trim()
        val lista = leerUsuarios()
        var entro = false
        for (i in 0 until lista.length()) {
            val u = lista.getJSONObject(i)
            val mismoUsuario = u.getString("usuario").equals(nombre, ignoreCase = true)
            if (mismoUsuario && BCrypt.checkpw(contrasena, u.getString("hash"))) {
                entro = true
                break
            }
        }
        if (entro) {
            errorLogin = null
            cuentaCreada = false
            pantalla = Pantalla.VIDEOJUEGOS
        } else {
            cuentaCreada = false
            errorLogin = "Nombre o contraseña equivocada"
        }
    }

    // Crea un usuario nuevo y lo guarda en el JSON
    fun registrarUsuario(usuario: String, contrasena: String) {
        val nombre = usuario.trim()
        if (nombre.isEmpty() || contrasena.isEmpty()) {
            errorRegistro = "Llena el usuario y la contraseña"
            return
        }
        val lista = leerUsuarios()
        for (i in 0 until lista.length()) {
            if (lista.getJSONObject(i).getString("usuario").equals(nombre, ignoreCase = true)) {
                errorRegistro = "Ese usuario ya existe"
                return
            }
        }
        lista.put(crearUsuarioJson(nombre, contrasena))
        guardarUsuarios(lista)
        errorRegistro = null
        cuentaCreada = true
        pantalla = Pantalla.BIENVENIDA
    }

    fun irARegistro() {
        errorRegistro = null
        cuentaCreada = false
        pantalla = Pantalla.REGISTRO
    }

    // Quita los avisos cuando empiezan a escribir otra vez
    fun limpiarError() {
        errorLogin = null
        errorRegistro = null
        cuentaCreada = false
    }

    // ---------- API DE WARFRAME (solo GET) ----------

    // Mensaje para el usuario cuando falla una API
    private fun mensajeError(e: Exception): String {
        return if (e is IOException) {
            // Sin internet y sin nada guardado de esta arma
            "Sin conexión a internet y todavía no hay datos guardados de esta arma"
        } else {
            "No se pudo cargar: ${e.message}"
        }
    }

    // Warframe: pide las estadísticas reales del arma en segundo plano
    private fun cargarStatsApi(nombre: String) {
        statsApi = null
        statsElden = null
        statsSouls = null
        errorApi = null
        cargandoApi = true
        viewModelScope.launch {
            try {
                statsApi = withContext(Dispatchers.IO) {
                    warframeClient.buscarStats(nombre)
                }
            } catch (e: Exception) {
                errorApi = mensajeError(e)
            } finally {
                cargandoApi = false
            }
        }
    }

    // Elden Ring: pide las estadísticas reales del arma en segundo plano
    private fun cargarStatsElden(nombreApi: String) {
        statsApi = null
        statsElden = null
        statsSouls = null
        errorApi = null
        cargandoApi = true
        viewModelScope.launch {
            try {
                statsElden = withContext(Dispatchers.IO) {
                    eldenClient.buscarStats(nombreApi)
                }
            } catch (e: Exception) {
                errorApi = mensajeError(e)
            } finally {
                cargandoApi = false
            }
        }
    }

    // Dark Souls: pide las estadísticas reales del arma en segundo plano
    private fun cargarStatsSouls(nombreApi: String) {
        statsApi = null
        statsElden = null
        statsSouls = null
        errorApi = null
        cargandoApi = true
        viewModelScope.launch {
            try {
                statsSouls = withContext(Dispatchers.IO) {
                    soulsClient.buscarStats(nombreApi)
                }
            } catch (e: Exception) {
                errorApi = mensajeError(e)
            } finally {
                cargandoApi = false
            }
        }
    }

    // Vuelve a pedir las estadísticas del arma actual (por si falló el internet)
    fun reintentarApi() {
        val a = arma ?: return
        when {
            esEldenRing -> cargarStatsElden(a.nombreApi)
            esDarkSouls -> cargarStatsSouls(a.nombreApi)
            else -> cargarStatsApi(a.nombre)
        }
    }

    // ---------- NAVEGACIÓN Y BUILDS ----------

    fun explorar() {
        editandoIndice = null
        pantalla = Pantalla.VIDEOJUEGOS
    }

    fun elegirJuego(j: Videojuego) {
        juego = j
        pantalla = Pantalla.ARMAS
    }

    fun elegirArma(a: Arma) {
        arma = a
        pantalla = Pantalla.DETALLE
        // Solo Warframe y Elden Ring tienen API
        when (juego?.nombre) {
            "Warframe" -> cargarStatsApi(a.nombre)
            "Elden Ring" -> cargarStatsElden(a.nombreApi)
            "Dark Souls" -> cargarStatsSouls(a.nombreApi)
            else -> {
                statsApi = null
                statsElden = null
                statsSouls = null
                errorApi = null
                cargandoApi = false
            }
        }
    }

    fun irAConfigurar() {
        mejorasElegidas.clear()
        modsElegidos.clear()
        modsEldenElegidos.clear()
        caminoSouls = null
        nivelSouls = 0
        editandoIndice = null
        pantalla = Pantalla.BUILD
    }

    fun alternarMejora(m: Mejora) {
        if (m in mejorasElegidas) {
            mejorasElegidas.remove(m)
        } else if (mejorasElegidas.size < maxMejoras) {
            mejorasElegidas.add(m)
        }
    }

    fun alternarMod(m: ModWarframe) {
        if (m in modsElegidos) {
            modsElegidos.remove(m)
        } else if (modsElegidos.size < maxMejoras) {
            modsElegidos.add(m)
        }
    }

    // Dark Souls: elige un camino de mejora (null = sin mejorar) y pone su nivel más alto
    fun elegirCaminoSouls(camino: String?) {
        caminoSouls = camino
        nivelSouls = if (camino == null) 0
        else statsSouls?.mejoras?.get(camino)?.maxOfOrNull { it.nivel } ?: 0
    }

    fun elegirNivelSouls(nivel: Int) {
        nivelSouls = nivel
    }

    fun alternarModElden(m: ModElden) {
        if (m in modsEldenElegidos) {
            modsEldenElegidos.remove(m)
        } else if (modsEldenElegidos.size < maxMejoras) {
            modsEldenElegidos.add(m)
        }
    }

    // Abre una build guardada para modificarla otra vez
    fun editarBuild(indice: Int) {
        val b = buildsGuardadas.getOrNull(indice) ?: return
        juego = videojuegos.firstOrNull { b.arma in it.armas } ?: juego
        arma = b.arma
        mejorasElegidas.clear()
        mejorasElegidas.addAll(b.mejoras)
        modsElegidos.clear()
        modsElegidos.addAll(b.mods)
        modsEldenElegidos.clear()
        modsEldenElegidos.addAll(b.modsElden)
        caminoSouls = b.soulsCamino
        nivelSouls = b.soulsNivel
        editandoIndice = indice
        // Warframe y Elden Ring: vuelve a pedir las estadísticas reales del arma
        if (esWarframe) cargarStatsApi(b.arma.nombre)
        if (esEldenRing) cargarStatsElden(b.arma.nombreApi)
        if (esDarkSouls) cargarStatsSouls(b.arma.nombreApi)
        pantalla = Pantalla.BUILD
    }

    fun guardarBuild() {
        val a = arma ?: return
        val indice = editandoIndice
        // Si estamos modificando, se conserva el nombre de la build
        val nombre = if (indice != null) {
            buildsGuardadas[indice].nombre
        } else {
            "Mi ${a.nombre} #${buildsGuardadas.size + 1}"
        }
        val nueva = if (esWarframe) {
            // Warframe: se guardan los mods y las estadísticas finales calculadas
            val final = resultadoApi ?: return
            Build(nombre, a, emptyList(), modsElegidos.toList(), final)
        } else if (esEldenRing) {
            // Elden Ring: se guardan las mejoras y el ataque final calculado
            val final = resultadoElden ?: return
            Build(nombre, a, emptyList(), modsElden = modsEldenElegidos.toList(), statsEldenFinal = final)
        } else if (esDarkSouls) {
            // Dark Souls: se guarda el camino, el nivel y el daño real resultante
            val s = statsSouls ?: return
            val dano = resultadoSouls?.dano ?: s.dano
            Build(nombre, a, emptyList(), soulsCamino = caminoSouls, soulsNivel = nivelSouls, soulsDano = dano)
        } else {
            Build(nombre, a, mejorasElegidas.toList())
        }
        if (indice != null) {
            buildsGuardadas[indice] = nueva
        } else {
            buildsGuardadas.add(nueva)
        }
        editandoIndice = null
        mejorasElegidas.clear()
        modsElegidos.clear()
        modsEldenElegidos.clear()
        caminoSouls = null
        nivelSouls = 0
        pantalla = Pantalla.MIS_BUILDS
    }

    fun verMisBuilds() {
        editandoIndice = null
        pantalla = Pantalla.MIS_BUILDS
    }

    // Botón "atrás": regresa a la pantalla anterior
    fun volver() {
        // Si estaba modificando una build, regresa a Mis builds
        if (pantalla == Pantalla.BUILD && editandoIndice != null) {
            editandoIndice = null
            mejorasElegidas.clear()
            modsElegidos.clear()
            modsEldenElegidos.clear()
            caminoSouls = null
            nivelSouls = 0
            pantalla = Pantalla.MIS_BUILDS
            return
        }
        pantalla = when (pantalla) {
            Pantalla.REGISTRO -> Pantalla.BIENVENIDA
            Pantalla.ARMAS -> Pantalla.VIDEOJUEGOS
            Pantalla.DETALLE -> Pantalla.ARMAS
            Pantalla.BUILD -> Pantalla.DETALLE
            Pantalla.MIS_BUILDS -> Pantalla.VIDEOJUEGOS
            Pantalla.VIDEOJUEGOS -> Pantalla.BIENVENIDA
            Pantalla.BIENVENIDA -> Pantalla.BIENVENIDA
        }
    }
}
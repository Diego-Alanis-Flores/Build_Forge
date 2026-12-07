package com.example.build_forge

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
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

    // Clientes de las APIs. Comparten un cache con las últimas respuestas (para usarlas sin internet)
    private val cache = CacheApi(File(application.filesDir, "cache_api"))

    // Ajustes de la app (se guardan en el celular, no por usuario)
    private val prefs = application.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    init {
        Ajustes.animaciones = prefs.getBoolean("animaciones", true)
    }

    // Las builds de cada usuario se guardan en su propio archivo (sobreviven aunque cierres la app)
    private val almacen = AlmacenBuilds(File(application.filesDir, "builds_usuarios"))
    private val warframeClient = WarframeClient(cache = cache)
    private val eldenClient = EldenRingClient(cache = cache)
    private val soulsClient = DarkSoulsClient(cache = cache)

    var pantalla by mutableStateOf(Pantalla.BIENVENIDA)
        private set
    var juego by mutableStateOf<Videojuego?>(null)
        private set
    var arma by mutableStateOf<Arma?>(null)
        private set

    // Mensajes de error del login y del registro (null = no hay error)
    var errorLogin by mutableStateOf<String?>(null)
        private set
    var errorRegistro by mutableStateOf<String?>(null)
        private set

    // Quién tiene la sesión iniciada (null = nadie). Las builds de abajo son SOLO de este usuario
    var usuarioActual by mutableStateOf<String?>(null)
        private set

    // true cuando acaban de crear una cuenta (para mostrar aviso en el login)
    var cuentaCreada by mutableStateOf(false)
        private set

    // ---------- ESTADO DE LAS APIS ----------
    // Solo una de las tres tiene datos a la vez, según el juego elegido
    var statsApi by mutableStateOf<StatsApi?>(null)             // Warframe
        private set
    var statsElden by mutableStateOf<StatsEldenApi?>(null)      // Elden Ring
        private set
    var statsSouls by mutableStateOf<StatsSoulsApi?>(null)      // Dark Souls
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
    // Descripción del arma ya traducida al español (null = todavía no está lista)
    var descripcionEs by mutableStateOf<String?>(null)
        private set

    // Todas las armas salen del catálogo (assets/catalogo.json), no de una lista escrita a mano
    // Son archivos grandes: se leen en segundo plano al abrir la app (ver "inicio") y el login espera a que estén listos
    var videojuegos by mutableStateOf<List<Videojuego>>(emptyList())
        private set
    private var modsCatalogo: List<ModWarframe> = emptyList()
    val mejorasElegidas = mutableStateListOf<Mejora>()
    val modsElegidos = mutableStateListOf<ModWarframe>()        // solo Warframe
    val modsEldenElegidos = mutableStateListOf<ModElden>()      // solo Elden Ring
    val buildsGuardadas = mutableStateListOf<Build>()

    // Límite de mejoras a la vez: depende del juego (Warframe 8 ranuras, los demás 5)
    val maxMejoras: Int get() = juego?.maxMejoras ?: 5

    // Warframe: solo los mods que sí caben en el arma elegida
    // Se calcula una sola vez por arma (antes se volvía a filtrar toda la lista en cada recomposición)
    private var modsDeArma: Arma? = null
    private var modsDeArmaLista: List<ModWarframe> = emptyList()
    val modsDisponibles: List<ModWarframe>
        get() {
            val a = arma ?: return emptyList()
            if (a !== modsDeArma) {
                modsDeArmaLista = modsCompatibles(a, modsCatalogo)
                modsDeArma = a
            }
            return modsDeArmaLista
        }

    // Posición de la build que se está modificando (null = es una build nueva)
    var editandoIndice by mutableStateOf<Int?>(null)
        private set
    val editando: Boolean
        get() = editandoIndice != null

    // Qué juego está elegido
    val esWarframe: Boolean get() = juego?.nombre == "Warframe"
    val esEldenRing: Boolean get() = juego?.nombre == "Elden Ring"
    val esDarkSouls: Boolean get() = juego?.nombre == "Dark Souls"

    // El juego elegido tiene API, y ya llegaron sus estadísticas
    val tieneApi: Boolean get() = esWarframe || esEldenRing || esDarkSouls
    val hayStats: Boolean get() = statsApi != null || statsElden != null || statsSouls != null

    // Estadísticas finales con las mejoras puestas
    val resultado: Estadisticas?
        get() = arma?.let { CalculadoraMejoras.calcular(it.base, mejorasElegidas) }

    val resultadoApi: StatsApi?
        get() = statsApi?.let { CalculadoraWarframe.calcular(it, modsElegidos) }

    val resultadoElden: StatsEldenApi?
        get() = statsElden?.let { CalculadoraElden.calcular(it, modsEldenElegidos) }

    // Daño real de Dark Souls con el camino y nivel elegidos (null = sin mejorar)
    val resultadoSouls: NivelSouls?
        get() = caminoSouls?.let { c -> statsSouls?.mejoras?.get(c)?.firstOrNull { it.nivel == nivelSouls } }

    // ---------- USUARIOS EN JSON + BCRYPT ----------

    // Trabajo de arranque en segundo plano: crea el admin la primera vez y lee los catálogos.
    // Así la app abre rápido aunque el celular sea modesto. El login espera a que termine (inicio.join()).
    private val inicio: Job = viewModelScope.launch(Dispatchers.IO) {
        if (!archivo.exists()) guardarUsuarios(JSONArray().put(crearUsuarioJson("admin", "123")))
        val catalogo = cargarCatalogo(application)
        val mods = cargarModsWarframe(application)
        withContext(Dispatchers.Main) {
            modsCatalogo = mods
            videojuegos = catalogo
        }
    }

    // Trabajos de red en curso: al pedir otra arma se cancelan los anteriores (así no llegan datos de un arma vieja)
    private var trabajoStats: Job? = null
    private var trabajoTraduccion: Job? = null

    // true mientras se revisa la contraseña (bcrypt es lento a propósito, así que va fuera del hilo principal)
    var verificando by mutableStateOf(false)
        private set

    // Convierte la contraseña en hash bcrypt y arma el objeto JSON del usuario
    private fun crearUsuarioJson(usuario: String, contrasena: String): JSONObject {
        val hash = BCrypt.hashpw(contrasena, BCrypt.gensalt())
        // "Print" en la terminal: búscalo en Logcat con el filtro BCRYPT
        Log.d("BCRYPT", "Usuario: $usuario | Hash: $hash")
        return JSONObject().put("usuario", usuario).put("hash", hash)
    }

    private fun leerUsuarios(): JSONArray =
        try { JSONArray(archivo.readText()) } catch (e: Exception) { JSONArray() }

    private fun guardarUsuarios(lista: JSONArray) = archivo.writeText(lista.toString(2))

    // Pasa el JSONArray a una lista normal para poder usar any { }
    private fun JSONArray.usuarios() = (0 until length()).map { getJSONObject(it) }

    // Revisa usuario y contraseña contra el JSON. Si están bien, entra a la app y carga SUS builds
    fun iniciarSesion(usuario: String, contrasena: String) {
        if (verificando) return
        val nombre = usuario.trim()
        verificando = true
        viewModelScope.launch {
            try {
                inicio.join()
                val encontrado = withContext(Dispatchers.Default) {
                    leerUsuarios().usuarios().firstOrNull {
                        it.getString("usuario").equals(nombre, ignoreCase = true) &&
                                BCrypt.checkpw(contrasena, it.getString("hash"))
                    }
                }
                cuentaCreada = false
                if (encontrado == null) {
                    errorLogin = "Nombre o contraseña equivocada"
                    return@launch
                }
                errorLogin = null
                val dueno = encontrado.getString("usuario")
                val builds = withContext(Dispatchers.IO) { almacen.leer(dueno, videojuegos) }
                usuarioActual = dueno
                limpiarSeleccion()
                buildsGuardadas.clear()
                buildsGuardadas.addAll(builds)
                pantalla = Pantalla.VIDEOJUEGOS
            } finally {
                verificando = false
            }
        }
    }

    // Cierra la sesión: se vacían las builds de la pantalla (siguen guardadas en el archivo de ese usuario)
    fun cerrarSesion() {
        trabajoStats?.cancel()
        trabajoTraduccion?.cancel()
        usuarioActual = null
        buildsGuardadas.clear()
        limpiarSeleccion()
        juego = null
        arma = null
        statsApi = null
        statsElden = null
        statsSouls = null
        errorApi = null
        descripcionEs = null
        cargandoApi = false
        errorLogin = null
        cuentaCreada = false
        pantalla = Pantalla.BIENVENIDA
    }

    // Guarda en el archivo del usuario actual todas sus builds
    private fun guardarEnDisco() {
        usuarioActual?.let { almacen.guardar(it, buildsGuardadas.toList(), videojuegos) }
    }

    // Crea un usuario nuevo y lo guarda en el JSON
    fun registrarUsuario(usuario: String, contrasena: String) {
        if (verificando) return
        val nombre = usuario.trim()
        if (nombre.isEmpty() || contrasena.isEmpty()) {
            errorRegistro = "Llena el usuario y la contraseña"
            return
        }
        verificando = true
        viewModelScope.launch {
            try {
                inicio.join()
                val creado = withContext(Dispatchers.Default) {
                    val lista = leerUsuarios()
                    if (lista.usuarios().any { it.getString("usuario").equals(nombre, ignoreCase = true) }) {
                        false
                    } else {
                        guardarUsuarios(lista.put(crearUsuarioJson(nombre, contrasena)))
                        true
                    }
                }
                if (creado) {
                    errorRegistro = null
                    cuentaCreada = true
                    pantalla = Pantalla.BIENVENIDA
                } else {
                    errorRegistro = "Ese usuario ya existe"
                }
            } finally {
                verificando = false
            }
        }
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

    // ---------- APIS (solo GET) ----------

    // Mensaje para el usuario cuando falla una API
    private fun mensajeError(e: Exception) =
        if (e is IOException) "Sin conexión a internet y todavía no hay datos guardados de esta arma"
        else "No se pudo cargar: ${e.message}"

    // Pide las estadísticas al cliente del juego que está elegido
    private fun pedirStats(a: Arma): Any = when {
        esWarframe -> warframeClient.buscarStats(a.nombre)
        esEldenRing -> eldenClient.buscarStats(a.nombreApi, escudo = a.grupo == "Escudo")
        else -> soulsClient.buscarStats(a.nombreApi)
    }

    // Pide las estadísticas reales del arma en segundo plano (Warframe, Elden Ring o Dark Souls)
    private fun cargarStats(a: Arma) {
        trabajoStats?.cancel()
        trabajoTraduccion?.cancel()
        statsApi = null
        statsElden = null
        statsSouls = null
        errorApi = null
        descripcionEs = null
        cargandoApi = tieneApi
        if (!tieneApi) return
        trabajoStats = viewModelScope.launch {
            try {
                val r = withContext(Dispatchers.IO) { pedirStats(a) }
                when (r) {
                    is StatsApi -> statsApi = r
                    is StatsEldenApi -> statsElden = r
                    is StatsSoulsApi -> statsSouls = r
                }
                (r as? StatsBase)?.let { traducirDescripcion(a, it.descripcion) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorApi = mensajeError(e)
            } finally {
                if (isActive) cargandoApi = false   // si lo cancelaron, ya hay otra petición que se encarga
            }
        }
    }

    // Traduce la descripción al español en segundo plano; la traducción se guarda para no repetirla
    private fun traducirDescripcion(a: Arma, texto: String) {
        if (texto.isBlank()) return
        trabajoTraduccion = viewModelScope.launch {
            val clave = "trad_${a.nombreApi}_${texto.hashCode()}"
            val guardada = withContext(Dispatchers.IO) { cache.leer(clave) }
            val traducida = guardada ?: Traductor.traducir(texto)?.also {
                withContext(Dispatchers.IO) { cache.guardar(clave, it) }
            }
            if (arma == a) descripcionEs = traducida   // si ya cambió de arma, se descarta
        }
    }

    // Vuelve a pedir las estadísticas del arma actual (por si falló el internet)
    fun reintentarApi() {
        arma?.let { cargarStats(it) }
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
        cargarStats(a)
    }

    // Borra todo lo que se había elegido para empezar una build limpia
    private fun limpiarSeleccion() {
        mejorasElegidas.clear()
        modsElegidos.clear()
        modsEldenElegidos.clear()
        caminoSouls = null
        nivelSouls = 0
        editandoIndice = null
    }

    fun irAConfigurar() {
        limpiarSeleccion()
        pantalla = Pantalla.BUILD
    }

    // Si ya estaba elegida la quita; si no, la agrega (máximo maxMejoras)
    private fun <T> alternar(lista: MutableList<T>, item: T) {
        if (!lista.remove(item) && lista.size < maxMejoras) lista.add(item)
    }

    fun alternarMejora(m: Mejora) = alternar(mejorasElegidas, m)

    // Por qué un mod no se puede poner ahora (null = sí se puede)
    fun motivoBloqueoMod(m: ModWarframe): String? {
        if (m in modsElegidos) return null
        modsElegidos.firstOrNull { m.chocaCon(it) }?.let { return "No va junto con ${it.nombre}" }
        return if (modsElegidos.size >= maxMejoras) "Ranuras llenas" else null
    }

    fun motivoBloqueoElden(m: ModElden): String? {
        if (m in modsEldenElegidos) return null
        modsEldenElegidos.firstOrNull { m.chocaCon(it) }?.let { return "No va junto con ${it.nombre}" }
        return if (modsEldenElegidos.size >= maxMejoras) "Mejoras llenas" else null
    }

    fun alternarMod(m: ModWarframe) {
        if (motivoBloqueoMod(m) == null) alternar(modsElegidos, m)
    }

    // Pone el mod con el rango elegido (si ya estaba puesto, solo le cambia el rango)
    fun ponerMod(m: ModWarframe, rango: Int) {
        val nuevo = m.copy(rango = rango)
        val i = modsElegidos.indexOf(m)
        if (i >= 0) modsElegidos[i] = nuevo
        else if (motivoBloqueoMod(m) == null && modsElegidos.size < maxMejoras) modsElegidos.add(nuevo)
    }

    fun quitarMod(m: ModWarframe) {
        modsElegidos.remove(m)
    }

    fun alternarModElden(m: ModElden) {
        if (motivoBloqueoElden(m) == null) alternar(modsEldenElegidos, m)
    }

    // Dark Souls: elige un camino de mejora (null = sin mejorar) y pone su nivel más alto
    fun elegirCaminoSouls(camino: String?) {
        caminoSouls = camino
        nivelSouls = camino?.let { c -> statsSouls?.mejoras?.get(c)?.maxOfOrNull { it.nivel } } ?: 0
    }

    fun elegirNivelSouls(nivel: Int) {
        nivelSouls = nivel
    }

    // Abre una build guardada para modificarla otra vez
    fun editarBuild(indice: Int) {
        val b = buildsGuardadas.getOrNull(indice) ?: return
        juego = videojuegos.firstOrNull { b.arma in it.armas } ?: juego
        arma = b.arma
        mejorasElegidas.apply { clear(); addAll(b.mejoras) }
        modsElegidos.apply { clear(); addAll(b.mods) }
        modsEldenElegidos.apply { clear(); addAll(b.modsElden) }
        caminoSouls = b.soulsCamino
        nivelSouls = b.soulsNivel
        editandoIndice = indice
        cargarStats(b.arma)   // vuelve a pedir las estadísticas reales del arma
        pantalla = Pantalla.BUILD
    }

    fun guardarBuild() {
        val a = arma ?: return
        val indice = editandoIndice
        // Si estamos modificando, se conserva el nombre de la build
        val nombre = indice?.let { buildsGuardadas[it].nombre } ?: nombreUnico("Mi ${a.nombre} #${buildsGuardadas.size + 1}")
        val nueva = when {
            // Warframe: se guardan los mods y las estadísticas finales calculadas
            esWarframe -> Build(nombre, a, emptyList(), modsElegidos.toList(), resultadoApi ?: return)
            // Elden Ring: se guardan las mejoras y el ataque final calculado
            esEldenRing -> Build(nombre, a, emptyList(), modsElden = modsEldenElegidos.toList(),
                statsEldenFinal = resultadoElden ?: return)
            // Dark Souls: se guarda el camino, el nivel y el daño real resultante
            esDarkSouls -> {
                val s = statsSouls ?: return
                Build(nombre, a, emptyList(), soulsCamino = caminoSouls, soulsNivel = nivelSouls,
                    soulsDano = resultadoSouls?.dano ?: s.dano)
            }
            else -> Build(nombre, a, mejorasElegidas.toList())
        }
        if (indice != null) buildsGuardadas[indice] = nueva else buildsGuardadas.add(nueva)
        guardarEnDisco()
        limpiarSeleccion()
        pantalla = Pantalla.MIS_BUILDS
    }

    // ---------- OPCIONES DE UNA BUILD GUARDADA ----------

    // Si ya existe una build con ese nombre le agrega un número ("Mi build 2")
    private fun nombreUnico(base: String): String {
        if (buildsGuardadas.none { it.nombre == base }) return base
        var n = 2
        while (buildsGuardadas.any { it.nombre == "$base $n" }) n++
        return "$base $n"
    }

    fun renombrarBuild(indice: Int, nuevo: String) {
        val b = buildsGuardadas.getOrNull(indice) ?: return
        val nombre = nuevo.trim().take(40)
        if (nombre.isEmpty()) return
        buildsGuardadas[indice] = b.copy(nombre = nombre)
        guardarEnDisco()
    }

    fun eliminarBuild(indice: Int) {
        if (indice !in buildsGuardadas.indices) return
        buildsGuardadas.removeAt(indice)
        guardarEnDisco()
    }

    // Hace una copia justo debajo de la original
    fun duplicarBuild(indice: Int) {
        val b = buildsGuardadas.getOrNull(indice) ?: return
        buildsGuardadas.add(indice + 1, b.copy(nombre = nombreUnico("${b.nombre} (copia)")))
        guardarEnDisco()
    }

    fun borrarTodasMisBuilds() {
        buildsGuardadas.clear()
        guardarEnDisco()
    }

    // ---------- AJUSTES ----------

    fun verAjustes() {
        editandoIndice = null
        pantalla = Pantalla.AJUSTES
    }

    fun cambiarAnimaciones(activadas: Boolean) {
        Ajustes.animaciones = activadas
        prefs.edit().putBoolean("animaciones", activadas).apply()
    }

    // Cuánto ocupan los datos de armas guardados para usar sin internet
    var tamanoCache by mutableStateOf(0L)
        private set

    fun actualizarTamanoCache() {
        viewModelScope.launch { tamanoCache = withContext(Dispatchers.IO) { cache.tamano() } }
    }

    fun borrarCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { cache.limpiar() }
            tamanoCache = 0L
        }
    }

    // Cambia la contraseña del usuario actual (pide la actual). "alTerminar" recibe el error, o null si salió bien
    fun cambiarContrasena(actual: String, nueva: String, alTerminar: (String?) -> Unit) {
        val dueno = usuarioActual ?: return
        if (verificando) return
        if (nueva.isBlank()) {
            alTerminar("Escribe la contraseña nueva")
            return
        }
        verificando = true
        viewModelScope.launch {
            val error: String? = try {
                withContext(Dispatchers.Default) {
                    val lista = leerUsuarios()
                    val u = lista.usuarios().firstOrNull { it.getString("usuario").equals(dueno, ignoreCase = true) }
                    if (u == null || !BCrypt.checkpw(actual, u.getString("hash"))) {
                        "La contraseña actual no es correcta"
                    } else {
                        u.put("hash", BCrypt.hashpw(nueva, BCrypt.gensalt()))
                        guardarUsuarios(lista)
                        null
                    }
                }
            } finally {
                verificando = false
            }
            alTerminar(error)
        }
    }

    fun verMisBuilds() {
        editandoIndice = null
        pantalla = Pantalla.MIS_BUILDS
    }

    // Botón "atrás": regresa a la pantalla anterior
    fun volver() {
        // "Atrás" desde el inicio = cerrar sesión (así otro usuario puede entrar y ver solo sus builds)
        if (pantalla == Pantalla.VIDEOJUEGOS) {
            cerrarSesion()
            return
        }
        // Si estaba modificando una build, regresa a Mis builds
        if (pantalla == Pantalla.BUILD && editando) {
            limpiarSeleccion()
            pantalla = Pantalla.MIS_BUILDS
            return
        }
        // Si sale del detalle, ya no hace falta lo que estaba descargando
        if (pantalla == Pantalla.DETALLE) {
            trabajoStats?.cancel()
            trabajoTraduccion?.cancel()
            cargandoApi = false
        }
        pantalla = when (pantalla) {
            Pantalla.REGISTRO -> Pantalla.BIENVENIDA
            Pantalla.ARMAS -> Pantalla.VIDEOJUEGOS
            Pantalla.DETALLE -> Pantalla.ARMAS
            Pantalla.BUILD -> Pantalla.DETALLE
            Pantalla.MIS_BUILDS -> Pantalla.VIDEOJUEGOS
            Pantalla.AJUSTES -> Pantalla.VIDEOJUEGOS
            Pantalla.VIDEOJUEGOS -> Pantalla.BIENVENIDA
            Pantalla.BIENVENIDA -> Pantalla.BIENVENIDA
        }
    }

    // Al cerrarse la app se libera el modelo de traducción (ocupa memoria)
    override fun onCleared() {
        Traductor.cerrar()
    }
}
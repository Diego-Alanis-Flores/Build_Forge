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

class BuildViewModel(application: Application) : AndroidViewModel(application) {

    // Archivo donde se guardan los usuarios (carpeta privada de la app)
    private val archivo = File(application.filesDir, "usuarios.json")

    // Cliente de la API de Warframe
    private val warframeClient = WarframeClient()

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

    // ---------- ESTADO DE LA API DE WARFRAME ----------
    var statsApi by mutableStateOf<StatsApi?>(null)
        private set
    var cargandoApi by mutableStateOf(false)
        private set
    var errorApi by mutableStateOf<String?>(null)
        private set
    var respuestaHttp by mutableStateOf<RespuestaHttp?>(null)
        private set
    var cargandoHttp by mutableStateOf(false)
        private set

    val videojuegos: List<Videojuego> = videojuegosEjemplo
    val mejorasElegidas = mutableStateListOf<Mejora>()
    val buildsGuardadas = mutableStateListOf<Build>()

    val maxMejoras = 5

    // Estadísticas finales con las mejoras puestas
    val resultado: Estadisticas?
        get() = arma?.let { CalculadoraMejoras.calcular(it.base, mejorasElegidas) }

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

    // Pide las estadísticas reales del arma en segundo plano
    private fun cargarStatsApi(nombre: String) {
        statsApi = null
        errorApi = null
        cargandoApi = true
        viewModelScope.launch {
            try {
                statsApi = withContext(Dispatchers.IO) {
                    warframeClient.buscarStats(nombre)
                }
            } catch (e: Exception) {
                errorApi = "No se pudo cargar: ${e.message}"
            } finally {
                cargandoApi = false
            }
        }
    }

    // Botón GET: vuelve a pedir el arma y muestra la respuesta
    fun enviarGet() {
        val a = arma ?: return
        cargandoHttp = true
        respuestaHttp = null
        errorApi = null
        viewModelScope.launch {
            try {
                val (resp, stats) = withContext(Dispatchers.IO) {
                    val r = warframeClient.enviar("GET", warframeClient.urlArma(a.nombre))
                    val s = if (r.codigo in 200..299) {
                        warframeClient.statsDesdeJson(JSONObject(r.cuerpo), a.nombre)
                    } else null
                    Pair(r, s)
                }
                respuestaHttp = resp
                if (stats != null) statsApi = stats
            } catch (e: Exception) {
                errorApi = "No se pudo enviar: ${e.message}"
            } finally {
                cargandoHttp = false
            }
        }
    }

    // ---------- NAVEGACIÓN Y BUILDS ----------

    fun explorar() { pantalla = Pantalla.VIDEOJUEGOS }

    fun elegirJuego(j: Videojuego) {
        juego = j
        pantalla = Pantalla.ARMAS
    }

    fun elegirArma(a: Arma) {
        arma = a
        respuestaHttp = null
        pantalla = Pantalla.DETALLE
        // Solo Warframe tiene API
        if (juego?.nombre == "Warframe") {
            cargarStatsApi(a.nombre)
        } else {
            statsApi = null
            errorApi = null
            cargandoApi = false
        }
    }

    fun irAConfigurar() {
        mejorasElegidas.clear()
        pantalla = Pantalla.BUILD
    }

    fun alternarMejora(m: Mejora) {
        if (m in mejorasElegidas) {
            mejorasElegidas.remove(m)
        } else if (mejorasElegidas.size < maxMejoras) {
            mejorasElegidas.add(m)
        }
    }

    fun guardarBuild() {
        val a = arma ?: return
        val numero = buildsGuardadas.size + 1
        buildsGuardadas.add(Build("Mi ${a.nombre} #$numero", a, mejorasElegidas.toList()))
        mejorasElegidas.clear()
        pantalla = Pantalla.MIS_BUILDS
    }

    fun verMisBuilds() { pantalla = Pantalla.MIS_BUILDS }

    // Botón "atrás": regresa a la pantalla anterior
    fun volver() {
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
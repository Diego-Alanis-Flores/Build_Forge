package com.example.build_forge

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.mindrot.jbcrypt.BCrypt
import java.io.File
import java.net.URL

// Personaje que regresa PokéAPI
data class Personaje(
    val id: Int,
    val nombre: String,
    val tipos: String,
    val hp: Int,
    val ataque: Int,
    val imagen: Bitmap?
)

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

    // ---------- ESTADO DE LA PANTALLA TEST API ----------
    var respuestaTest by mutableStateOf<RespuestaHttp?>(null)
        private set
    var cargandoTest by mutableStateOf(false)
        private set
    var errorTest by mutableStateOf<String?>(null)
        private set
    var ultimoId by mutableStateOf("")
        private set

    // ---------- CONTADOR Y GIRO ----------
    // AQUÍ CAMBIAS LA VELOCIDAD: milisegundos entre cada número
    // (1000 = un número por segundo, 300 = más rápido, 2000 = más lento)
    val velocidadMs = 1000

    // Cuántos grados gira el óvalo cada vez que el contador cambia
    private val gradosPorNumero = 45f

    var contador by mutableStateOf(0)
        private set
    var angulo by mutableStateOf(0f)
        private set
    private var giroJob: Job? = null

    // ---------- PERSONAJE DE POKÉAPI (pantalla Movimiento) ----------
    var personaje by mutableStateOf<Personaje?>(null)
        private set
    var cargandoPersonaje by mutableStateOf(false)
        private set
    var errorPersonaje by mutableStateOf<String?>(null)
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

    // ---------- TEST API (GET, POST, PUT, DELETE) ----------

    // Acomoda el JSON para que se lea bien en pantalla (POST, PUT, DELETE)
    private fun formatearJson(texto: String): String {
        return try {
            when (val v = JSONTokener(texto).nextValue()) {
                is JSONObject -> v.toString(2)
                is JSONArray -> v.toString(2)
                else -> texto
            }
        } catch (e: Exception) {
            texto
        }
    }

    // Convierte un objeto JSON en texto bonito para el GET
    private fun objetoBonito(o: JSONObject): String {
        val sb = StringBuilder()
        sb.appendLine("ID: ${o.optString("id")}")
        sb.appendLine("Nombre: ${o.optString("name")}")

        val data = o.optJSONObject("data")
        if (data != null) {
            val llaves = data.keys()
            while (llaves.hasNext()) {
                val k = llaves.next()
                val etiqueta = if (k == "contenido") "Contenido" else k
                sb.appendLine("$etiqueta: ${data.opt(k)}")
            }
        }

        val creado = o.opt("createdAt")
        if (creado is Number) {
            val fecha = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(creado.toLong()))
            sb.appendLine("Creado: $fecha")
        } else if (creado != null) {
            sb.appendLine("Creado: $creado")
        }

        return sb.toString().trim()
    }

    // Versión bonita del GET (un objeto o una lista)
    private fun formatearBonito(texto: String): String {
        return try {
            when (val v = JSONTokener(texto).nextValue()) {
                is JSONObject -> objetoBonito(v)
                is JSONArray -> (0 until v.length()).joinToString("\n\n") { i ->
                    "Objeto ${i + 1}\n" + objetoBonito(v.getJSONObject(i))
                }
                else -> texto
            }
        } catch (e: Exception) {
            texto
        }
    }

    fun enviarTest(metodo: String, id: String, titulo: String, cuerpo: String) {
        errorTest = null
        val idLimpio = id.trim()

        // PUT y DELETE necesitan saber cuál objeto
        if ((metodo == "PUT" || metodo == "DELETE") && idLimpio.isEmpty()) {
            errorTest = "Escribe un ID para usar $metodo"
            return
        }

        val base = "${warframeClient.urlPruebas}/objects"
        val url = when (metodo) {
            "GET" -> if (idLimpio.isEmpty()) base else "$base/$idLimpio"
            "POST" -> base
            else -> "$base/$idLimpio"
        }

        val body = if (metodo == "POST" || metodo == "PUT") {
            JSONObject()
                .put("name", titulo)
                .put("data", JSONObject().put("contenido", cuerpo))
                .toString()
        } else null

        cargandoTest = true
        respuestaTest = null
        viewModelScope.launch {
            try {
                val r = withContext(Dispatchers.IO) {
                    // GET con ID: antes de mostrar, le agrega " xd" al contenido (con un PUT)
                    if (metodo == "GET" && idLimpio.isNotEmpty()) {
                        val previo = warframeClient.enviar("GET", url, null)
                        if (previo.codigo in 200..299) {
                            val obj = JSONObject(previo.cuerpo)
                            val nombre = obj.optString("name")
                            val data = obj.optJSONObject("data") ?: JSONObject()
                            val actual = data.optString("contenido")
                            // Solo lo agrega si todavía no lo tiene, para que no se repita
                            if (!actual.endsWith(" xd")) {
                                data.put("contenido", "$actual xd")
                                val nuevoBody = JSONObject()
                                    .put("name", nombre)
                                    .put("data", data)
                                    .toString()
                                warframeClient.enviar("PUT", url, nuevoBody)
                            }
                        }
                    }
                    // Ahora sí, pide el objeto ya modificado
                    warframeClient.enviar(metodo, url, body)
                }
                // Si el POST salió bien, guarda el ID nuevo
                if (metodo == "POST" && r.codigo in 200..299) {
                    try {
                        ultimoId = JSONObject(r.cuerpo).optString("id", "")
                    } catch (e: Exception) {
                    }
                }
                respuestaTest = if (metodo == "GET" && r.codigo in 200..299) {
                    r.copy(cuerpo = formatearBonito(r.cuerpo))   // GET: bonito
                } else {
                    r.copy(cuerpo = formatearJson(r.cuerpo))     // POST, PUT, DELETE: JSON normal
                }
            } catch (e: Exception) {
                errorTest = "No se pudo enviar: ${e.message}"
            } finally {
                cargandoTest = false
            }
        }
    }

    // ---------- POKÉAPI (personaje de la pantalla Movimiento) ----------

    // Hace un GET a PokéAPI y arma el personaje con lo que responde
    fun buscarPersonaje(consulta: String) {
        val q = consulta.trim().lowercase().replace(" ", "-")
        if (q.isEmpty()) {
            errorPersonaje = "Escribe un nombre o un número"
            return
        }
        errorPersonaje = null
        cargandoPersonaje = true
        viewModelScope.launch {
            try {
                personaje = withContext(Dispatchers.IO) {
                    val r = warframeClient.enviar("GET", "https://pokeapi.co/api/v2/pokemon/$q")
                    if (r.codigo == 404) throw Exception("No existe ese personaje")
                    if (r.codigo !in 200..299) throw Exception("Error ${r.codigo}")

                    val j = JSONObject(r.cuerpo)

                    // Tipos (fire, water, etc.)
                    val tiposJson = j.getJSONArray("types")
                    val tipos = (0 until tiposJson.length()).joinToString(", ") { i ->
                        tiposJson.getJSONObject(i).getJSONObject("type").getString("name")
                    }

                    // Estadísticas: busca hp y attack
                    var hp = 0
                    var ataque = 0
                    val stats = j.getJSONArray("stats")
                    for (i in 0 until stats.length()) {
                        val s = stats.getJSONObject(i)
                        when (s.getJSONObject("stat").getString("name")) {
                            "hp" -> hp = s.getInt("base_stat")
                            "attack" -> ataque = s.getInt("base_stat")
                        }
                    }

                    // Descarga el dibujo (sprite) del personaje
                    val sprites = j.getJSONObject("sprites")
                    val imagen = if (sprites.isNull("front_default")) null else {
                        URL(sprites.getString("front_default")).openStream().use {
                            BitmapFactory.decodeStream(it)
                        }
                    }

                    Personaje(
                        id = j.getInt("id"),
                        nombre = j.getString("name"),
                        tipos = tipos,
                        hp = hp,
                        ataque = ataque,
                        imagen = imagen
                    )
                }
            } catch (e: Exception) {
                errorPersonaje = "No se pudo cargar: ${e.message}"
            } finally {
                cargandoPersonaje = false
            }
        }
    }

    fun personajeAleatorio() {
        buscarPersonaje((1..898).random().toString())
    }

    // ---------- NAVEGACIÓN Y BUILDS ----------

    fun explorar() { pantalla = Pantalla.VIDEOJUEGOS }

    // Botón "A api" de la barra
    fun irApi() {
        respuestaTest = null
        errorTest = null
        pantalla = Pantalla.TEST_API
    }

    // Botón "Giro" de la barra
    fun irAGiro() {
        pantalla = Pantalla.GIRO
        // Solo arranca una vez. Corre en el ViewModel, así que no se detiene al cambiar de pantalla
        if (giroJob == null) {
            giroJob = viewModelScope.launch {
                while (true) {
                    delay(velocidadMs.toLong())
                    contador += 1
                    angulo += gradosPorNumero
                }
            }
        }
    }

    // Botón "Mover" de la barra
    fun irAMovimiento() {
        pantalla = Pantalla.MOVIMIENTO
        if (personaje == null && !cargandoPersonaje) buscarPersonaje("pikachu")
    }

    fun elegirJuego(j: Videojuego) {
        juego = j
        if (j.nombre == NOMBRE_TEST_API) {
            respuestaTest = null
            errorTest = null
            pantalla = Pantalla.TEST_API
        } else {
            pantalla = Pantalla.ARMAS
        }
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
            Pantalla.TEST_API -> Pantalla.VIDEOJUEGOS
            Pantalla.GIRO -> Pantalla.VIDEOJUEGOS
            Pantalla.MOVIMIENTO -> Pantalla.VIDEOJUEGOS
            Pantalla.VIDEOJUEGOS -> Pantalla.BIENVENIDA
            Pantalla.BIENVENIDA -> Pantalla.BIENVENIDA
        }
    }
}
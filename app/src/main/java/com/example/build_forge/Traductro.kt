package com.example.build_forge

import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// Traduce textos de inglés a español dentro del celular (ML Kit).
// La primera vez descarga el modelo de idioma (unos 30 MB, necesita internet); después ya funciona sin conexión.
object Traductor {

    // El traductor se crea la primera vez que se necesita y se puede cerrar para liberar memoria
    private var cliente: Translator? = null

    private fun traductor(): Translator = cliente ?: Translation.getClient(
        TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.SPANISH)
            .build()
    ).also { cliente = it }

    fun cerrar() {
        cliente?.close()
        cliente = null
    }

    // Convierte el "Task" de Google en algo que se puede esperar con una corrutina
    private suspend fun <T> Task<T>.esperar(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
    }

    // Regresa el texto en español, o null si no se pudo (por ejemplo sin internet la primera vez)
    suspend fun traducir(texto: String): String? = try {
        val t = traductor()
        t.downloadModelIfNeeded().esperar()
        t.translate(texto).esperar()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
package com.example.androidmidi

import android.content.Context
import android.net.Uri

data class SonidoGuardado(
    val nombre: String,
    val uri: Uri
)

data class ConfiguracionPreset(
    val cantidadPads: Int,
    val volumenes: List<Int>,
    val sonidosPorPad: Map<Int, SonidoGuardado>
)

class Presets(context: Context) {

    private val preferencias = context.getSharedPreferences(
        "configuracion_presets",
        Context.MODE_PRIVATE
    )

    // GUARDAR Y RECUPERAR LA BIBLIOTECA

    fun obtenerBiblioteca(): List<SonidoGuardado> {
        val cantidad = preferencias.getInt("biblioteca_cantidad", 0)
        val lista = mutableListOf<SonidoGuardado>()

        for (i in 0 until cantidad) {
            val nombre = preferencias.getString("biblioteca_nombre_$i", null)
            val uri = preferencias.getString("biblioteca_uri_$i", null)

            if (nombre != null && uri != null) {
                lista.add(SonidoGuardado(nombre, Uri.parse(uri)))
            }
        }

        return lista
    }

    fun guardarBiblioteca(sonidos: List<SonidoGuardado>) {
        val editor = preferencias.edit()
        val anterior = preferencias.getInt("biblioteca_cantidad", 0)

        for (i in 0 until anterior) {
            editor.remove("biblioteca_nombre_$i")
            editor.remove("biblioteca_uri_$i")
        }

        editor.putInt("biblioteca_cantidad", sonidos.size)

        sonidos.forEachIndexed { i, sonido ->
            editor.putString("biblioteca_nombre_$i", sonido.nombre)
            editor.putString("biblioteca_uri_$i", sonido.uri.toString())
        }

        editor.apply()
    }

    // RECUPERAR PRESET GUARDADO

    fun obtenerConfiguracion(nombrePreset: String): ConfiguracionPreset {
        val cantidad = preferencias.getInt("${nombrePreset}_cantidad", 6)

        val volumenes = MutableList(8) { i ->
            preferencias.getInt("${nombrePreset}_volumen_$i", 100)
        }

        val sonidos = mutableMapOf<Int, SonidoGuardado>()

        for (numero in 1..8) {
            val nombre = preferencias.getString(
                "${nombrePreset}_pad_${numero}_nombre", null
            )

            val uri = preferencias.getString(
                "${nombrePreset}_pad_${numero}_uri", null
            )

            if (nombre != null && uri != null) {
                sonidos[numero] = SonidoGuardado(nombre, Uri.parse(uri))
            }
        }

        return ConfiguracionPreset(cantidad, volumenes, sonidos)
    }

    // GUARDAR CANTIDAD DE PADS EN PANTALLA

    fun guardarCantidad(nombrePreset: String, cantidad: Int) {
        preferencias.edit()
            .putInt("${nombrePreset}_cantidad", cantidad)
            .apply()
    }

    // GUARDAR VOLUMEN DE UN PAD

    fun guardarVolumen(nombrePreset: String, indice: Int, volumen: Int) {
        preferencias.edit()
            .putInt("${nombrePreset}_volumen_$indice", volumen)
            .apply()
    }

    // GUARDAR SONIDO ASIGNADO A UN PAD

    fun guardarSonidoPad(
        nombrePreset: String,
        numeroPad: Int,
        sonido: SonidoGuardado?
    ) {
        val editor = preferencias.edit()

        if (sonido != null) {
            editor.putString(
                "${nombrePreset}_pad_${numeroPad}_nombre",
                sonido.nombre
            )

            editor.putString(
                "${nombrePreset}_pad_${numeroPad}_uri",
                sonido.uri.toString()
            )
        } else {
            editor.remove("${nombrePreset}_pad_${numeroPad}_nombre")
            editor.remove("${nombrePreset}_pad_${numeroPad}_uri")
        }

        editor.apply()
    }
}

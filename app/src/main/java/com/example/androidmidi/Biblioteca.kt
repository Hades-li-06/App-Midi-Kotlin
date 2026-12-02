package com.example.androidmidi

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.database.Cursor
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class Biblioteca(
    private val activity: Activity,
    private val pads: Pads,
    private val obtenerCantidadPads: () -> Int,
    private val nombrePreset: String = "azul",
    private val almacenamiento: Presets = Presets(activity)
) {

    companion object {
        const val CODIGO_IMPORTAR_WAV = 501
    }

    private data class Sonido(
        val nombre: String,
        val uri: Uri
    )

    private val sonidos = mutableListOf<Sonido>()
    private val sonidosPorPad = mutableMapOf<Int, Sonido>()

    private var ventana: Dialog? = null
    private var listaPads: LinearLayout? = null

    init {
        cargarDatosGuardados()
    }

    // RECUPERAR LA BIBLIOTECA Y LOS SONIDOS ASIGNADOS
    private fun cargarDatosGuardados() {

        val bibliotecaGuardada = almacenamiento.obtenerBiblioteca()

        sonidos.clear()

        bibliotecaGuardada.forEach { sonido ->
            sonidos.add(
                Sonido(
                    sonido.nombre,
                    sonido.uri
                )
            )
        }

        val configuracion =
            almacenamiento.obtenerConfiguracion(nombrePreset)

        sonidosPorPad.clear()

        configuracion.sonidosPorPad.forEach { (numero, sonidoGuardado) ->

            val sonido = Sonido(
                sonidoGuardado.nombre,
                sonidoGuardado.uri
            )

            if (sonidos.none { it.uri == sonido.uri }) {
                sonidos.add(sonido)
            }

            sonidosPorPad[numero] = sonido

            pads.asignarPad(numero, true)
        }

        guardarBiblioteca()
    }

    // GUARDAR LA BIBLIOTECA GENERAL
    private fun guardarBiblioteca() {

        val listaGuardada = sonidos.map { sonido ->
            SonidoGuardado(
                sonido.nombre,
                sonido.uri
            )
        }

        almacenamiento.guardarBiblioteca(listaGuardada)
    }

    // ABRIR BIBLIOTECA
    fun mostrar() {

        val dialogo = Dialog(activity)
        ventana = dialogo

        val principal = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            setBackgroundColor(Color.rgb(195, 203, 217))
        }

        // TITULO DE POP UP BIBLIOTECA
        val titulo = TextView(activity).apply {
            text = "BIBLIOTECA DE SONIDOS"
            textSize = 16f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(12))
        }

        principal.addView(titulo)

        // SUBTITULO DE POP UP BIBLIOTECA
        val instruccion = TextView(activity).apply {
            text = "Elige el pad al que deseas asignar un sonido"
            textSize = 12f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
        }

        principal.addView(instruccion)

        // LISTA DE PADS
        val scroll = ScrollView(activity)

        listaPads = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(listaPads)

        principal.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(220)
            )
        )

        // BOTON PARA IMPORTAR SONIDOS
        val btnAgregar = Button(activity).apply {
            text = "Agregar sonidos WAV"

            setOnClickListener {
                importarSonidos()
            }
        }

        principal.addView(btnAgregar)

        // BOTON PARA RESETEAR TODOS LOS PADS
        val btnResetear = Button(activity).apply {
            text = "Resetear todos los pads"

            setOnClickListener {
                confirmarReset()
            }
        }

        principal.addView(btnResetear)

        dialogo.setContentView(principal)
        dialogo.show()

        dialogo.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        dialogo.window?.setLayout(
            dp(290),
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        actualizarLista()
    }

    // ACTUALIZAR LISTA DE PADS DE 6 A 8
    private fun actualizarLista() {

        val lista = listaPads ?: return

        lista.removeAllViews()

        for (numero in 1..obtenerCantidadPads()) {

            val sonido = sonidosPorPad[numero]

            val fila = TextView(activity).apply {

                text = if (sonido == null) {
                    "Pad ${numero.toString().padStart(2, '0')} - Sin sonido"
                } else {
                    "Pad ${numero.toString().padStart(2, '0')} - ${sonido.nombre}"
                }

                textSize = 11f
                setTextColor(Color.DKGRAY)
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(9), dp(4), dp(9))

                setOnClickListener {
                    seleccionarSonido(numero)
                }
            }

            lista.addView(
                fila,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    // CONFIRMAR RESETEO
    private fun confirmarReset() {

        AlertDialog.Builder(activity)
            .setTitle("Resetear todos los pads")
            .setMessage(
                "¿Estás seguro de que deseas quitar todos los sonidos " +
                        "asignados a este preset?\n\n" +
                        "Los archivos WAV de la biblioteca no se eliminarán."
            )
            .setPositiveButton("Sí, resetear") { _, _ ->
                resetearTodosLosPads()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    //BUSCAR SONIDOS ASIGNADOS DEL PRESET ACTUAL
    private fun resetearTodosLosPads() {

        // Recorrer los 8 pads, aunque algunos no estén visibles.
        for (numero in 1..8) {

            // Eliminar la asignación guardada.
            almacenamiento.guardarSonidoPad(
                nombrePreset,
                numero,
                null
            )

            // Mostrar el pad como vacío.
            pads.asignarPad(numero, false)
        }

        // Limpiar las asignaciones de la biblioteca actual.
        sonidosPorPad.clear()

        // Actualizar la lista visual.
        actualizarLista()

        Toast.makeText(
            activity,
            "Todos los pads quedaron sin sonido",
            Toast.LENGTH_SHORT
        ).show()
    }

    // SELECCIONAR SONIDO PARA UN PAD
    private fun seleccionarSonido(numeroPad: Int) {

        if (sonidos.isEmpty()) {

            Toast.makeText(
                activity,
                "Primero agrega sonidos WAV",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val nombres = sonidos.map { it.nombre }.toTypedArray()

        AlertDialog.Builder(activity)
            .setTitle("Seleccionar sonido para Pad $numeroPad")
            .setItems(nombres) { _, posicion ->

                val sonido = sonidos[posicion]

                sonidosPorPad[numeroPad] = sonido

                // ACTUALIZAR LA IMAGEN DE PAD
                pads.asignarPad(numeroPad, true)

                // GUARDAR LO ASIGNADO AL PAD
                almacenamiento.guardarSonidoPad(
                    nombrePreset,
                    numeroPad,
                    SonidoGuardado(
                        sonido.nombre,
                        sonido.uri
                    )
                )

                actualizarLista()

                Toast.makeText(
                    activity,
                    "Sonido asignado al Pad $numeroPad",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // IMPORTAR ARCHIVOS WAV
    private fun importarSonidos() {

        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {

            addCategory(Intent.CATEGORY_OPENABLE)

            type = "*/*"

            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "audio/wav",
                    "audio/x-wav",
                    "audio/vnd.wave"
                )
            )

            putExtra(
                Intent.EXTRA_ALLOW_MULTIPLE,
                true
            )

            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }

        activity.startActivityForResult(
            intent,
            CODIGO_IMPORTAR_WAV
        )
    }

    // RECIBIR ARCHIVOS SELECCIONADOS
    fun procesarResultado(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        if (requestCode != CODIGO_IMPORTAR_WAV) return

        if (resultCode != Activity.RESULT_OK) return

        if (data == null) return

        val archivos = mutableListOf<Uri>()

        // VARIOS ARCHIVOS
        val clipData = data.clipData

        if (clipData != null) {

            for (i in 0 until clipData.itemCount) {
                archivos.add(clipData.getItemAt(i).uri)
            }

        } else {

            // UN SOLO ARCHIVO
            data.data?.let {
                archivos.add(it)
            }
        }

        var agregados = 0

        for (uri in archivos) {

            // Conservar el permiso de lectura del archivo.
            val permisosLectura =
                data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION

            if (permisosLectura != 0) {
                try {
                    activity.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
            }

            val nombre = obtenerNombreArchivo(uri)

            if (!nombre.lowercase().endsWith(".wav")) {
                continue
            }

            if (sonidos.none { it.uri == uri }) {

                sonidos.add(
                    Sonido(nombre, uri)
                )

                agregados++
            }
        }

        // GUARDAR LOS SONIDOS METIDOS EN LA APP
        guardarBiblioteca()

        actualizarLista()

        Toast.makeText(
            activity,
            "$agregados archivo(s) WAV agregado(s)",
            Toast.LENGTH_SHORT
        ).show()
    }

    // OBTENER NOMBRE DEL ARCHIVO
    private fun obtenerNombreArchivo(uri: Uri): String {

        var nombre = "Sonido WAV"

        val cursor: Cursor? = activity.contentResolver.query(
            uri,
            null,
            null,
            null,
            null
        )

        cursor?.use {

            if (it.moveToFirst()) {

                val columna = it.getColumnIndex(
                    OpenableColumns.DISPLAY_NAME
                )

                if (columna >= 0) {
                    nombre = it.getString(columna) ?: nombre
                }
            }
        }

        return nombre
    }

    // OBTENER URI DEL SONIDO ASIGNADO
    fun obtenerSonidoPad(numero: Int): Uri? {
        return sonidosPorPad[numero]?.uri
    }

    // OBTENER NOMBRE DEL SONIDO ASIGNADO
    fun obtenerNombreSonidoPad(numero: Int): String? {
        return sonidosPorPad[numero]?.nombre
    }

    // COMPROBAR SI UN PAD TIENE SONIDO
    fun tieneSonido(numero: Int): Boolean {
        return sonidosPorPad.containsKey(numero)
    }

    // CONVERSIÓN DE DP
    private fun dp(valor: Int): Int {
        return (
                valor * activity.resources.displayMetrics.density
                ).toInt()
    }
}

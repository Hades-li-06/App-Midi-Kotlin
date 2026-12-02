package com.example.androidmidi

import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar

class Pads(
    private val context: Context,
    private val contenedor: GridLayout,
    private var preset: String = "azul",
    private val almacenamiento: Presets = Presets(context)
) {

    private var cantidadPads = 6
    private var modoEdicion = false

    private val volumenes = MutableList(8) { 100 }
    private val asignados = MutableList(8) { false }

    private val botonesPads = mutableListOf<ImageButton>()
    private val slidersVolumen = mutableListOf<SeekBar>()

    var alPresionarPad: ((Int) -> Unit)? = null
    var alSoltarPad: ((Int) -> Unit)? = null

    var alCambiarVolumen: ((Int, Int) -> Unit)? = null

    init {
        contenedor.isMotionEventSplittingEnabled = true

        cargarConfiguracion()
        mostrarPads()
    }

    // CONFIGURACION GUARDADA
    private fun cargarConfiguracion() {

        val configuracion =
            almacenamiento.obtenerConfiguracion(preset)

        cantidadPads = if (
            configuracion.cantidadPads == 6 ||
            configuracion.cantidadPads == 8
        ) {
            configuracion.cantidadPads
        } else {
            6
        }

        for (i in 0 until 8) {
            volumenes[i] =
                configuracion.volumenes.getOrNull(i) ?: 100

            asignados[i] =
                configuracion.sonidosPorPad.containsKey(i + 1)
        }
    }


    fun obtenerCantidadPads(): Int {
        return cantidadPads
    }

    // CANTIDAD PADS
    fun cambiarCantidad(nuevaCantidad: Int) {

        if (nuevaCantidad != 6 && nuevaCantidad != 8) return

        detenerTodosLosPads()

        cantidadPads = nuevaCantidad

        almacenamiento.guardarCantidad(
            preset,
            cantidadPads
        )

        mostrarPads()
    }

    // CAMBIAR PRESET
    fun cambiarPreset(nuevoPreset: String) {

        detenerTodosLosPads()

        preset = nuevoPreset.lowercase()

        cargarConfiguracion()
        mostrarPads()
    }

    // EDICION Y NO
    fun establecerModoEdicion(activo: Boolean) {

        if (modoEdicion == activo) return

        modoEdicion = activo

        if (activo) {
            detenerTodosLosPads()
        }

        botonesPads.forEach {
            it.isEnabled = !activo
        }

        slidersVolumen.forEach {
            it.isEnabled = !activo
        }
    }


    fun asignarPad(numero: Int, asignado: Boolean) {

        if (numero !in 1..8) return

        this.asignados[numero - 1] = asignado

        if (numero <= cantidadPads) {
            actualizarImagen(numero - 1)
        }
    }

    fun estaAsignado(numero: Int): Boolean {

        if (numero !in 1..8) return false

        return asignados[numero - 1]
    }

    fun obtenerVolumen(numero: Int): Int {

        if (numero !in 1..8) return 0

        return volumenes[numero - 1]
    }


    private fun detenerTodosLosPads() {

        for (i in botonesPads.indices) {
            alSoltarPad?.invoke(i + 1)
            actualizarImagen(i)
        }
    }


    private fun mostrarPads() {

        contenedor.removeAllViews()

        botonesPads.clear()
        slidersVolumen.clear()

        val columnas = if (cantidadPads == 6) 3 else 4
        val filas = 2

        contenedor.columnCount = columnas
        contenedor.rowCount = filas

        for (i in 0 until cantidadPads) {
            crearPad(i, columnas)
        }

        establecerModoEdicion(modoEdicion)
    }

    private fun crearPad(indice: Int, columnas: Int) {

        val conjunto = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
        }

        // Imagen del pad.
        val boton = ImageButton(context).apply {

            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1f
            )

            scaleType = ImageView.ScaleType.FIT_CENTER
            background = null
            setPadding(0, 0, 0, 0)

            isEnabled = !modoEdicion
            contentDescription = "Pad ${indice + 1}"
        }

        botonesPads.add(boton)

        boton.setImageResource(
            imagenPad(indice, false)
        )

        var padPresionado = false

        // PRECIONAR PAD.
        fun presionarPad() {

            if (padPresionado || modoEdicion) return

            padPresionado = true

            boton.setImageResource(
                imagenPad(indice, true)
            )

            alPresionarPad?.invoke(indice + 1)
        }

        // DEJAR DE APRETAR PAD
        fun soltarPad() {

            if (!padPresionado) return

            padPresionado = false

            boton.setImageResource(
                imagenPad(indice, false)
            )

            alSoltarPad?.invoke(indice + 1)
        }

        //FUNCIONAMIENTO DE PADS.
        boton.setOnTouchListener { _, evento ->

            when (evento.actionMasked) {


                MotionEvent.ACTION_DOWN -> {
                    presionarPad()
                    true
                }


                MotionEvent.ACTION_MOVE -> {
                    true
                }


                MotionEvent.ACTION_UP -> {
                    soltarPad()
                    true
                }


                MotionEvent.ACTION_CANCEL -> {
                    soltarPad()
                    true
                }

                else -> true
            }
        }

        conjunto.addView(boton)

        // POSICION SLIDER
        val contenedorSlider = FrameLayout(context).apply {

            layoutParams = LinearLayout.LayoutParams(
                dp(34),
                LinearLayout.LayoutParams.MATCH_PARENT
            ).apply {
                marginStart = dp(4)
            }

            clipChildren = false
            clipToPadding = false
        }

        // VOLUMEN
        val slider = SeekBar(context).apply {

            max = 100

            progress = volumenes[indice].coerceIn(0, 100)

            rotation = 270f

            // Permitir ajustes individuales de un punto.
            isEnabled = !modoEdicion

            // Evitar que el progreso se limite visualmente.
            splitTrack = false

            layoutParams = FrameLayout.LayoutParams(
                dp(120),
                dp(35),
                Gravity.CENTER
            )
        }

        slider.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {

                    if (fromUser) {

                        volumenes[indice] = progress

                        // Guardar el volumen de este pad.
                        almacenamiento.guardarVolumen(
                            preset,
                            indice,
                            progress
                        )

                        alCambiarVolumen?.invoke(
                            indice + 1,
                            progress
                        )
                    }
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {}

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {}
            }
        )

        slidersVolumen.add(slider)

        contenedorSlider.addView(slider)
        conjunto.addView(contenedorSlider)

        // VISUALIZACION Y DISTRIBUCION DE PADS
        val fila = indice / columnas
        val columna = indice % columnas

        val parametros = GridLayout.LayoutParams().apply {

            width = 0
            height = 0

            columnSpec = GridLayout.spec(
                columna,
                1,
                1f
            )

            rowSpec = GridLayout.spec(
                fila,
                1,
                1f
            )

            setMargins(
                dp(1),
                dp(1),
                dp(1),
                dp(1)
            )
        }

        conjunto.layoutParams = parametros

        contenedor.addView(conjunto)
    }

    // COLOR SEGUN PRESET Y CANTIDAD DE PADS
    private fun imagenPad(
        indice: Int,
        presionado: Boolean
    ): Int {

        // PAD SIN SONIDO
        if (!asignados[indice]) {

            return if (cantidadPads == 6) {
                R.drawable.pad6_vacio
            } else {
                R.drawable.pad8_vacio
            }
        }

        // PAD CON SONIDO
        return when (preset) {

            "azul" -> {
                if (cantidadPads == 6) {
                    if (presionado) {
                        R.drawable.pad6_azul_presionado
                    } else {
                        R.drawable.pad6_azul_asignado
                    }
                } else {
                    if (presionado) {
                        R.drawable.pad8_azul_presionado
                    } else {
                        R.drawable.pad8_azul_asignado
                    }
                }
            }

            "verde" -> {
                if (cantidadPads == 6) {
                    if (presionado) {
                        R.drawable.pad6_verde_presionado
                    } else {
                        R.drawable.pad6_verde_asignado
                    }
                } else {
                    if (presionado) {
                        R.drawable.pad8_verde_presionado
                    } else {
                        R.drawable.pad8_verde_asignado
                    }
                }
            }

            "morado" -> {
                if (cantidadPads == 6) {
                    if (presionado) {
                        R.drawable.pad6_morado_presionado
                    } else {
                        R.drawable.pad6_morado_asignado
                    }
                } else {
                    if (presionado) {
                        R.drawable.pad8_morado_presionado
                    } else {
                        R.drawable.pad8_morado_asignado
                    }
                }
            }

            else -> {
                if (cantidadPads == 6) {
                    R.drawable.pad6_vacio
                } else {
                    R.drawable.pad8_vacio
                }
            }
        }
    }

    //ACTUALIZAR VISUAL PADS
    private fun actualizarImagen(indice: Int) {

        if (indice !in botonesPads.indices) return

        botonesPads[indice].setImageResource(
            imagenPad(indice, false)
        )
    }

    // Convertir dp a píxeles.
    private fun dp(valor: Int): Int {
        return (
                valor * context.resources.displayMetrics.density
                ).toInt()
    }
}

package com.example.androidmidi

import android.app.Activity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView

class Menu(
    private val activity: Activity,
    private val pantalla: View,
    private val alCambiarModo: (Boolean) -> Unit,
    private val alCambiarCantidadPads: (Int) -> Unit = {},
    private val alCambiarPreset: (String) -> Unit = {},
    private val alVolverInicio: () -> Unit = {}

) {
    private val botonTutorial =
        pantalla.findViewById<ImageButton>(R.id.btnTutorial)
    private val contenedor =
        pantalla.findViewById<FrameLayout>(R.id.contenedorBloqueo)

    private val candado =
        pantalla.findViewById<ImageView>(R.id.controlSliderBloqueo)

    private val botonMenu =
        pantalla.findViewById<ImageButton>(R.id.btnMenu)

    private val barraCompleta =
        pantalla.findViewById<FrameLayout>(R.id.barraCompleta)

    private val botonPads6 =
        pantalla.findViewById<ImageButton>(R.id.btnPads6)

    private val botonPads8 =
        pantalla.findViewById<ImageButton>(R.id.btnPads8)

    private val botonPresetAzul =
        pantalla.findViewById<ImageButton>(R.id.btnPresetInicial)

    private val botonPresetVerde =
        pantalla.findViewById<ImageButton>(R.id.btnPresetVerde)

    private val botonPresetMorado =
        pantalla.findViewById<ImageButton>(R.id.btnPresetMorado)

    private val botonVolverInicio =
        pantalla.findViewById<ImageButton>(R.id.btnVolverInicio)

    private var modoEdicion = false
    private var desplazamientoInicial = 0f

    private fun limiteSuperior(): Float {
        return -candado.top.toFloat()
    }

    private fun limiteInferior(): Float {
        return (
                contenedor.height -
                        candado.height -
                        candado.top
                ).toFloat()
    }

    fun iniciar() {

        contenedor.post {
            candado.translationY = limiteInferior()
            modoUtilizacion()
        }

        botonMenu.setOnClickListener {
            if (barraCompleta.visibility == View.VISIBLE) {
                barraCompleta.visibility = View.GONE
            } else {
                barraCompleta.visibility = View.VISIBLE
            }
        }

        botonPads6.setOnClickListener {
            alCambiarCantidadPads(6)
        }

        botonPads8.setOnClickListener {
            alCambiarCantidadPads(8)
        }

        botonPresetAzul.setOnClickListener {
            alCambiarPreset("azul")
        }

        botonPresetVerde.setOnClickListener {
            alCambiarPreset("verde")
        }

        botonPresetMorado.setOnClickListener {
            alCambiarPreset("morado")
        }

        botonVolverInicio.setOnClickListener {
            alVolverInicio()
        }


        contenedor.setOnTouchListener { _, evento ->
            manejarMovimiento(evento, false)
        }

        candado.setOnTouchListener { _, evento ->
            manejarMovimiento(evento, true)
        }

        botonTutorial.setOnClickListener {
            Tutorial(activity).mostrar()
        }
    }

    private fun manejarMovimiento(
        evento: MotionEvent,
        desdeCandado: Boolean
    ): Boolean {

        val ubicacion = IntArray(2)
        contenedor.getLocationOnScreen(ubicacion)

        when (evento.action) {

            MotionEvent.ACTION_DOWN -> {

                desplazamientoInicial =
                    if (desdeCandado) {

                        val ubicacionCandado = IntArray(2)

                        candado.getLocationOnScreen(
                            ubicacionCandado
                        )

                        evento.rawY - ubicacionCandado[1]

                    } else {
                        candado.height / 2f
                    }

                return true
            }

            MotionEvent.ACTION_MOVE -> {

                val posicionDedo =
                    evento.rawY - ubicacion[1]

                val posicionDeseada =
                    posicionDedo - desplazamientoInicial

                val nuevaPosicion =
                    posicionDeseada - candado.top

                candado.translationY =
                    nuevaPosicion.coerceIn(
                        limiteSuperior(),
                        limiteInferior()
                    )

                if (
                    candado.translationY <=
                    limiteSuperior() + 1f
                ) {
                    modoEdicion()
                } else {
                    modoUtilizacion()
                }

                return true
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {

                if (
                    candado.translationY <=
                    limiteSuperior() + 1f
                ) {
                    candado.translationY = limiteSuperior()
                    modoEdicion()
                } else {
                    candado.translationY = limiteInferior()
                    modoUtilizacion()
                }

                return true
            }
        }

        return true
    }

    // MODO EDICION.
    private fun modoEdicion() {

        if (modoEdicion) return

        modoEdicion = true

        candado.setImageResource(
            R.drawable.candado_abierto
        )

        botonMenu.visibility = View.VISIBLE
        barraCompleta.visibility = View.GONE

        alCambiarModo(true)
    }

    // MODO UTILIZACION.
    private fun modoUtilizacion() {

        modoEdicion = false

        candado.setImageResource(
            R.drawable.candado_cerrado
        )

        botonMenu.visibility = View.GONE
        barraCompleta.visibility = View.GONE

        alCambiarModo(false)
    }
}

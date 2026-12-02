package com.example.androidmidi

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout

class Tutorial(
    private val activity: Activity
) {

    private val preferencias = activity.getSharedPreferences(
        "configuracion_tutorial",
        Context.MODE_PRIVATE
    )

    private val claveTutorial = "tutorial_completado"

    // IMAGENES
    private val imagenes = listOf(
        R.drawable.tutorial_1,
        R.drawable.tutorial_2,
        R.drawable.tutorial_3,
        R.drawable.tutorial_4,
        R.drawable.tutorial_5,
        R.drawable.tutorial_6,
        R.drawable.tutorial_7,
        R.drawable.tutorial_8,
        R.drawable.tutorial_9,
        R.drawable.tutorial_10
    )

    // TUTORIAL OBLIGATORIO LA PRIMERA VEZ
    fun mostrarSiEsPrimeraVez() {

        val completado = preferencias.getBoolean(
            claveTutorial,
            false
        )

        if (!completado) {
            mostrar(obligatorio = true)
        }
    }

    // MOSTRAR TUTORIAL
    fun mostrar(obligatorio: Boolean = false) {

        val dialog = Dialog(activity)

        dialog.setContentView(
            crearContenido(dialog, obligatorio)
        )

        dialog.setCancelable(!obligatorio)
        dialog.setCanceledOnTouchOutside(!obligatorio)

        // CONFIGURACION PANTALLA COMPLETA
        dialog.window?.let { ventana ->

            ventana.setBackgroundDrawableResource(
                android.R.color.black
            )

            ventana.setDimAmount(0f)

            ventana.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
        }

        dialog.show()


        aplicarModoInmersivo(dialog)


        dialog.window?.decorView?.setOnSystemUiVisibilityChangeListener {
            aplicarModoInmersivo(dialog)
        }
    }

    // CONTENIDO TUTORIAL
    private fun crearContenido(
        dialog: Dialog,
        obligatorio: Boolean
    ): View {

        var imagenActual = 0

        val contenedor = LinearLayout(activity).apply {

            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        // IMAGENES DEL TUTORIAL
        val imagen = ImageView(activity).apply {

            setImageResource(imagenes[imagenActual])

            scaleType = ImageView.ScaleType.FIT_CENTER

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        contenedor.addView(imagen)

        // POSICION DE LOS BOTONES
        val barraBotones = LinearLayout(activity).apply {

            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(
                dp(16),
                dp(8),
                dp(16),
                dp(16)
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(70)
            )
        }

        // BOTON PARA SKIPEAR TUTORIAL
        val botonCerrar = Button(activity).apply {

            text = "Cerrar"
            setTextColor(Color.WHITE)
            textSize = 14f

            background = crearFondoBoton(
                Color.rgb(65, 65, 65)
            )

            visibility = if (obligatorio) {
                View.GONE
            } else {
                View.VISIBLE
            }

            setOnClickListener {
                dialog.dismiss()
            }
        }

        barraBotones.addView(
            botonCerrar,
            LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            ).apply {
                marginEnd = dp(12)
            }
        )

        // BOTON PARA NAVEGAR EN EL TUTORIAL
        val botonSiguiente = ImageButton(activity).apply {

            setImageResource(
                android.R.drawable.ic_media_next
            )

            background = crearFondoBoton(
                Color.rgb(65, 65, 65)
            )

            scaleType = ImageView.ScaleType.CENTER

            contentDescription = "Siguiente imagen"

            layoutParams = LinearLayout.LayoutParams(
                dp(55),
                dp(48)
            )
        }

        botonSiguiente.setOnClickListener {

            if (imagenActual < imagenes.size - 1) {

                imagenActual++

                imagen.setImageResource(
                    imagenes[imagenActual]
                )

                // AVISAR QEU TUTORIAL ESTA COMPLETO
                if (imagenActual == imagenes.size - 1) {
                    botonSiguiente.contentDescription = "Finalizar tutorial"
                }

            } else {

                // COMPROBAR SI TUTORIAL SE HIZO OBLIGATORIAMENTE
                preferencias.edit()
                    .putBoolean(claveTutorial, true)
                    .apply()

                dialog.dismiss()
            }
        }

        barraBotones.addView(botonSiguiente)

        contenedor.addView(barraBotones)

        return contenedor
    }

    // PANTALLA COMPLETA
    private fun aplicarModoInmersivo(dialog: Dialog) {

        val decorView = dialog.window?.decorView ?: return

        decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
    }

    // BOTON DE PASO AL SIGIENTE
    private fun crearFondoBoton(color: Int): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(12).toFloat()
        }
    }

    // Convertir dp a píxeles.
    private fun dp(valor: Int): Int {

        return (
                valor * activity.resources.displayMetrics.density
                ).toInt()
    }
}

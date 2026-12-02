package com.example.androidmidi

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.GridLayout
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var padsActuales: Pads? = null

    private val almacenamiento by lazy {
        Presets(this)
    }

    private var menuActual: Menu? = null
    private var bibliotecaActual: Biblioteca? = null

    private val reproductores = mutableMapOf<Int, MediaPlayer>()

    private val padsPresionados = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        activarPantallaCompleta()
        mostrarPantallaPrincipal()

        Tutorial(this).mostrarSiEsPrimeraVez()
    }

    // MOSTRAR PANTALLA PRINCIPAL
    private fun mostrarPantallaPrincipal() {

        setContentView(R.layout.activity_main)

        val btnInicio = findViewById<Button>(R.id.btnInicio)
        val btnPreset1 = findViewById<Button>(R.id.btnPreset1Inicio)
        val btnPreset3 = findViewById<Button>(R.id.btnPreset3Inicio)

        btnInicio.setOnClickListener {
            abrirPreset(R.layout.activity_azul, "azul")
        }

        btnPreset1.setOnClickListener {
            abrirPreset(R.layout.activity_verde, "verde")
        }

        btnPreset3.setOnClickListener {
            abrirPreset(R.layout.activity_morado, "morado")
        }
    }

    // ABRIR UN PRESET
    private fun abrirPreset(
        pantalla: Int,
        nombrePreset: String
    ) {

        detenerTodosLosSonidos()

        setContentView(pantalla)

        val contenedorPads =
            findViewById<GridLayout>(R.id.contenedorPads)

        padsActuales = Pads(
            this,
            contenedorPads,
            nombrePreset,
            almacenamiento
        )

        bibliotecaActual = Biblioteca(
            this,
            padsActuales!!,
            {
                padsActuales?.obtenerCantidadPads() ?: 6
            },
            nombrePreset,
            almacenamiento
        )

        val menu = Menu(
            this,
            findViewById(android.R.id.content),

            // CAMBIAR MODO DE UTILIZACION Y EDICION
            alCambiarModo = { estaEnEdicion ->
                padsActuales?.establecerModoEdicion(estaEnEdicion)
            },

            // CAMBIAR CANTIDAD DE PADS
            alCambiarCantidadPads = { cantidad ->
                padsActuales?.cambiarCantidad(cantidad)
            },

            // CAMBIAR ENTRE PRESETS
            alCambiarPreset = { nuevoPreset ->

                when (nuevoPreset) {

                    "azul" -> {
                        abrirPreset(
                            R.layout.activity_azul,
                            "azul"
                        )
                    }

                    "verde" -> {
                        abrirPreset(
                            R.layout.activity_verde,
                            "verde"
                        )
                    }

                    "morado" -> {
                        abrirPreset(
                            R.layout.activity_morado,
                            "morado"
                        )
                    }
                }
            },

            // VOLVER A LA PANTALLA PRINCIPAL
            alVolverInicio = {

                detenerTodosLosSonidos()

                padsActuales = null
                menuActual = null
                bibliotecaActual = null

                mostrarPantallaPrincipal()
            }
        )

        menuActual = menu
        menu.iniciar()

        // CONECTAR BOTON DE BIBLIOTECA
        val btnBiblioteca =
            findViewById<ImageButton>(R.id.btnBiblioteca)

        btnBiblioteca.setOnClickListener {
            bibliotecaActual?.mostrar()
        }

        // CUANDO SE PRESIONA UN PAD
        padsActuales?.alPresionarPad = { numeroPad ->

            val sonido =
                bibliotecaActual?.obtenerSonidoPad(numeroPad)

            if (sonido != null) {

                detenerSonidoInmediato(numeroPad)

                padsPresionados.add(numeroPad)

                reproducirSonido(numeroPad, sonido)
            }
        }

        // CUANDO SE SUELTA UN PAD
        padsActuales?.alSoltarPad = { numeroPad ->

            detenerSonido(numeroPad)
        }

        // CAMBIAR EL VOLUMEN INDIVIDUAL DE CADA PAD
        padsActuales?.alCambiarVolumen = { numeroPad, volumen ->

            val nivel = volumen / 100f

            val reproductor = reproductores[numeroPad]

            if (reproductor != null) {

                try {
                    reproductor.setVolume(nivel, nivel)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    // REPRODUCIR SONIDO DE UN PAD
    private fun reproducirSonido(numeroPad: Int, uri: Uri) {

        if (reproductores.containsKey(numeroPad)) return

        try {

            val player = MediaPlayer()

            reproductores[numeroPad] = player

            player.setDataSource(this, uri)

            player.setOnPreparedListener { reproductor ->

                if (reproductores[numeroPad] === reproductor) {

                    val volumen =
                        padsActuales?.obtenerVolumen(numeroPad) ?: 100

                    val nivel = volumen / 100f

                    reproductor.setVolume(nivel, nivel)

                    reproductor.isLooping =
                        numeroPad in padsPresionados

                    reproductor.start()

                } else {
                    reproductor.release()
                }
            }

            // CUANDO TERMINA LA REPRODUCCION
            player.setOnCompletionListener { reproductor ->

                if (reproductores[numeroPad] === reproductor) {

                    reproductores.remove(numeroPad)

                    reproductor.release()
                }
            }

            // MANEJAR ERRORES DE REPRODUCCION
            player.setOnErrorListener { reproductor, _, _ ->

                if (reproductores[numeroPad] === reproductor) {

                    reproductores.remove(numeroPad)
                }

                reproductor.release()

                true
            }

            player.prepareAsync()

        } catch (e: Exception) {

            e.printStackTrace()

            detenerSonidoInmediato(numeroPad)
        }
    }

    // SOLTAR UN PAD.
    private fun detenerSonido(numeroPad: Int) {

        padsPresionados.remove(numeroPad)

        val player = reproductores[numeroPad] ?: return

        try {

            player.isLooping = false

        } catch (e: Exception) {

            e.printStackTrace()
        }
    }

    // CORTAR INMEDIATAMENTE UN SONIDO
    private fun detenerSonidoInmediato(numeroPad: Int) {

        val player = reproductores.remove(numeroPad) ?: return

        try {

            // Evitar que se ejecuten callbacks anteriores.
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            player.setOnPreparedListener(null)

            // Intentar detener la reproducción.
            try {
                player.stop()
            } catch (_: Exception) {
            }

            player.release()

        } catch (e: Exception) {

            e.printStackTrace()
        }
    }

    // DETENER TODOS LOS SONIDOS
    private fun detenerTodosLosSonidos() {

        padsPresionados.clear()

        val reproductoresActivos =
            reproductores.values.toList()

        reproductores.clear()

        for (player in reproductoresActivos) {

            try {
                player.setOnCompletionListener(null)
                player.setOnErrorListener(null)
                player.setOnPreparedListener(null)

                try {
                    player.stop()
                } catch (_: Exception) {
                }

                player.release()

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ACTIVAR PANTALLA COMPLETA
    private fun activarPantallaCompleta() {

        window.decorView.systemUiVisibility = (
                android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                        or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
    }

    // RECIBIR ARCHIVOS WAV SELECCIONADOS
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        super.onActivityResult(requestCode, resultCode, data)

        bibliotecaActual?.procesarResultado(
            requestCode,
            resultCode,
            data
        )
    }

    // LIBERAR RECURSOS AL CERRAR LA ACTIVIDAD.
    override fun onDestroy() {

        detenerTodosLosSonidos()

        super.onDestroy()
    }
}

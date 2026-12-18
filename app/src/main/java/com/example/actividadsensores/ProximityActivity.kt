package com.example.actividadsensores

import android.content.Context
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.PowerManager
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import com.google.android.material.materialswitch.MaterialSwitch

class ProximityActivity : BaseActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var sensorProximidad: Sensor? = null

    private lateinit var txtEstado: TextView
    private lateinit var txtDistancia: TextView
    private lateinit var txtInfo: TextView
    private lateinit var switchAhorro: MaterialSwitch
    private lateinit var pantallaNegra: View

    private var wakeLock: PowerManager.WakeLock? = null
    private var usaWakeLock = false
    private var lecturas = 0

    // Ponlo en true para probar la pantalla negra simulada
    private val forzarSimulado = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_proximity)
        configurarPantalla("Modo ahorro de energía")

        txtEstado = findViewById(R.id.txt_estado)
        txtDistancia = findViewById(R.id.txt_distancia)
        txtInfo = findViewById(R.id.txt_info)
        switchAhorro = findViewById(R.id.switch_ahorro)

        // 1. Sensor de proximidad
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorProximidad = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        // 2. ¿El teléfono puede apagar la pantalla con el sensor?
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        usaWakeLock = !forzarSimulado &&
                pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)
        if (usaWakeLock) {
            wakeLock = pm.newWakeLock(
                PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "Sensores:ahorro"
            )
        }

        // 3. Capa negra (modo simulado). Se agrega sobre toda la ventana, incluida la barra
        pantallaNegra = View(this).apply {
            setBackgroundColor(Color.BLACK)
            isClickable = true
            visibility = View.GONE
            // Salida de emergencia: tocar la pantalla negra la quita
            setOnClickListener { mostrarNegro(false) }
        }
        (window.decorView as ViewGroup).addView(
            pantallaNegra,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val sensor = sensorProximidad
        if (sensor == null) {
            txtEstado.text = "Este teléfono no tiene sensor de proximidad"
            txtInfo.text = "Sin sensor de proximidad"
            switchAhorro.isEnabled = false
        } else {
            val modo = if (usaWakeLock) "apagado real (wake lock)" else "pantalla negra simulada"
            txtInfo.text = "Sensor: ${sensor.name}\nRango máximo: ${sensor.maximumRange}\nModo: $modo"
        }

        switchAhorro.setOnCheckedChangeListener { _, activado ->
            if (activado) activarAhorro() else liberarAhorro()
        }
    }

    override fun onResume() {
        super.onResume()
        sensorProximidad?.also { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
        if (switchAhorro.isChecked) activarAhorro()
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
        liberarAhorro()   // suelta el wake lock y quita la capa negra
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_PROXIMITY) return

        val distancia = event.values[0]
        // Muchos sensores solo dan "cerca" (0) o "lejos" (su rango máximo)
        val umbral = minOf(5f, event.sensor.maximumRange)
        val cubierto = distancia < umbral

        lecturas++
        txtDistancia.text = "Distancia: $distancia cm (lecturas: $lecturas)"

        if (cubierto) {
            txtEstado.text = "Cubierto"
            txtEstado.setTextColor(Color.RED)
        } else {
            txtEstado.text = "Descubierto"
            txtEstado.setTextColor(Color.rgb(46, 125, 50))
        }

        // En modo simulado la app decide cuándo poner la pantalla negra
        if (!usaWakeLock && switchAhorro.isChecked) {
            mostrarNegro(cubierto)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }

    // ----- Modo ahorro -----
    private fun activarAhorro() {
        // El timeout de 10 min evita dejar el wake lock activo por error
        wakeLock?.let { if (!it.isHeld) it.acquire(10 * 60 * 1000L) }
    }

    private fun liberarAhorro() {
        wakeLock?.let { if (it.isHeld) it.release() }
        mostrarNegro(false)
    }

    private fun mostrarNegro(mostrar: Boolean) {
        pantallaNegra.visibility = if (mostrar) View.VISIBLE else View.GONE
        val params = window.attributes
        params.screenBrightness =
            if (mostrar) 0f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = params
    }
}
package com.example.actividadsensores

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class GyroscopeActivity : BaseActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var sensorGiroscopio: Sensor? = null

    private lateinit var imgVolante: ImageView
    private lateinit var txtAngulo: TextView
    private lateinit var txtEstado: TextView

    private var angulo = 0f          // grados acumulados
    private var tiempoAnterior = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gyroscope)
        configurarPantalla("Timón con giroscopio")

        imgVolante = findViewById(R.id.img_volante)

        imgVolante = findViewById(R.id.img_volante)
        txtAngulo = findViewById(R.id.txt_angulo)
        txtEstado = findViewById(R.id.txt_estado)
        findViewById<Button>(R.id.btn_centrar).setOnClickListener { centrar() }

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorGiroscopio = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        if (sensorGiroscopio == null) {
            Toast.makeText(this, "El dispositivo no tiene giroscopio.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        tiempoAnterior = 0L
        sensorGiroscopio?.also { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_GYROSCOPE) return

        if (tiempoAnterior != 0L) {
            // El tiempo viene en nanosegundos
            val segundos = (event.timestamp - tiempoAnterior) / 1_000_000_000f
            // values[2] = velocidad de giro en el eje Z (rad/s): como un volante
            val velocidadZ = Math.toDegrees(event.values[2].toDouble()).toFloat()
            angulo += velocidadZ * segundos
            angulo = angulo.coerceIn(-180f, 180f)   // tope del volante
            actualizarVolante()
        }
        tiempoAnterior = event.timestamp
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }

    private fun actualizarVolante() {
        // Si el volante gira al revés, quita el signo "-"
        imgVolante.rotation = -angulo
        txtAngulo.text = "${angulo.toInt()}°"
        txtEstado.text = when {
            angulo > 5f -> "Girando a la izquierda"
            angulo < -5f -> "Girando a la derecha"
            else -> "Centrado"
        }
    }

    private fun centrar() {
        angulo = 0f
        actualizarVolante()
    }

    // ----- Menú y flecha para volver -----
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_giroscopio, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.li_centrar -> centrar()
        }
        return super.onOptionsItemSelected(item)
    }

    // Se ejecuta al pulsar la flecha de la barra
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
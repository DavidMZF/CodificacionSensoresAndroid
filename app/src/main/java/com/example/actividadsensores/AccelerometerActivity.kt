package com.example.actividadsensores

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import kotlin.math.sqrt

class AccelerometerActivity : BaseActivity(), SensorEventListener {

    private lateinit var sensorManager : SensorManager
    private var sensorAcelerometro: Sensor? = null

    private var pasos = 0
    private var gravedad = SensorManager.GRAVITY_EARTH
    private var movimiento = 0f
    private var enPico = false
    private var tiempoUltimoPaso = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_accelerometer)
        configurarPantalla("Contador de pasos")

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorAcelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorAcelerometro == null){
            var msg = "El dispositivo no cuenta con un acelerometro activo."
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()

        //empiezo a recibir datos del sensor
        sensorAcelerometro?.also { sensor ->
            sensorManager.registerListener(this,
                sensor,
                SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        // Detengo la lectura (ahorro bateria)
        sensorManager.unregisterListener(this)
    }

    //Configuracion en el sensor
    override fun onSensorChanged(event: SensorEvent?) {
        val txtSensor = findViewById<TextView>(R.id.txt_pasos)
        val txtEstado = findViewById<TextView>(R.id.txt_estado)

        if(event?.sensor?.type == Sensor.TYPE_ACCELEROMETER){
            var x = event.values[0]
            var y = event.values[1]
            var z = event.values[2]

            var magnitud = sqrt(x * x + y * y + z * z)

            gravedad = 0.98f * gravedad + 0.02f * magnitud
            movimiento = 0.8f * movimiento + 0.2f * (magnitud - gravedad)

            if (!enPico && movimiento > 1.2f && event.timestamp - tiempoUltimoPaso > 300_000_000L) {
                pasos++
                enPico = true
                tiempoUltimoPaso = event.timestamp
            } else if (movimiento < 0.3f) {
                enPico = false
            }

            txtSensor.text = "Pasos: $pasos"

            when {
                pasos < 10 -> {
                    txtEstado.text = "Empieza a caminar"
                }

                pasos < 50 -> {
                    txtEstado.text = "Buen ritmo"
                }

                else -> {
                    txtEstado.text = "Excelente caminata"
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, p1: Int) {
    }
}
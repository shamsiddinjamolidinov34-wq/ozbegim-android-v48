package uz.ekranoquvchi.mvp.core

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper

/** Atrofning yorug'ligini (lyuks) yorug'lik datchigidan o'lchaydi (v45). Kamera, internet va ruxsat kerak emas. */
object LightMeter {
    /** [onResult] asosiy oqimda chaqiriladi; datchik yo'q yoki javob bermasa null. */
    fun read(context: Context, onResult: (Float?) -> Unit) {
        val sm = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (sm == null || sensor == null) {
            onResult(null)
            return
        }
        val main = Handler(Looper.getMainLooper())
        var finished = false
        var last: Float? = null
        var armed = false
        lateinit var listener: SensorEventListener
        fun finish() {
            if (finished) return
            finished = true
            try {
                sm.unregisterListener(listener)
            } catch (_: Throwable) {
            }
            onResult(last)
        }
        listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.isEmpty()) return
                last = event.values[0]
                // Birinchi qiymatdan keyin qisqa kutiladi: qiymat tinchlansin
                if (!armed) {
                    armed = true
                    main.postDelayed({ finish() }, 500L)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        val ok = try {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, main)
        } catch (_: Throwable) {
            false
        }
        if (!ok) {
            finished = true
            onResult(null)
            return
        }
        main.postDelayed({ finish() }, 2000L)
    }
}

package cstjean.mobile2.carnetrando.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/** Appelle [onSecousse] quand le téléphone est secoué. */
class DetecteurSecousse(
    context: Context,
    private val onSecousse: () -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometre = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var derniereSecousse = 0L

    fun demarrer() {
        // TODO 7.3 (fiche 11) : écouter l'accéléromètre
        // Indice : sensorManager.registerListener(this, capteur, SensorManager.SENSOR_DELAY_GAME)
        accelerometre?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun arreter() {
        // TODO 7.4 (fiche 11) : arrêter d'écouter (sinon la batterie se vide)
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        // TODO 7.5 (fiche 11) : détecter une secousse
        // Indice : force = racine(x² + y² + z²) / SensorManager.GRAVITY_EARTH
        // Indice : si force > 2.5 et plus d'une seconde depuis la dernière, appeler onSecousse()
        val (x, y, z) = event.values
        val force = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val maintenant = System.currentTimeMillis()
        if (force > 2.5f && maintenant - derniereSecousse > 1000) {
            derniereSecousse = maintenant
            onSecousse()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

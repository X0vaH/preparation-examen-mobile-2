package cstjean.mobile2.carnetrando.workers

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cstjean.mobile2.carnetrando.R
import java.util.concurrent.TimeUnit

private const val CANAL_RAPPELS = "rappels"

fun creerCanalNotification(context: Context) {
    // TODO 6.2 (fiche 10) : créer le canal de notification
    // Indice : NotificationChannel(CANAL_RAPPELS, "Rappels", NotificationManager.IMPORTANCE_DEFAULT)
    // Écris ton code ici ↓

}

class RappelWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // TODO 6.3 (fiche 10) : afficher la notification, seulement si la permission est accordée
        // Indice : ContextCompat.checkSelfPermission, NotificationCompat.Builder, NotificationManagerCompat
        // Indice : textes dans R.string.notif_titre et R.string.notif_texte
        // Écris ton code ici ↓

        return Result.success()
    }
}

fun planifierRappel(context: Context) {
    // TODO 6.4 (fiche 09) : planifier RappelWorker dans 10 secondes avec WorkManager
    // Indice : OneTimeWorkRequestBuilder<RappelWorker>().setInitialDelay(...), puis enqueue
    // Écris ton code ici ↓

}

package cstjean.mobile2.carnetrando.location

import android.annotation.SuppressLint
import android.content.Context
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

data class Position(val latitude: Double, val longitude: Double)

interface ILocalisationClient {
    suspend fun obtenirPosition(): Position?
}

class LocalisationClient(private val context: Context) : ILocalisationClient {

    // La permission est demandée par l'écran avant d'appeler cette méthode.
    @SuppressLint("MissingPermission")
    override suspend fun obtenirPosition(): Position? {
        // TODO 7.2 (fiche 11) : obtenir la position actuelle avec le FusedLocationProviderClient
        // Indice : LocationServices.getFusedLocationProviderClient(context)
        // Indice : getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
        // Indice : suspendCancellableCoroutine + addOnSuccessListener / addOnFailureListener
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { suite ->
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { lieu ->
                    suite.resume(lieu?.let { Position(it.latitude, it.longitude) })
                }
                .addOnFailureListener { suite.resume(null) }
        }
    }
}

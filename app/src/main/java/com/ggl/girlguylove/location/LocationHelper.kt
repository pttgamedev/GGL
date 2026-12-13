package com.ggl.girlguylove.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

sealed class LocationCheckResult {
    data class Available(
        val latitude: Double,
        val longitude: Double,
        val isMock: Boolean
    ) : LocationCheckResult()

    data object PermissionMissing : LocationCheckResult()
    data object Unavailable : LocationCheckResult()
}

class LocationHelper(private val context: Context) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): LocationCheckResult {
        if (!hasLocationPermission()) return LocationCheckResult.PermissionMissing
        return runCatching {
            val tokenSource = CancellationTokenSource()
            val fresh = fusedClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                tokenSource.token
            ).await()
            val location: Location? = fresh ?: fusedClient.lastLocation.await()
            if (location == null) {
                LocationCheckResult.Unavailable
            } else {
                val mock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    location.isMock
                } else {
                    @Suppress("DEPRECATION")
                    location.isFromMockProvider
                }
                LocationCheckResult.Available(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    isMock = mock
                )
            }
        }.getOrElse { LocationCheckResult.Unavailable }
    }

    fun openMapsNavigation(lat: Double, lng: Double, label: String?) {
        val encodedLabel = Uri.encode(label ?: "GGL Target")
        val uri = "geo:$lat,$lng?q=$lat,$lng($encodedLabel)".toUri()
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

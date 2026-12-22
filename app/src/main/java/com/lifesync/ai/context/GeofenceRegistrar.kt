package com.lifesync.ai.context

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

class GeofenceRegistrar(private val context:Context) {
    private val client=LocationServices.getGeofencingClient(context)
    private val pendingIntent:PendingIntent get()=PendingIntent.getBroadcast(context,9412,Intent(context,PlaceGeofenceReceiver::class.java).apply {
        action="com.lifesync.ai.GEOFENCE"
    },PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
    fun hasPermissions():Boolean {
        val fine=ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
        val background=Build.VERSION.SDK_INT<29 || ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_BACKGROUND_LOCATION)==PackageManager.PERMISSION_GRANTED
        return fine && background
    }
    @Suppress("MissingPermission")
    fun refresh(onDone:(String)->Unit) {
        if(!hasPermissions()){ onDone("Allow precise location and 'Allow all the time' in Android settings first.");return }
        val places=ContextStore(context).allPlaces()
        client.removeGeofences(pendingIntent).addOnCompleteListener { removed ->
            if(!removed.isSuccessful){onDone("Could not clear previous geofences: ${removed.exception?.message}");return@addOnCompleteListener}
            if(places.isEmpty()){onDone("No saved places yet.");return@addOnCompleteListener}
            val request=GeofencingRequest.Builder().setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER).addGeofences(
                places.take(100).map { p -> Geofence.Builder().setRequestId(p.id).setCircularRegion(p.lat,p.lon,p.radius)
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                    .setLoiteringDelay(120_000).build() }
            ).build()
            client.addGeofences(request,pendingIntent).addOnSuccessListener {onDone("Monitoring ${places.size} places")}
                .addOnFailureListener {onDone("Geofence registration error: ${it.message}")}
        }
    }
}

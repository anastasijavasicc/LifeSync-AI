package com.lifesync.ai.context

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

class PlaceGeofenceReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val event=GeofencingEvent.fromIntent(intent) ?: return
        if(event.hasError()) { Log.w("LifeSyncPlaces","Geofence error: ${event.errorCode}");return }
        val transition=event.geofenceTransition
        if(transition!=Geofence.GEOFENCE_TRANSITION_ENTER && transition!=Geofence.GEOFENCE_TRANSITION_EXIT) return
        val store=ContextStore(context)
        val prefs=context.getSharedPreferences("lifesync_place_state",Context.MODE_PRIVATE)
        event.triggeringGeofences?.forEach { g ->
            val id=g.requestId
            val label=store.place(id)?.label ?: "saved place"
            if(transition==Geofence.GEOFENCE_TRANSITION_ENTER) {
                prefs.edit().putBoolean("confirmed_"+id,false).apply()
                store.event(id,"enter")
                PlaceNotifications.show(context,id,"Arrived at $label","Are you starting an activity here?",true)
            } else {
                store.event(id,"exit")
                if(prefs.getBoolean("confirmed_"+id,false)) {
                    PlaceNotifications.show(context,id,"How did $label go?","Tap to record how you feel after the activity.",false)
                    prefs.edit().putBoolean("confirmed_"+id,false).apply()
                }
            }
        }
    }
}

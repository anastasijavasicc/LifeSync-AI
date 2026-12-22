package com.lifesync.ai.context

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/** Re-register geofences after device reboot/app update if permissions remain granted. */
class PlacesRestoreReceiver:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        if(intent.action!=Intent.ACTION_BOOT_COMPLETED && intent.action!=Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending=goAsync()
        try {
            GeofenceRegistrar(context.applicationContext).refresh { result ->
                Log.i("LifeSyncPlaces","Restoration: $result")
                pending.finish()
            }
        } catch(e:Exception){Log.e("LifeSyncPlaces","Restoration failed",e);pending.finish()}
    }
}

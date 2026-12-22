package com.lifesync.ai.context

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PlaceActionReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context, intent:Intent) {
        if(intent.action!="com.lifesync.ai.PLACE_CONFIRM") return
        val id=intent.getStringExtra("place_id") ?: return
        val yes=intent.getStringExtra("answer")=="YES"
        context.getSharedPreferences("lifesync_place_state",Context.MODE_PRIVATE).edit().putBoolean("confirmed_"+id,yes).apply()
        ContextStore(context).event(id, if(yes) "activity_confirmed" else "activity_rejected")
    }
}

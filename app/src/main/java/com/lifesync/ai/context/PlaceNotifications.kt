package com.lifesync.ai.context

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lifesync.ai.R

object PlaceNotifications {
    const val CHANNEL = "lifesync_places"
    fun show(context:Context, id:String, title:String, text:String, askConfirmation:Boolean) {
        if(Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return
        val manager=context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL,"LifeSync place prompts", NotificationManager.IMPORTANCE_DEFAULT))
        val builder=NotificationCompat.Builder(context,CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(text)
            .setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_DEFAULT)
        if(askConfirmation) {
            for((answer,label) in listOf("YES" to "Yes", "NO" to "No")) {
                val pi=PendingIntent.getBroadcast(context,(id+answer).hashCode(),Intent(context,PlaceActionReceiver::class.java).apply {
                    action="com.lifesync.ai.PLACE_CONFIRM";putExtra("place_id",id);putExtra("answer",answer)
                },PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                builder.addAction(0,label,pi)
            }
        } else {
            val pi=PendingIntent.getActivity(context,id.hashCode(),Intent(context,PlaceCheckInActivity::class.java).apply {
                putExtra("place_id",id);flags=Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            builder.setContentIntent(pi).addAction(0,"Check in",pi)
        }
        NotificationManagerCompat.from(context).notify(id.hashCode(),builder.build())
    }
}

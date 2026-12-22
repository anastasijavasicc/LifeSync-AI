package com.lifesync.ai.context

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifesync.ai.ui.theme.LifeSyncAITheme

class PlaceCheckInActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val id=intent.getStringExtra("place_id")?:"unknown"
        setContent { LifeSyncAITheme {
            var mood by remember{mutableFloatStateOf(3f)}
            var energy by remember{mutableFloatStateOf(3f)}
            var stress by remember{mutableFloatStateOf(3f)}
            val label=remember(id){ContextStore(this).place(id)?.label?:"activity"}
            Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                Text("After $label",style=MaterialTheme.typography.headlineMedium)
                Text("How do you feel after this activity? These are your own answers.")
                Text("Mood: ${mood.toInt()} / 5");Slider(mood,{mood=it},valueRange=1f..5f,steps=3)
                Text("Energy: ${energy.toInt()} / 5");Slider(energy,{energy=it},valueRange=1f..5f,steps=3)
                Text("Stress: ${stress.toInt()} / 5");Slider(stress,{stress=it},valueRange=1f..5f,steps=3)
                Button(onClick={ContextStore(this@PlaceCheckInActivity).checkIn(id,mood.toInt(),energy.toInt(),stress.toInt());finish()}) {Text("Save check-in")}
            }
        } }
    }
}


package com.lifesync.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lifesync.ai.navigation.LifeSyncApp
import com.lifesync.ai.ui.theme.LifeSyncAITheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            LifeSyncAITheme {
                LifeSyncApp()
            }
        }
    }
}

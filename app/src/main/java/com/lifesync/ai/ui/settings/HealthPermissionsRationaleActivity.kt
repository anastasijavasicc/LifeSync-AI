
package com.lifesync.ai.ui.settings

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class HealthPermissionsRationaleActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val message = """
            LifeSync AI - Health Data Privacy

            LifeSync AI is an academic research prototype.

            With your permission, the app reads:
            - Step counts
            - Heart rate
            - Sleep sessions
            - Oxygen saturation
            - Active calories burned

            These measurements are used to demonstrate
            wearable data integration and analyze
            daily lifestyle habits.

            Health Connect access is read-only.

            This prototype does not upload these
            measurements to an external server.
            Data is displayed in the application.

            You can revoke access at any time
            through Health Connect settings.

            LifeSync AI is not a medical application.
        """.trimIndent()

        val textView = TextView(this).apply {
            text = message
            textSize = 16f
            setPadding(40, 48, 40, 40)
        }

        setContentView(textView)
    }
}


package com.lifesync.ai.data.preferences

import android.content.Context

//Ova klasa čuva izabrane ciljeve i vraća ih kada korisnik ponovo pokrene aplikaciju.
data class UserGoals(
    val dailySteps: Int = 8000,
    val screenTimeMinutes: Int = 120
)

class SettingsRepository(context: Context) {

    private val preferences =
        context.applicationContext.getSharedPreferences(
            "lifesync_settings",
            Context.MODE_PRIVATE
        )

    fun getGoals(): UserGoals {
        return UserGoals(
            dailySteps = preferences.getInt(
                KEY_STEPS,
                8000
            ),
            screenTimeMinutes = preferences.getInt(
                KEY_SCREEN_TIME,
                120
            )
        )
    }

    fun saveGoals(goals: UserGoals): Boolean {
        require(goals.dailySteps in listOf(6000, 8000, 10000))
        require(goals.screenTimeMinutes in listOf(120, 180, 240))

        return preferences.edit()
            .putInt(KEY_STEPS, goals.dailySteps)
            .putInt(KEY_SCREEN_TIME, goals.screenTimeMinutes)
            .commit()
    }

    companion object {
        private const val KEY_STEPS = "daily_steps_goal"
        private const val KEY_SCREEN_TIME = "screen_time_goal"
    }
}

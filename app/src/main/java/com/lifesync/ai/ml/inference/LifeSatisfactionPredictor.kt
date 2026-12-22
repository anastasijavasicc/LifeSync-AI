
package com.lifesync.ai.ml.inference

import android.content.Context
import org.json.JSONObject

class LifeSatisfactionPredictor(context: Context) {

    private val model: JSONObject = JSONObject(
        context.assets.open("lifesync_model.json")
            .bufferedReader()
            .use { it.readText() }
    )

    fun predict(
        satisfaction: Double,
        mood: Double,
        sleepQuality: String,
        hadStress: String,
        playedGames: String
    ): Double {

        require(satisfaction in 0.0..100.0)
        require(mood in 0.0..100.0)

        val inputs = mapOf(
            "previous_life_sat" to satisfaction,
            "previous_affective_valence" to mood
        )

        val categories = mapOf(
            "previous_sleep_diary_quality" to sleepQuality,
            "previous_had_stress" to hadStress,
            "previous_played24hr" to playedGames
        )

        var result = model.getDouble("intercept")

        val numeric = model.getJSONArray("numeric")

        for (i in 0 until numeric.length()) {
            val feature = numeric.getJSONObject(i)
            val name = feature.getString("name")

            val raw = inputs[name]
                ?: error("Missing numeric input: $name")

            val scaled = (
                    raw - feature.getDouble("mean")
                    ) / feature.getDouble("scale")

            result += scaled *
                    feature.getDouble("coefficient")
        }

        val categorical = model.getJSONArray("categorical")

        for (i in 0 until categorical.length()) {
            val feature = categorical.getJSONObject(i)
            val name = feature.getString("name")

            val chosen = categories[name]
                ?: error("Missing category: $name")

            val weights = feature.getJSONObject("weights")

            require(weights.has(chosen)) {
                "Unsupported value '$chosen' for $name"
            }

            result += weights.getDouble(chosen)
        }

        return result.coerceIn(0.0, 100.0)
    }
}

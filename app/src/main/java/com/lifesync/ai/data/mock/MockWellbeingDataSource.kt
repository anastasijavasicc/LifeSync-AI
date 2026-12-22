
package com.lifesync.ai.data.mock

import com.lifesync.ai.domain.model.DailyWellbeingData
import java.time.LocalDate

object MockWellbeingDataSource {

    fun getLastSevenDays(): List<DailyWellbeingData> {

        val today = LocalDate.now()

        return listOf(
            DailyWellbeingData(
                date = today.minusDays(6),
                sleepMinutes = 445,
                steps = 6840,
                averageHeartRate = 72,
                screenTimeMinutes = 255,
                socialMediaMinutes = 140
            ),
            DailyWellbeingData(
                date = today.minusDays(5),
                sleepMinutes = 390,
                steps = 4200,
                averageHeartRate = 76,
                screenTimeMinutes = 310,
                socialMediaMinutes = 190
            ),
            DailyWellbeingData(
                date = today.minusDays(4),
                sleepMinutes = 480,
                steps = 9200,
                averageHeartRate = 69,
                screenTimeMinutes = 190,
                socialMediaMinutes = 90
            ),
            DailyWellbeingData(
                date = today.minusDays(3),
                sleepMinutes = 420,
                steps = 6100,
                averageHeartRate = 73,
                screenTimeMinutes = 240,
                socialMediaMinutes = 130
            ),
            DailyWellbeingData(
                date = today.minusDays(2),
                sleepMinutes = 360,
                steps = 3800,
                averageHeartRate = 79,
                screenTimeMinutes = 360,
                socialMediaMinutes = 240
            ),
            DailyWellbeingData(
                date = today.minusDays(1),
                sleepMinutes = 510,
                steps = 10500,
                averageHeartRate = 67,
                screenTimeMinutes = 165,
                socialMediaMinutes = 75
            ),
            DailyWellbeingData(
                date = today,
                sleepMinutes = 450,
                steps = 7500,
                averageHeartRate = 71,
                screenTimeMinutes = 220,
                socialMediaMinutes = 115
            )
        )
    }
}

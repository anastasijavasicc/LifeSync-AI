
package com.lifesync.ai.domain.repository

import com.lifesync.ai.domain.model.DailyWellbeingData
import java.time.LocalDate

interface WellbeingRepository {

    fun getDailyData(
        date: LocalDate
    ): DailyWellbeingData?

    fun getDataForPeriod(
        startDate: LocalDate,
        endDate: LocalDate
    ): List<DailyWellbeingData>
}

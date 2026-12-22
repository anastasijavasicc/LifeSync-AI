
package com.lifesync.ai.data.repository

import com.lifesync.ai.data.mock.MockWellbeingDataSource
import com.lifesync.ai.domain.model.DailyWellbeingData
import com.lifesync.ai.domain.repository.WellbeingRepository
import java.time.LocalDate

class WellbeingRepositoryImpl : WellbeingRepository {

    override fun getDailyData(
        date: LocalDate
    ): DailyWellbeingData? {

        return MockWellbeingDataSource
            .getLastSevenDays()
            .find { it.date == date }
    }

    override fun getDataForPeriod(
        startDate: LocalDate,
        endDate: LocalDate
    ): List<DailyWellbeingData> {

        return MockWellbeingDataSource
            .getLastSevenDays()
            .filter { data ->
                !data.date.isBefore(startDate) &&
                        !data.date.isAfter(endDate)
            }
            .sortedBy { it.date }
    }
}

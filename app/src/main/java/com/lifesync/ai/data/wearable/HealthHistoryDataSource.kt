
package com.lifesync.ai.data.wearable

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId

data class DailyHistoryPoint(
    val date: LocalDate,
    val steps: Long?,
    val sleepMinutes: Long?
)

class HealthHistoryDataSource(context: Context) {

    private val client = HealthConnectClient.getOrCreate(
        context.applicationContext
    )

    suspend fun readHistory(
        firstDay: LocalDate,
        lastDay: LocalDate
    ): List<DailyHistoryPoint> {

        require(!lastDay.isBefore(firstDay))

        val zone = ZoneId.systemDefault()

        // 1. Grupisanje koraka po kalendarskom danu
        val stepBuckets = client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(
                metrics = setOf(
                    StepsRecord.COUNT_TOTAL
                ),
                timeRangeFilter = TimeRangeFilter.between(
                    firstDay.atStartOfDay(),
                    lastDay.plusDays(1).atStartOfDay()
                ),
                timeRangeSlicer = Period.ofDays(1)
            )
        )

        val stepsByDate = stepBuckets.mapNotNull { bucket ->
            val count = bucket.result[
                StepsRecord.COUNT_TOTAL
            ]

            count?.let {
                bucket.startTime.toLocalDate() to it
            }
        }.toMap()

        // 2. Ucitavanje sesija spavanja u jednom
        // paginiranom upitu umesto upita za svaki dan.
        val startInstant = firstDay
            .minusDays(1)
            .atStartOfDay(zone)
            .toInstant()

        val endInstant = lastDay
            .plusDays(1)
            .atStartOfDay(zone)
            .toInstant()

        val sessions = mutableListOf<SleepSessionRecord>()
        var pageToken: String? = null

        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(
                        startInstant,
                        endInstant
                    ),
                    pageSize = 500,
                    pageToken = pageToken
                )
            )

            sessions.addAll(response.records)
            pageToken = response.pageToken

        } while (pageToken != null)

        // Spavanje pripada danu kada se
        // sesija zavrsila.
        val sleepByDate = sessions
            .groupBy {
                it.endTime.atZone(zone).toLocalDate()
            }
            .mapValues { (_, dailySessions) ->
                dailySessions.sumOf {
                    java.time.Duration.between(
                        it.startTime,
                        it.endTime
                    ).toMinutes().coerceAtLeast(0L)
                }
            }

        // 3. Svaki datum se prikazuje zasebno.
        return generateSequence(firstDay) {
            if (it.isBefore(lastDay)) {
                it.plusDays(1)
            } else {
                null
            }
        }.map { date ->
            DailyHistoryPoint(
                date = date,
                steps = stepsByDate[date],
                sleepMinutes = sleepByDate[date]
            )
        }.toList()
    }
}

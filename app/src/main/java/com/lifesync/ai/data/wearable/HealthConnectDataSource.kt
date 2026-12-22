
package com.lifesync.ai.data.wearable

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class WearableSnapshot(
    val date: LocalDate,
    val steps: Long?,
    val averageHeartRate: Long?,
    val sleepMinutes: Long?,
    val oxygenSaturation: Double?,
    val activeCalories: Double?
)

class HealthConnectDataSource(context: Context) {

    private val client = HealthConnectClient.getOrCreate(
        context.applicationContext
    )

    suspend fun getGrantedPermissions(): Set<String> {
        return client.permissionController
            .getGrantedPermissions()
    }

    // Zadrzavamo i staru metodu radi kompatibilnosti
    suspend fun readSnapshot(): WearableSnapshot {
        return readDay(LocalDate.now())
    }

    suspend fun readDay(date: LocalDate): WearableSnapshot {
        require(!date.isAfter(LocalDate.now())) {
            "Future dates are not supported."
        }

        val zone = ZoneId.systemDefault()

        val start = date
            .atStartOfDay(zone)
            .toInstant()

        val nextDay = date.plusDays(1)
            .atStartOfDay(zone)
            .toInstant()

        val end = if (date == LocalDate.now()) {
            Instant.now()
        } else {
            nextDay
        }

        val daily = client.aggregate(
            AggregateRequest(
                metrics = setOf(
                    StepsRecord.COUNT_TOTAL,
                    HeartRateRecord.BPM_AVG,
                    ActiveCaloriesBurnedRecord
                        .ACTIVE_CALORIES_TOTAL
                ),
                timeRangeFilter = TimeRangeFilter.between(
                    start,
                    end
                )
            )
        )

        // Sesije spavanja koje su zavrsene
        // tokom izabranog dana.
        val sleepSessions = readAllSleepSessions(
            start.minus(Duration.ofDays(1)),
            end
        ).filter {
            !it.endTime.isBefore(start) &&
                    it.endTime.isBefore(end)
        }

        val sleepMinutes = if (sleepSessions.isEmpty()) {
            null
        } else {
            sleepSessions.sumOf { session ->
                Duration.between(
                    session.startTime,
                    session.endTime
                ).toMinutes().coerceAtLeast(0)
            }
        }

        val oxygenRecords = readAllOxygen(
            start,
            end
        )

        val lastOxygen = oxygenRecords.maxByOrNull {
            it.time
        }

        return WearableSnapshot(
            date = date,
            steps = daily[StepsRecord.COUNT_TOTAL],
            averageHeartRate =
                daily[HeartRateRecord.BPM_AVG],
            sleepMinutes = sleepMinutes,
            oxygenSaturation =
                lastOxygen?.percentage?.value,
            activeCalories = daily[
                ActiveCaloriesBurnedRecord
                    .ACTIVE_CALORIES_TOTAL
            ]?.inKilocalories
        )
    }

    private suspend fun readAllSleepSessions(
        start: Instant,
        end: Instant
    ): List<SleepSessionRecord> {
        val result = mutableListOf<SleepSessionRecord>()
        var nextPage: String? = null

        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter =
                        TimeRangeFilter.between(start, end),
                    pageSize = 500,
                    pageToken = nextPage
                )
            )

            result.addAll(response.records)
            nextPage = response.pageToken
        } while (nextPage != null)

        return result
    }

    private suspend fun readAllOxygen(
        start: Instant,
        end: Instant
    ): List<OxygenSaturationRecord> {
        val result =
            mutableListOf<OxygenSaturationRecord>()

        var nextPage: String? = null

        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType =
                        OxygenSaturationRecord::class,
                    timeRangeFilter =
                        TimeRangeFilter.between(start, end),
                    pageSize = 500,
                    pageToken = nextPage
                )
            )

            result.addAll(response.records)
            nextPage = response.pageToken
        } while (nextPage != null)

        return result
    }
}

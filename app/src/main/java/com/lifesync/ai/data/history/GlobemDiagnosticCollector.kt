package com.lifesync.ai.data.history

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Diagnostics only: NOT training-compatible GLOBEM model features. */
data class GlobemDiagnosticDay(
    val date: LocalDate,
    val androidUnlockEvents: Int?,
    val observedUnlockedMinutes: Long?,
    val exerciseSessionMinutes: Long?,
    val stageBasedSleepEfficiency: Double?
)

data class GlobemDiagnosticReport(
    val days: List<GlobemDiagnosticDay>,
    val usageAccessGranted: Boolean,
    val exerciseAccessGranted: Boolean,
    val notes: List<String>
) {
    fun daysWithUnlockEvents() = days.count { it.androidUnlockEvents != null }
    fun daysWithExerciseSessions() = days.count { it.exerciseSessionMinutes != null }
    fun daysWithSleepStages() = days.count { it.stageBasedSleepEfficiency != null }
}

class GlobemDiagnosticCollector(context: Context) {
    private val appContext = context.applicationContext
    private val zone = ZoneId.systemDefault()
    private val hc by lazy { HealthConnectClient.getOrCreate(appContext) }
    private val usage by lazy {
        appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    }

    private fun hasUsageAccess(): Boolean {
        val ops = appContext.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return ops.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName
        ) == AppOpsManager.MODE_ALLOWED
    }

    suspend fun inspect(assessmentDate: LocalDate): GlobemDiagnosticReport {
        require(!assessmentDate.isAfter(LocalDate.now()))
        val phoneAllowed = hasUsageAccess()
        val notes = mutableListOf<String>()
        val granted = try { hc.permissionController.getGrantedPermissions() }
            catch (e: Exception) {
                notes.add("Health Connect permissions unavailable: ${e.javaClass.simpleName}")
                emptySet()
            }
        val canReadSleep = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted
        val canReadExercise = HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted
        if (!phoneAllowed) notes.add("Grant Android Usage Access to inspect screen unlock events.")
        if (!canReadSleep) notes.add("Health Connect sleep permission missing.")
        if (!canReadExercise) notes.add("Optional Health Connect exercise permission missing; re-grant permission after adding it.")
        val days = (7 downTo 1).map { daysBefore ->
            val day = assessmentDate.minusDays(daysBefore.toLong())
            val boundsStart = day.atStartOfDay(zone).toInstant()
            val boundsEnd = day.plusDays(1).atStartOfDay(zone).toInstant()
            val phone = if (phoneAllowed) {
                try { readPhone(boundsStart, boundsEnd) }
                catch (e: Exception) {
                    notes.add("Unlock events unavailable for $day: ${e.javaClass.simpleName}")
                    null
                }
            } else null
            val sleep = if (canReadSleep) {
                try { readSleepStageEfficiency(boundsStart, boundsEnd) }
                catch (e: Exception) {
                    notes.add("Sleep stages unavailable for $day: ${e.javaClass.simpleName}")
                    null
                }
            } else null
            val exercise = if (canReadExercise) {
                try { readExerciseSessionMinutes(boundsStart, boundsEnd) }
                catch (e: Exception) {
                    notes.add("Exercise sessions unavailable for $day: ${e.javaClass.simpleName}")
                    null
                }
            } else null
            GlobemDiagnosticDay(day, phone?.first, phone?.second, exercise, sleep)
        }
        notes.add("Android unlock timing and exercise sessions are candidate proxies, NOT verified GLOBEM features.")
        notes.add("Missing event history is unknown, not zero; sleep stage efficiency needs training-definition validation.")
        return GlobemDiagnosticReport(days, phoneAllowed, canReadExercise, notes.distinct())
    }

    private fun readPhone(start: Instant, end: Instant): Pair<Int, Long>? {
        // Android can retain only a subset of older events. No events != zero unlocks.
        val events = usage.queryEvents(start.toEpochMilli(), end.toEpochMilli()) ?: return null
        val e = UsageEvents.Event()
        var sawAny = false
        var unlocks = 0
        var openAt: Long? = null
        var elapsedMs = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.KEYGUARD_HIDDEN -> {
                    sawAny = true
                    unlocks++
                    if (openAt == null) openAt = e.timeStamp
                }
                UsageEvents.Event.KEYGUARD_SHOWN,
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    sawAny = true
                    openAt?.let { elapsedMs += (e.timeStamp - it).coerceAtLeast(0L) }
                    openAt = null
                }
                UsageEvents.Event.SCREEN_INTERACTIVE -> sawAny = true
            }
        }
        if (!sawAny) return null
        // Ongoing sessions are NOT closed at midnight: duration is a measured lower bound.
        // A count is meaningful only as observed event count, never assumed exhaustive.
        return unlocks to (elapsedMs / 60_000L)
    }

    private suspend fun readSleepStageEfficiency(start: Instant, end: Instant): Double? {
        // Sleep belongs to the day on which the session ended, as elsewhere in LifeSync.
        val sessions = readRecords(
            SleepSessionRecord::class, start.minus(Duration.ofDays(1)), end
        ).filter { it.endTime >= start && it.endTime < end }
        var asleepMs = 0L
        var sessionMs = 0L
        for (session in sessions) {
            if (session.stages.isEmpty()) continue
            val fullMs = Duration.between(session.startTime, session.endTime).toMillis()
            if (fullMs <= 0L) continue
            val sleepMs = session.stages.filter { stage ->
                stage.stage == SleepSessionRecord.STAGE_TYPE_SLEEPING ||
                stage.stage == SleepSessionRecord.STAGE_TYPE_LIGHT ||
                stage.stage == SleepSessionRecord.STAGE_TYPE_DEEP ||
                stage.stage == SleepSessionRecord.STAGE_TYPE_REM
            }.sumOf { Duration.between(it.startTime, it.endTime).toMillis().coerceAtLeast(0L) }
            // Only calculate when staged time actually exists; do not assert full coverage.
            if (sleepMs <= 0L || sleepMs > fullMs) continue
            asleepMs += sleepMs
            sessionMs += fullMs
        }
        return if (sessionMs > 0L) (100.0 * asleepMs / sessionMs).coerceIn(0.0, 100.0) else null
    }

    private suspend fun readExerciseSessionMinutes(start: Instant, end: Instant): Long? {
        val sessions = readRecords(ExerciseSessionRecord::class, start, end)
        if (sessions.isEmpty()) return null // unknown, not a measured zero
        return sessions.sumOf { session ->
            val a = maxOf(session.startTime, start)
            val b = minOf(session.endTime, end)
            if (b > a) Duration.between(a, b).toMinutes() else 0L
        }
    }

    private suspend fun <T : androidx.health.connect.client.records.Record> readRecords(
        type: kotlin.reflect.KClass<T>, start: Instant, end: Instant
    ): List<T> {
        val all = mutableListOf<T>()
        var token: String? = null
        do {
            val page = hc.readRecords(ReadRecordsRequest(
                recordType = type,
                timeRangeFilter = TimeRangeFilter.between(start, end),
                pageSize = 500,
                pageToken = token
            ))
            all += page.records
            token = page.pageToken
        } while (token != null)
        return all
    }
}


package com.lifesync.ai.data.screentime

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import java.time.LocalDate
import java.time.ZoneId

data class AppUsageItem(
    val packageName: String,
    val displayName: String,
    val durationMinutes: Long
)

data class ScreenTimeResult(
    val date: LocalDate,
    val totalMinutes: Long,
    val apps: List<AppUsageItem>
)

class AndroidUsageDataSource(
    private val context: Context
) {

    private val usageManager =
        context.getSystemService(
            Context.USAGE_STATS_SERVICE
        ) as UsageStatsManager

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(
            Context.APP_OPS_SERVICE
        ) as AppOpsManager

        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )

        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getTodayScreenTime(): ScreenTimeResult {
        check(hasUsageAccess()) {
            "Usage access permission is not granted."
        }

        val today = LocalDate.now()
        val start = today
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val end = System.currentTimeMillis()

        val usageByPackage =
            usageManager.queryAndAggregateUsageStats(
                start,
                end
            )

        val apps = usageByPackage.values
            .mapNotNull { usage ->
                val minutes =
                    usage.totalTimeInForeground / 60_000L

                if (minutes <= 0L) {
                    null
                } else {
                    AppUsageItem(
                        packageName = usage.packageName,
                        displayName = getAppName(
                            usage.packageName
                        ),
                        durationMinutes = minutes
                    )
                }
            }
            .sortedByDescending {
                it.durationMinutes
            }

        return ScreenTimeResult(
            date = today,
            totalMinutes = apps.sumOf {
                it.durationMinutes
            },
            apps = apps
        )
    }

    private fun getAppName(
        packageName: String
    ): String {
        return try {
            val pm = context.packageManager

            val applicationInfo =
                pm.getApplicationInfo(
                    packageName,
                    0
                )

            pm.getApplicationLabel(
                applicationInfo
            ).toString()

        } catch (e: Exception) {
            // Neke aplikacije nisu vidljive
            // preko PackageManager API-ja.
            packageName.substringAfterLast(".")
        }
    }
}

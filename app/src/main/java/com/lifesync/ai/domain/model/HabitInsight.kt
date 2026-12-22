
package com.lifesync.ai.domain.model

enum class InsightType {
    SLEEP,
    ACTIVITY,
    DIGITAL,
    POSITIVE
}

data class HabitInsight(
    val type: InsightType,
    val title: String,
    val description: String
)

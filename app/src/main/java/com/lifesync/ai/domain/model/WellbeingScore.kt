
package com.lifesync.ai.domain.model

data class WellbeingScore(
    val totalScore: Int,
    val sleepScore: Int,
    val activityScore: Int,
    val digitalScore: Int
)

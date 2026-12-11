package com.ggl.girlguylove.domain

import com.ggl.girlguylove.R
import kotlin.random.Random

object WorkoutMissionLibrary {
    val allWorkouts: List<WorkoutMissionTemplate> = listOf(
        WorkoutMissionTemplate("wo_1", R.string.workout_1_title, R.string.workout_1_desc, durationSeconds = 180),
        WorkoutMissionTemplate("wo_2", R.string.workout_2_title, R.string.workout_2_desc, durationSeconds = 180),
        WorkoutMissionTemplate("wo_3", R.string.workout_3_title, R.string.workout_3_desc, durationSeconds = 90, suggestedSeconds = 90),
        WorkoutMissionTemplate("wo_4", R.string.workout_4_title, R.string.workout_4_desc, durationSeconds = 120),
        WorkoutMissionTemplate("wo_5", R.string.workout_5_title, R.string.workout_5_desc, durationSeconds = 300),
        WorkoutMissionTemplate("wo_6", R.string.workout_6_title, R.string.workout_6_desc, durationSeconds = 1500),
        WorkoutMissionTemplate("wo_7", R.string.workout_7_title, R.string.workout_7_desc, durationSeconds = 60, suggestedSeconds = 60),
        WorkoutMissionTemplate("wo_8", R.string.workout_8_title, R.string.workout_8_desc, durationSeconds = 600)
    )

    fun dailyWorkouts(dayKey: String, offset: Int = 0, count: Int = 4): List<WorkoutMissionTemplate> {
        val seed = (dayKey.hashCode().toLong() * 17L) + offset * 43L
        return allWorkouts.shuffled(Random(seed)).take(count)
    }
}

package com.ggl.girlguylove.domain

import com.ggl.girlguylove.R
import kotlin.random.Random

object SoloMissionLibrary {
    val allTemplates: List<SoloMissionTemplate> = listOf(
        SoloMissionTemplate("solo_1", SoloCategory.CARDIO, R.string.solo_1_title, R.string.solo_1_desc, durationSeconds = 1200),
        SoloMissionTemplate("solo_2", SoloCategory.CARDIO, R.string.solo_2_title, R.string.solo_2_desc, durationSeconds = 180),
        SoloMissionTemplate("solo_3", SoloCategory.CARDIO, R.string.solo_3_title, R.string.solo_3_desc, durationSeconds = 600),
        SoloMissionTemplate("solo_4", SoloCategory.CARDIO, R.string.solo_4_title, R.string.solo_4_desc, durationSeconds = 300),
        SoloMissionTemplate("solo_5", SoloCategory.ZEN, R.string.solo_5_title, R.string.solo_5_desc, durationSeconds = 1800),
        SoloMissionTemplate("solo_6", SoloCategory.ZEN, R.string.solo_6_title, R.string.solo_6_desc, durationSeconds = 900),
        SoloMissionTemplate("solo_7", SoloCategory.ZEN, R.string.solo_7_title, R.string.solo_7_desc, durationSeconds = 600),
        SoloMissionTemplate("solo_8", SoloCategory.ZEN, R.string.solo_8_title, R.string.solo_8_desc, durationSeconds = 300),
        SoloMissionTemplate("solo_9", SoloCategory.SAFEHOUSE, R.string.solo_9_title, R.string.solo_9_desc, durationSeconds = 600),
        SoloMissionTemplate("solo_10", SoloCategory.SAFEHOUSE, R.string.solo_10_title, R.string.solo_10_desc, durationSeconds = 300),
        SoloMissionTemplate("solo_11", SoloCategory.SAFEHOUSE, R.string.solo_11_title, R.string.solo_11_desc, durationSeconds = 1200),
        SoloMissionTemplate("solo_12", SoloCategory.SAFEHOUSE, R.string.solo_12_title, R.string.solo_12_desc, durationSeconds = 600),
        SoloMissionTemplate("solo_13", SoloCategory.VIBES, R.string.solo_13_title, R.string.solo_13_desc, durationSeconds = 180),
        SoloMissionTemplate("solo_14", SoloCategory.VIBES, R.string.solo_14_title, R.string.solo_14_desc, durationSeconds = 180),
        SoloMissionTemplate("solo_15", SoloCategory.VIBES, R.string.solo_15_title, R.string.solo_15_desc, durationSeconds = 900),
        SoloMissionTemplate("solo_16", SoloCategory.VIBES, R.string.solo_16_title, R.string.solo_16_desc, durationSeconds = 1800)
    )

    fun dailySuggestions(dayKey: String, offset: Int = 0, count: Int = 4): List<SoloMissionTemplate> {
        val seed = dayKey.hashCode().toLong() + offset * 31L
        return allTemplates.shuffled(Random(seed)).take(count)
    }
}

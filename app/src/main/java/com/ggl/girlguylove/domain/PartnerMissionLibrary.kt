package com.ggl.girlguylove.domain

import com.ggl.girlguylove.R
import kotlin.random.Random

object PartnerMissionLibrary {
    val allIdeas: List<PartnerMissionTemplate> = listOf(
        PartnerMissionTemplate("pm_1", R.string.partner_idea_1_title, R.string.partner_idea_1_desc),
        PartnerMissionTemplate("pm_2", R.string.partner_idea_2_title, R.string.partner_idea_2_desc),
        PartnerMissionTemplate("pm_3", R.string.partner_idea_3_title, R.string.partner_idea_3_desc, suggestGps = true),
        PartnerMissionTemplate("pm_4", R.string.partner_idea_4_title, R.string.partner_idea_4_desc),
        PartnerMissionTemplate("pm_5", R.string.partner_idea_5_title, R.string.partner_idea_5_desc),
        PartnerMissionTemplate("pm_6", R.string.partner_idea_6_title, R.string.partner_idea_6_desc, suggestGps = true),
        PartnerMissionTemplate("pm_7", R.string.partner_idea_7_title, R.string.partner_idea_7_desc),
        PartnerMissionTemplate("pm_8", R.string.partner_idea_8_title, R.string.partner_idea_8_desc)
    )

    val familyIdeas: List<PartnerMissionTemplate> = listOf(
        PartnerMissionTemplate("fm_1", R.string.family_idea_1_title, R.string.family_idea_1_desc),
        PartnerMissionTemplate("fm_2", R.string.family_idea_2_title, R.string.family_idea_2_desc),
        PartnerMissionTemplate("fm_3", R.string.family_idea_3_title, R.string.family_idea_3_desc),
        PartnerMissionTemplate("fm_4", R.string.family_idea_4_title, R.string.family_idea_4_desc),
        PartnerMissionTemplate("fm_5", R.string.family_idea_5_title, R.string.family_idea_5_desc),
        PartnerMissionTemplate("fm_6", R.string.family_idea_6_title, R.string.family_idea_6_desc),
        PartnerMissionTemplate("fm_7", R.string.family_idea_7_title, R.string.family_idea_7_desc, suggestGps = true),
        PartnerMissionTemplate("fm_8", R.string.family_idea_8_title, R.string.family_idea_8_desc)
    )

    fun dailyIdeas(dayKey: String, offset: Int = 0, count: Int = 4): List<PartnerMissionTemplate> {
        val seed = (dayKey.hashCode().toLong() * 13L) + offset * 37L
        return allIdeas.shuffled(Random(seed)).take(count)
    }

    fun dailyFamilyIdeas(dayKey: String, offset: Int = 0, count: Int = 4): List<PartnerMissionTemplate> {
        val seed = (dayKey.hashCode().toLong() * 29L) + offset * 53L
        return familyIdeas.shuffled(Random(seed)).take(count)
    }
}

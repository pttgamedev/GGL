package com.ggl.girlguylove.domain

import androidx.annotation.StringRes
import com.ggl.girlguylove.R
import kotlinx.serialization.Serializable

@Serializable
enum class UserRole {
    GIRL,
    GUY,
    GAY,
    SINGLE,
    BROMANCE,
    FAMILY;

    val isExtraMode: Boolean
        get() = this == GAY || this == SINGLE || this == BROMANCE || this == FAMILY

    companion object {
        val CORE_MODES = listOf(GIRL, GUY)
        val EXTRA_MODES = listOf(SINGLE, GAY, BROMANCE, FAMILY)
    }
}

@Serializable
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    FI("fi"),
    EN("en")
}

@Serializable
enum class ThemeChoice {
    AUTO,
    SKY_BLUE,
    PINK,
    DUO,
    SUNSET,
    VICE_AMBER
}

@Serializable
enum class RadioStation(
    val frequency: String,
    @StringRes val nameRes: Int,
    @StringRes val descRes: Int,
    val rawRes: Int?
) {
    VICE_SUNSET("88.6", R.string.radio_station_vice_name, R.string.radio_station_vice_desc, R.raw.radio_vice_fm),
    NEON_DISCO("89.5", R.string.radio_station_neon_disco_name, R.string.radio_station_neon_disco_desc, R.raw.radio_neon_disco),
    PALM_HOUSE("90.8", R.string.radio_station_palm_house_name, R.string.radio_station_palm_house_desc, R.raw.radio_palm_house),
    STARLIGHT_POP("92.1", R.string.radio_station_starlight_pop_name, R.string.radio_station_starlight_pop_desc, R.raw.radio_starlight_pop),
    TROPIC_DUB("93.3", R.string.radio_station_tropic_dub_name, R.string.radio_station_tropic_dub_desc, R.raw.radio_tropic_dub),
    VELVET_LOUNGE("94.2", R.string.radio_station_velvet_name, R.string.radio_station_velvet_desc, R.raw.radio_velvet_lounge),
    MIDNIGHT_SAX("95.6", R.string.radio_station_midnight_sax_name, R.string.radio_station_midnight_sax_desc, R.raw.radio_midnight_sax),
    BOULEVARD_BEATS("96.9", R.string.radio_station_boulevard_beats_name, R.string.radio_station_boulevard_beats_desc, R.raw.radio_boulevard_beats),
    CYBER_DRIFT("98.1", R.string.radio_station_cyber_drift_name, R.string.radio_station_cyber_drift_desc, R.raw.radio_cyber_drift),
    LEONIDA_HEAT("99.4", R.string.radio_station_leonida_heat_name, R.string.radio_station_leonida_heat_desc, R.raw.radio_leonida_heat),
    OCEAN_WAVES("100.7", R.string.radio_station_ocean_waves_name, R.string.radio_station_ocean_waves_desc, R.raw.radio_ocean_waves),
    ARCADE_88("101.9", R.string.radio_station_arcade_88_name, R.string.radio_station_arcade_88_desc, R.raw.radio_arcade_88),
    GOLDEN_ACOUSTIC("103.2", R.string.radio_station_golden_acoustic_name, R.string.radio_station_golden_acoustic_desc, R.raw.radio_golden_acoustic),
    IRON_PUMP("104.8", R.string.radio_station_iron_name, R.string.radio_station_iron_desc, R.raw.radio_iron_pump),
    AFTERHOURS_CLUB("105.7", R.string.radio_station_afterhours_club_name, R.string.radio_station_afterhours_club_desc, R.raw.radio_afterhours_club),
    FUNK_AVENUE("106.5", R.string.radio_station_funk_avenue_name, R.string.radio_station_funk_avenue_desc, R.raw.radio_funk_avenue),
    FLASHBACK_ROCK("107.3", R.string.radio_station_flashback_rock_name, R.string.radio_station_flashback_rock_desc, R.raw.radio_flashback_rock),
    LIQUID_SKY("108.0", R.string.radio_station_liquid_sky_name, R.string.radio_station_liquid_sky_desc, R.raw.radio_liquid_sky),
    OFF("OFF", R.string.radio_station_off_name, R.string.radio_station_off_desc, null);

    companion object {
        fun musicStations(): List<RadioStation> = entries.filter { it != OFF }
    }
}

enum class MissionType {
    PARTNER,
    SOLO
}

enum class MissionStatus {
    PENDING,
    SENT,
    COMPLETED,
    CONFIRMED
}

enum class FlowerDirection {
    SENT,
    RECEIVED,
    SELF
}

enum class GiftKind {
    FLOWER,
    PINT
}

enum class BouquetTier(
    val titleRes: Int,
    val drawableRes: Int
) {
    SINGLE(R.string.tier_single, R.drawable.flower_tier_1_single),
    MINI(R.string.tier_mini, R.drawable.flower_tier_2_mini),
    CLASSIC(R.string.tier_classic, R.drawable.flower_tier_3_classic),
    LUXURY(R.string.tier_luxury, R.drawable.flower_tier_4_luxury),
    GRAND(R.string.tier_grand, R.drawable.flower_tier_5_grand)
}

enum class PintTier(
    val titleRes: Int,
    val drawableRes: Int
) {
    SINGLE(R.string.pint_tier_1, R.drawable.pint_tier_1_single),
    CLINK(R.string.pint_tier_2, R.drawable.pint_tier_2_clink),
    ROUND(R.string.pint_tier_3, R.drawable.pint_tier_3_round),
    CREW(R.string.pint_tier_4, R.drawable.pint_tier_4_crew),
    VIP(R.string.pint_tier_5, R.drawable.pint_tier_5_vip)
}

@Serializable
enum class JewelryTier(
    val streakDaysRequired: Int,
    val currencyCost: Int,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val drawableRes: Int,
    val emoji: String
) {
    NECKLACE(30, 250, R.string.jewelry_necklace_title, R.string.jewelry_necklace_desc, R.drawable.jewelry_necklace, "📿"),
    GOLD_RING(60, 500, R.string.jewelry_gold_ring_title, R.string.jewelry_gold_ring_desc, R.drawable.jewelry_gold_ring, "💍"),
    DIAMOND_RING(90, 1000, R.string.jewelry_diamond_ring_title, R.string.jewelry_diamond_ring_desc, R.drawable.jewelry_diamond_ring, "💎")
}

data class PartnerMissionTemplate(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val suggestGps: Boolean = false
)

enum class SoloCategory(@StringRes val labelRes: Int) {
    CARDIO(R.string.cat_cardio),
    ZEN(R.string.cat_zen),
    SAFEHOUSE(R.string.cat_safehouse),
    VIBES(R.string.cat_vibes)
}

data class SoloMissionTemplate(
    val id: String,
    val category: SoloCategory,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val durationSeconds: Int = 300
)

data class WorkoutMissionTemplate(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val durationSeconds: Int = 180,
    val suggestedSeconds: Int? = null
)

@Serializable
data class ActiveSoloLock(
    val missionId: String,
    val title: String,
    val description: String,
    val totalSeconds: Int,
    val endsAtMillis: Long,
    val hasGps: Boolean = false,
    val startedAtWallMillis: Long = 0L,
    val startedAtElapsedRealtimeMillis: Long = 0L,
    val lastObservedElapsedRealtimeMillis: Long = 0L
)

@Serializable
enum class RelationshipKind {
    PARTNER,
    BROMANCE,
    PARENT_CHILD,
    STEPPARENT;

    val isFamily: Boolean
        get() = this == PARENT_CHILD || this == STEPPARENT
}

@Serializable
enum class FamilyMemberRole {
    NONE,
    PARENT,
    CHILD,
    STEPDAD,
    STEPMOM;

    fun reciprocal(kind: RelationshipKind): FamilyMemberRole = when (this) {
        PARENT, STEPDAD, STEPMOM -> CHILD
        CHILD -> if (kind == RelationshipKind.STEPPARENT) STEPDAD else PARENT
        NONE -> NONE
    }
}

@Serializable
data class Relationship(
    val id: String,
    val partnerName: String,
    val mode: UserRole,
    val kind: RelationshipKind = RelationshipKind.PARTNER,
    val myFamilyRole: FamilyMemberRole = FamilyMemberRole.NONE,
    val hearts: Int = 0,
    val missionsCompleted: Int = 0,
    val missionsGivenConfirmed: Int = 0,
    val flowersExchanged: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val lastActivityAtMillis: Long = 0L,
    val lastStreakDayKey: String = "",
    val brokenStreakDays: Int = 0,
    val streakRestoredCount: Int = 0,
    val ownedJewelry: Set<JewelryTier> = emptySet(),
    val paired: Boolean = false,
    val createdAtMillis: Long = 0L,
    val avatarPath: String? = null,
    val hidden: Boolean = false,
    val deletionRequestedAtMillis: Long = 0L,
    val deletionConfirmedByPartner: Boolean = false
)

/**
 * Cloud-syncable player progression snapshot stored locally in DataStore and
 * remotely in Google Play Games Saved Games (Snapshots API).
 */
@Serializable
data class PlayerProgress(
    val onboardingCompleted: Boolean = false,
    val displayName: String = "Player",
    val role: UserRole = UserRole.GUY,
    val primaryGenderRole: UserRole = UserRole.GUY,
    val themeChoice: ThemeChoice = ThemeChoice.AUTO,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val soundEnabled: Boolean = true,
    val radioStation: RadioStation = RadioStation.VICE_SUNSET,
    val radioVolume: Float = 0.75f,
    val totalHearts: Int = 0,
    val totalCompletedMissions: Int = 0,
    val soloMissionsCompleted: Int = 0,
    val currencyBalance: Int = 0,
    val totalCurrencyEarned: Int = 0,
    val spentCoins: Int = 0,
    val girlGivenConfirmedMissions: Int = 0,
    val guyLeaderboardScore: Int = 0,
    val girlLeaderboardScore: Int = 0,
    val gayLeaderboardScore: Int = 0,
    val singleLeaderboardScore: Int = 0,
    val bromanceLeaderboardScore: Int = 0,
    val familyLeaderboardScore: Int = 0,
    val lastActiveDayKey: String = "",
    val completedMissionsToday: Int = 0,
    val completedMissionsTodayByRole: Map<UserRole, Int> = emptyMap(),
    val flowerPurchasesToday: Int = 0,
    val redeemedMissionIds: Set<String> = emptySet(),
    val redeemedCompletionIds: Set<String> = emptySet(),
    val redeemedFlowerIds: Set<String> = emptySet(),
    val redeemedBillingOrderIds: Set<String> = emptySet(),
    val enabledExtraModes: Set<UserRole> = emptySet(),
    val gpsMissionsCompleted: Int = 0,
    val bromanceWorkoutsCompleted: Int = 0,
    val flowersGiftedCount: Int = 0,
    val maxFlowersInSingleOrder: Int = 0,
    val pintsGiftedCount: Int = 0,
    val hitDailyHatTrick: Boolean = false,
    val completedNightOwlMission: Boolean = false,
    val completedDoubleLifeDay: Boolean = false,
    val listenedRadioStations: Set<String> = emptySet(),
    val unlockedAchievementIds: Set<String> = emptySet(),
    val activeSoloLock: ActiveSoloLock? = null,
    val relationships: List<Relationship> = emptyList(),
    val activeRelationshipIdByMode: Map<UserRole, String> = emptyMap(),
    val missionRelationshipMap: Map<String, String> = emptyMap(),
    val totalStreaksRestored: Int = 0,
    val maxLoyalStreakDays: Int = 0
) {
    val availableCoins: Int
        get() = currencyBalance

    fun relationshipsForMode(targetRole: UserRole = role): List<Relationship> = when (targetRole) {
        UserRole.GIRL, UserRole.GUY ->
            relationships.filter { it.mode == UserRole.GIRL || it.mode == UserRole.GUY }
        else ->
            relationships.filter { it.mode == targetRole }
    }

    fun activeRelationship(targetRole: UserRole = role): Relationship? {
        val list = relationshipsForMode(targetRole)
        val visible = list.filterNot { it.hidden }
        val pool = visible.ifEmpty { list }
        val chosenId = activeRelationshipIdByMode[targetRole]
        return pool.firstOrNull { it.id == chosenId } ?: pool.firstOrNull()
    }

    fun displayHeartsForCurrentMode(): Int = when (role) {
        UserRole.SINGLE -> singleLeaderboardScore
        else -> activeRelationship(role)?.hearts ?: 0
    }

    fun withUpdatedRelationship(updated: Relationship): PlayerProgress {
        val exists = relationships.any { it.id == updated.id }
        val nextList = if (exists) {
            relationships.map { if (it.id == updated.id) updated else it }
        } else {
            relationships + updated
        }
        return copy(relationships = nextList)
    }

    fun setActiveRelationship(relId: String, targetRole: UserRole = role): PlayerProgress {
        val nextMap = if (targetRole == UserRole.GIRL || targetRole == UserRole.GUY) {
            activeRelationshipIdByMode + (UserRole.GIRL to relId) + (UserRole.GUY to relId)
        } else {
            activeRelationshipIdByMode + (targetRole to relId)
        }
        return copy(activeRelationshipIdByMode = nextMap)
    }

    fun effectivePrimaryGender(): UserRole = when (role) {
        UserRole.GIRL -> UserRole.GIRL
        UserRole.GUY -> UserRole.GUY
        else -> if (primaryGenderRole == UserRole.GIRL) UserRole.GIRL else UserRole.GUY
    }

    fun enabledModes(): List<UserRole> {
        val extras = enabledExtraModes.filter { it.isExtraMode }.toSet()
        val visible = setOf(effectivePrimaryGender(), role) + extras
        return UserRole.entries.filter { it in visible }
    }

    fun completedTodayFor(targetRole: UserRole): Int =
        completedMissionsTodayByRole[targetRole] ?: 0

    fun incrementCompletedToday(targetRole: UserRole): PlayerProgress {
        val nextCount = completedTodayFor(targetRole) + 1
        return copy(
            completedMissionsToday = completedMissionsToday + 1,
            completedMissionsTodayByRole = completedMissionsTodayByRole + (targetRole to nextCount)
        )
    }

    fun scoreFor(targetRole: UserRole): Int = when (targetRole) {
        UserRole.GUY -> guyLeaderboardScore
        UserRole.GIRL -> girlLeaderboardScore
        UserRole.GAY -> gayLeaderboardScore
        UserRole.SINGLE -> singleLeaderboardScore
        UserRole.BROMANCE -> bromanceLeaderboardScore
        UserRole.FAMILY -> familyLeaderboardScore
    }

    fun incrementRoleScore(targetRole: UserRole, delta: Int): PlayerProgress = when (targetRole) {
        UserRole.GUY -> copy(guyLeaderboardScore = GameRules.safeAdd(guyLeaderboardScore, delta))
        UserRole.GIRL -> copy(girlLeaderboardScore = GameRules.safeAdd(girlLeaderboardScore, delta))
        UserRole.GAY -> copy(gayLeaderboardScore = GameRules.safeAdd(gayLeaderboardScore, delta))
        UserRole.SINGLE -> copy(singleLeaderboardScore = GameRules.safeAdd(singleLeaderboardScore, delta))
        UserRole.BROMANCE -> copy(bromanceLeaderboardScore = GameRules.safeAdd(bromanceLeaderboardScore, delta))
        UserRole.FAMILY -> copy(familyLeaderboardScore = GameRules.safeAdd(familyLeaderboardScore, delta))
    }
}

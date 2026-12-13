package com.ggl.girlguylove.ui.feature

import android.app.Activity
import android.app.Application
import android.content.Intent
import com.ggl.girlguylove.R
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.AppLanguage
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.play.PlayGamesManager

/**
 * Coordinates onboarding, profile settings, extra mode toggles, achievements evaluation, and Google Play Games actions.
 */
class ProfileCoordinator(
    private val app: Application,
    private val prefsRepo: PreferencesRepository,
    private val playGames: PlayGamesManager,
    private val soundManager: GglSoundManager,
    private val activityProvider: () -> Activity?,
    private val shareText: (String) -> Unit,
    private val emitToast: suspend (String) -> Unit
) {
    suspend fun completeOnboarding(
        displayName: String,
        role: UserRole,
        enabledExtraModes: Set<UserRole>
    ) {
        val cleanName = displayName.trim().ifBlank { "Player" }
        val sanitizedExtras = enabledExtraModes.filter { it.isExtraMode }.toSet() +
            if (role.isExtraMode) setOf(role) else emptySet()
        soundManager.playTap()
        prefsRepo.updateProgress {
            val nextPrimary = if (role == UserRole.GIRL || role == UserRole.GUY) {
                role
            } else {
                it.primaryGenderRole
            }
            it.copy(
                onboardingCompleted = true,
                displayName = cleanName,
                role = role,
                primaryGenderRole = nextPrimary,
                enabledExtraModes = sanitizedExtras
            )
        }
    }

    suspend fun updateProfileSettings(
        displayName: String,
        role: UserRole,
        themeChoice: ThemeChoice,
        appLanguage: AppLanguage,
        soundEnabled: Boolean,
        enabledExtraModes: Set<UserRole>
    ) {
        val cleanName = displayName.trim().ifBlank { "Player" }
        val sanitizedExtras = enabledExtraModes.filter { it.isExtraMode }.toSet()
        soundManager.isEnabled = soundEnabled
        soundManager.playTap()
        prefsRepo.updateProgress { p ->
            val nextPrimary = if (role == UserRole.GIRL || role == UserRole.GUY) {
                role
            } else {
                p.effectivePrimaryGender()
            }
            val effectiveRole = if (role.isExtraMode && role !in sanitizedExtras) {
                nextPrimary
            } else {
                role
            }
            soundManager.updateRadioState(soundEnabled, p.radioStation, p.radioVolume)
            p.copy(
                displayName = cleanName,
                role = effectiveRole,
                primaryGenderRole = nextPrimary,
                themeChoice = themeChoice,
                appLanguage = appLanguage,
                soundEnabled = soundEnabled,
                enabledExtraModes = sanitizedExtras
            )
        }
    }

    suspend fun switchRoleQuick(newRole: UserRole) {
        soundManager.playTap()
        prefsRepo.updateProgress { p ->
            val nextPrimary = if (newRole == UserRole.GIRL || newRole == UserRole.GUY) {
                newRole
            } else {
                p.effectivePrimaryGender()
            }
            val nextExtras = p.enabledExtraModes.filter { it.isExtraMode }.toSet() +
                if (newRole.isExtraMode) setOf(newRole) else emptySet()
            p.copy(
                role = newRole,
                primaryGenderRole = nextPrimary,
                enabledExtraModes = nextExtras
            )
        }
    }

    suspend fun openPlayLeaderboard(activity: Activity?, role: UserRole) {
        if (activity == null) return
        soundManager.playTap()
        val intent: Intent? = playGames.getLeaderboardIntent(activity, role)
        if (intent != null) {
            runCatching { activity.startActivity(intent) }
        } else {
            emitToast(app.getString(R.string.msg_cloud_demo))
        }
    }

    suspend fun openPlayAchievements(activity: Activity?) {
        if (activity == null) return
        soundManager.playTap()
        val intent: Intent? = playGames.getAchievementsIntent(activity)
        if (intent != null) {
            runCatching { activity.startActivity(intent) }
        } else {
            emitToast(app.getString(R.string.msg_cloud_demo))
        }
    }

    suspend fun syncCloud(activity: Activity?) {
        soundManager.playTap()
        val result = playGames.syncSavedGames(activity)
        val synced = result.getOrDefault(false)
        emitToast(
            if (synced) app.getString(R.string.msg_cloud_synced)
            else app.getString(R.string.msg_cloud_demo)
        )
    }

    fun inviteFriendBySms() {
        soundManager.playTap()
        val inviteBody = app.getString(R.string.sms_invite_friend_body, AppConfig.DEEP_LINK_BASE_URL)
        shareText(inviteBody)
    }

    suspend fun evaluateAndRecordAchievements(
        previousUnlockedIds: Set<String>,
        progress: PlayerProgress
    ) {
        val newlyUnlocked = AchievementEvaluator.newlyUnlocked(previousUnlockedIds, progress)
        val finalProgress = if (newlyUnlocked.isNotEmpty()) {
            val allUnlocked = previousUnlockedIds + newlyUnlocked.map { it.id }
            prefsRepo.updateProgress { it.copy(unlockedAchievementIds = it.unlockedAchievementIds + allUnlocked) }
        } else {
            progress
        }

        newlyUnlocked.forEach { ach ->
            val title = app.getString(ach.titleRes)
            emitToast(app.getString(R.string.achievement_unlocked_toast, ach.emoji, title))
        }
        playGames.checkAndUnlockMilestones(activityProvider(), finalProgress)
    }
}

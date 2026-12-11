package com.ggl.girlguylove.play

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.ggl.girlguylove.R
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.UserRole
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.google.android.gms.games.SnapshotsClient
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.ZoneId

class PlayGamesManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository
) {
    private val snapshotName = "ggl_progress_v1"

    fun isConfigured(): Boolean =
        AppConfig.isPlayGamesConfigured(context.getString(R.string.game_services_project_id))

    fun initializeIfConfigured() {
        if (isConfigured()) {
            runCatching { PlayGamesSdk.initialize(context) }
        }
    }

    suspend fun submitRoleScore(activity: Activity?, role: UserRole, score: Int) {
        if (activity == null || !isConfigured()) return
        val leaderboardId = AppConfig.leaderboardIdFor(role)
        if (!AppConfig.isLeaderboardConfigured(leaderboardId)) return
        runCatching {
            PlayGames.getLeaderboardsClient(activity)
                .submitScore(leaderboardId, score.toLong())
        }
    }

    suspend fun unlockAchievement(activity: Activity?, achievementId: String) {
        if (activity == null || !isConfigured()) return
        if (!AppConfig.isLeaderboardConfigured(achievementId)) return
        runCatching {
            PlayGames.getAchievementsClient(activity).unlock(achievementId)
        }
    }

    suspend fun setAchievementSteps(activity: Activity?, achievementId: String, steps: Int) {
        if (activity == null || !isConfigured() || steps <= 0) return
        if (!AppConfig.isLeaderboardConfigured(achievementId)) return
        runCatching {
            PlayGames.getAchievementsClient(activity).setSteps(achievementId, steps)
        }
    }

    suspend fun getLeaderboardIntent(activity: Activity, role: UserRole): Intent? {
        if (!isConfigured()) return null
        val leaderboardId = AppConfig.leaderboardIdFor(role)
        if (!AppConfig.isLeaderboardConfigured(leaderboardId)) return null
        return runCatching {
            PlayGames.getLeaderboardsClient(activity)
                .getLeaderboardIntent(leaderboardId)
                .await()
        }.getOrNull()
    }

    suspend fun getAchievementsIntent(activity: Activity): Intent? {
        if (!isConfigured()) return null
        return runCatching {
            PlayGames.getAchievementsClient(activity)
                .achievementsIntent
                .await()
        }.getOrNull()
    }

    suspend fun syncSavedGames(activity: Activity?): Result<Boolean> {
        if (activity == null || !isConfigured()) {
            return Result.success(false)
        }
        return runCatching {
            val snapshotsClient = PlayGames.getSnapshotsClient(activity)
            val conflictPolicy = SnapshotsClient.RESOLUTION_POLICY_MOST_RECENTLY_MODIFIED
            val opened = snapshotsClient.open(snapshotName, true, conflictPolicy).await()
            val snapshot = opened.data ?: return@runCatching false

            val remoteBytes = runCatching { snapshot.snapshotContents.readFully() }.getOrNull()
            val remoteProgress = remoteBytes?.takeIf { it.isNotEmpty() }?.let {
                preferencesRepository.deserializeProgress(it)
            }

            // Use Play Games server-side snapshot timestamp as a minimum day guard
            val serverDayKey = Instant.ofEpochMilli(snapshot.metadata.lastModifiedTimestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()

            val localProgress = preferencesRepository.getSnapshot()
            val mergedBase = if (remoteProgress != null) {
                GameRules.mergeProgress(localProgress, remoteProgress)
            } else {
                localProgress
            }
            val normalized = GameRules.normalizeDailyCounters(
                progress = mergedBase,
                todayKey = GameRules.todayKey(),
                minAllowedDayKey = serverDayKey
            )

            preferencesRepository.updateProgress { normalized }

            snapshot.snapshotContents.writeBytes(preferencesRepository.serializeProgress(normalized))
            val metadataChange = SnapshotMetadataChange.Builder()
                .setDescription("GGL Hearts: ${normalized.totalHearts}")
                .build()
            snapshotsClient.commitAndClose(snapshot, metadataChange).await()
            true
        }
    }

    suspend fun checkAndUnlockMilestones(activity: Activity?, progress: PlayerProgress) {
        AchievementEvaluator.evaluateAll(progress).forEach { status ->
            val playId = AppConfig.achievementPlayIdFor(status.achievement)
            if (status.achievement.isIncrementalPlay && status.currentSteps > 0) {
                setAchievementSteps(activity, playId, status.currentSteps)
            }
            if (status.unlocked) {
                unlockAchievement(activity, playId)
            }
        }
    }
}

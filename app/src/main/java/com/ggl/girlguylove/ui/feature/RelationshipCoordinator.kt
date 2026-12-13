package com.ggl.girlguylove.ui.feature

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.ggl.girlguylove.R
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.domain.DeepLinkCodec
import com.ggl.girlguylove.domain.DeepLinkPayload
import com.ggl.girlguylove.domain.FamilyMemberRole
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.Relationship
import com.ggl.girlguylove.domain.RelationshipKind
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.InsufficientCoinsModal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Manages relationships, pairing invites, avatars, hiding, 48h cooling-off deletion, and coin streak restore.
 */
class RelationshipCoordinator(
    private val app: Application,
    private val prefsRepo: PreferencesRepository,
    private val soundManager: GglSoundManager,
    private val insufficientCoinsModal: MutableStateFlow<InsufficientCoinsModal?>,
    private val shareText: (String) -> Unit,
    private val emitToast: suspend (String) -> Unit,
    private val onEvaluateAchievements: suspend (Set<String>, PlayerProgress) -> Unit
) {
    private val mutationMutex = Mutex()

    suspend fun createRelationshipAndInvite(
        partnerName: String,
        kind: RelationshipKind,
        myFamilyRole: FamilyMemberRole,
        targetModeOverride: UserRole?
    ) = mutationMutex.withLock {
        val cleanName = partnerName.trim()
        if (cleanName.isEmpty()) return@withLock
        val current = prefsRepo.getSnapshot()
        val targetMode = targetModeOverride ?: when {
            kind.isFamily -> UserRole.FAMILY
            kind == RelationshipKind.BROMANCE -> UserRole.BROMANCE
            current.role == UserRole.GAY -> UserRole.GAY
            else -> current.effectivePrimaryGender()
        }
        val relId = "rel_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        val effectiveFamilyRole = if (kind.isFamily && myFamilyRole == FamilyMemberRole.NONE) {
            if (kind == RelationshipKind.STEPPARENT) FamilyMemberRole.STEPDAD else FamilyMemberRole.PARENT
        } else if (kind.isFamily) {
            myFamilyRole
        } else {
            FamilyMemberRole.NONE
        }

        val newRel = Relationship(
            id = relId,
            partnerName = cleanName,
            mode = targetMode,
            kind = kind,
            myFamilyRole = effectiveFamilyRole,
            paired = false,
            createdAtMillis = now
        )

        val updated = prefsRepo.updateProgress { p ->
            val nextExtras = if (targetMode.isExtraMode) {
                p.enabledExtraModes.filter { it.isExtraMode }.toSet() + targetMode
            } else {
                p.enabledExtraModes
            }
            p.copy(
                role = targetMode,
                enabledExtraModes = nextExtras
            ).withUpdatedRelationship(newRel).setActiveRelationship(relId, targetMode)
        }

        val payload = DeepLinkPayload.PairInvite(
            relId = relId,
            from = updated.displayName,
            fromRole = targetMode.name,
            relKind = kind.name,
            fromFamilyRole = effectiveFamilyRole.name
        )
        val url = DeepLinkCodec.encodeToUrl(payload)
        soundManager.playTap()
        shareText(app.getString(R.string.sms_pair_invite_body, url))
    }

    suspend fun selectActiveRelationship(relId: String) {
        soundManager.playTap()
        prefsRepo.updateProgress { p ->
            val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
            val nextRole = if (target.mode == UserRole.GIRL || target.mode == UserRole.GUY) {
                p.effectivePrimaryGender()
            } else {
                target.mode
            }
            val nextExtras = if (nextRole.isExtraMode) {
                p.enabledExtraModes.filter { it.isExtraMode }.toSet() + nextRole
            } else {
                p.enabledExtraModes
            }
            p.copy(
                role = nextRole,
                enabledExtraModes = nextExtras
            ).setActiveRelationship(relId, nextRole)
        }
    }

    suspend fun setRelationshipAvatar(relId: String, uri: Uri) {
        soundManager.playTap()
        val savedPath = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                app.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                var sampleSize = 1
                while (maxDim / sampleSize > 1024) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val rawBmp = app.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                val scale = minOf(1f, 512f / maxOf(rawBmp.width, rawBmp.height).toFloat())
                val finalBmp = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        rawBmp,
                        (rawBmp.width * scale).toInt().coerceAtLeast(1),
                        (rawBmp.height * scale).toInt().coerceAtLeast(1),
                        true
                    ).also { if (it !== rawBmp) rawBmp.recycle() }
                } else {
                    rawBmp
                }

                val dir = File(app.filesDir, "rel_avatars").apply { mkdirs() }
                val outFile = File(dir, "$relId.jpg")
                FileOutputStream(outFile).use { fos ->
                    finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                }
                finalBmp.recycle()
                outFile.absolutePath
            }.getOrNull()
        }

        if (savedPath != null) {
            prefsRepo.updateProgress { p ->
                val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
                p.withUpdatedRelationship(target.copy(avatarPath = savedPath))
            }
            emitToast(app.getString(R.string.msg_avatar_updated))
        } else {
            emitToast(app.getString(R.string.msg_avatar_failed))
        }
    }

    suspend fun restoreStreakWithCurrency(relId: String) = mutationMutex.withLock {
        val current = prefsRepo.getSnapshot()
        val rel = current.relationships.firstOrNull { it.id == relId } ?: return@withLock
        if (rel.brokenStreakDays <= 0) return@withLock
        if (current.currencyBalance < GameRules.STREAK_RESTORE_CURRENCY_COST) {
            insufficientCoinsModal.value = InsufficientCoinsModal(
                requiredCoins = GameRules.STREAK_RESTORE_CURRENCY_COST,
                currentCoins = current.currencyBalance,
                itemLabel = app.getString(R.string.item_streak_restore)
            )
            return@withLock
        }
        val now = System.currentTimeMillis()
        val today = GameRules.todayKey()
        var restoredApplied = false
        val updated = prefsRepo.updateProgress { p ->
            val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
            if (target.brokenStreakDays <= 0 || p.currencyBalance < GameRules.STREAK_RESTORE_CURRENCY_COST) {
                return@updateProgress p
            }
            restoredApplied = true
            val restored = GameRules.restoreBrokenStreak(target, now, today)
            p.copy(
                currencyBalance = (p.currencyBalance - GameRules.STREAK_RESTORE_CURRENCY_COST).coerceAtLeast(0),
                totalStreaksRestored = GameRules.safeAdd(p.totalStreaksRestored, 1)
            ).withUpdatedRelationship(restored)
        }
        if (restoredApplied) {
            soundManager.playBouquetReveal()
            emitToast(app.getString(R.string.msg_streak_restored))
            onEvaluateAchievements(current.unlockedAchievementIds, updated)
        }
    }

    suspend fun setRelationshipHidden(relId: String, hidden: Boolean) {
        soundManager.playTap()
        prefsRepo.updateProgress { p ->
            val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
            var next = p.withUpdatedRelationship(target.copy(hidden = hidden))
            next = if (hidden) {
                val fallbackVisible = next.relationshipsForMode(target.mode)
                    .firstOrNull { !it.hidden && it.id != relId }
                val updatedMap = if (fallbackVisible != null) {
                    if (target.mode == UserRole.GIRL || target.mode == UserRole.GUY) {
                        next.activeRelationshipIdByMode +
                            (UserRole.GIRL to fallbackVisible.id) +
                            (UserRole.GUY to fallbackVisible.id)
                    } else {
                        next.activeRelationshipIdByMode + (target.mode to fallbackVisible.id)
                    }
                } else {
                    next.activeRelationshipIdByMode.filterValues { it != relId }
                }
                next.copy(activeRelationshipIdByMode = updatedMap)
            } else {
                next.setActiveRelationship(relId, target.mode)
            }
            next
        }
        emitToast(app.getString(if (hidden) R.string.msg_rel_hidden else R.string.msg_rel_unhidden))
    }

    suspend fun renameRelationship(relId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        soundManager.playTap()
        prefsRepo.updateProgress { p ->
            val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
            p.withUpdatedRelationship(target.copy(partnerName = clean))
        }
        emitToast(app.getString(R.string.msg_rel_renamed))
    }

    suspend fun requestRelationshipDeletion(relId: String) {
        val current = prefsRepo.getSnapshot()
        val rel = current.relationships.firstOrNull { it.id == relId } ?: return
        val now = System.currentTimeMillis()
        val requestedAt = if (rel.deletionRequestedAtMillis > 0L) rel.deletionRequestedAtMillis else now
        prefsRepo.updateProgress { p ->
            val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
            p.withUpdatedRelationship(target.copy(deletionRequestedAtMillis = requestedAt))
        }
        val payload = DeepLinkPayload.EndRelationshipRequest(
            relId = rel.id,
            from = current.displayName
        )
        val url = DeepLinkCodec.encodeToUrl(payload)
        shareText(app.getString(R.string.sms_end_rel_request_body, url))
        emitToast(app.getString(R.string.msg_rel_delete_requested))
    }

    suspend fun cancelRelationshipDeletion(relId: String) {
        soundManager.playTap()
        prefsRepo.updateProgress { p ->
            val target = p.relationships.firstOrNull { it.id == relId } ?: return@updateProgress p
            p.withUpdatedRelationship(
                target.copy(
                    deletionRequestedAtMillis = 0L,
                    deletionConfirmedByPartner = false
                )
            )
        }
        emitToast(app.getString(R.string.msg_rel_delete_cancelled))
    }

    suspend fun finalizeRelationshipDeletion(relId: String) = mutationMutex.withLock {
        val current = prefsRepo.getSnapshot()
        val rel = current.relationships.firstOrNull { it.id == relId } ?: return@withLock
        val now = System.currentTimeMillis()
        if (!GameRules.canFinalizeRelationshipDeletion(rel, now)) {
            emitToast(app.getString(R.string.msg_rel_delete_not_ready))
            return@withLock
        }
        rel.avatarPath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
        }
        val updated = prefsRepo.updateProgress { p ->
            val remaining = p.relationships.filterNot { it.id == relId }
            val cleanedActiveMap = p.activeRelationshipIdByMode.filterValues { it != relId }
            val cleanedMissionMap = p.missionRelationshipMap.filterValues { it != relId }
            p.copy(
                relationships = remaining,
                activeRelationshipIdByMode = cleanedActiveMap,
                missionRelationshipMap = cleanedMissionMap
            )
        }
        soundManager.playTap()
        emitToast(app.getString(R.string.msg_rel_deleted))
        onEvaluateAchievements(current.unlockedAchievementIds, updated)
    }
}

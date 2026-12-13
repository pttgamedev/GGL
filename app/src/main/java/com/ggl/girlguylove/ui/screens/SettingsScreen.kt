package com.ggl.girlguylove.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ggl.girlguylove.R
import com.ggl.girlguylove.config.AppConfig
import com.ggl.girlguylove.domain.AchievementEvaluator
import com.ggl.girlguylove.domain.AppLanguage
import com.ggl.girlguylove.domain.ThemeChoice
import com.ggl.girlguylove.domain.UserRole
import com.ggl.girlguylove.ui.GglUiState
import com.ggl.girlguylove.ui.components.TropicalTwilightBackdrop
import com.ggl.girlguylove.ui.components.ViceInfoIconButton
import com.ggl.girlguylove.ui.components.VicePopButton
import com.ggl.girlguylove.ui.components.VicePopCard
import com.ggl.girlguylove.ui.components.VicePopOutlinedButton
import com.ggl.girlguylove.ui.components.ViceSectionHeader
import com.ggl.girlguylove.ui.components.ViceStickerPill
import com.ggl.girlguylove.ui.theme.LocalGglPalette

@Composable
fun SettingsScreen(
    uiState: GglUiState,
    onSaveSettings: (
        displayName: String,
        role: UserRole,
        themeChoice: ThemeChoice,
        appLanguage: AppLanguage,
        soundEnabled: Boolean,
        enabledExtraModes: Set<UserRole>
    ) -> Unit,
    onInviteFriend: () -> Unit,
    onSupportDevelopment: () -> Unit
) {
    val palette = LocalGglPalette.current
    val progress = uiState.progress
    var name by remember(progress.displayName) { mutableStateOf(progress.displayName) }
    var role by remember(progress.role) { mutableStateOf(progress.role) }
    var theme by remember(progress.themeChoice) { mutableStateOf(progress.themeChoice) }
    var appLanguage by remember(progress.appLanguage) { mutableStateOf(progress.appLanguage) }
    var soundEnabled by remember(progress.soundEnabled) { mutableStateOf(progress.soundEnabled) }
    var extraModes by remember(progress.enabledExtraModes, progress.role) {
        mutableStateOf(
            progress.enabledExtraModes.filter { it.isExtraMode }.toSet() +
                if (progress.role.isExtraMode) setOf(progress.role) else emptySet()
        )
    }

    val currentRank = AchievementEvaluator.currentRankTitle(progress.totalHearts)
    val visibleRoles = UserRole.entries.filter { it in (UserRole.CORE_MODES.toSet() + extraModes) }

    val themeOptions = listOf(
        ThemeChoice.AUTO to R.string.theme_auto,
        ThemeChoice.SKY_BLUE to R.string.theme_sky_blue,
        ThemeChoice.PINK to R.string.theme_pink,
        ThemeChoice.DUO to R.string.theme_duo,
        ThemeChoice.SUNSET to R.string.theme_sunset,
        ThemeChoice.VICE_AMBER to R.string.theme_amber
    )

    val extraModeItems = listOf(
        Triple(UserRole.SINGLE, R.string.role_single, R.string.role_single_desc),
        Triple(UserRole.GAY, R.string.role_gay, R.string.role_gay_desc),
        Triple(UserRole.BROMANCE, R.string.role_bromance, R.string.role_bromance_desc),
        Triple(UserRole.FAMILY, R.string.role_family, R.string.role_family_desc)
    )

    TropicalTwilightBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.primary
                )
                ViceStickerPill(
                    text = if (currentRank != null) {
                        "${currentRank.emoji} ${stringResource(currentRank.titleRes)}"
                    } else {
                        "✨ ${stringResource(R.string.rank_rookie)}"
                    },
                    borderColor = palette.goldAccent
                )
            }

            VicePopCard(contentPadding = PaddingValues(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.onboarding_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_sound_toggle),
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { soundEnabled = it }
                    )
                }
            }

            VicePopCard(
                headerTitle = stringResource(R.string.settings_language_section),
                headerBrush = palette.progressBannerBrush,
                accentColor = palette.secondary,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AppLanguage.SYSTEM to R.string.lang_system,
                        AppLanguage.FI to R.string.lang_fi,
                        AppLanguage.EN to R.string.lang_en
                    ).forEach { (langOpt, labelRes) ->
                        val selected = appLanguage == langOpt
                        val chipShape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(chipShape)
                                .background(if (selected) palette.bannerBrush else palette.cardBrush)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.inkOutline else palette.primary.copy(alpha = 0.6f),
                                    shape = chipShape
                                )
                                .clickable { appLanguage = langOpt }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                color = if (selected) palette.inkOutline else palette.textPrimary,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            VicePopCard(
                headerTitle = stringResource(R.string.settings_extra_modes_title),
                headerBadge = "${extraModes.size}/${UserRole.EXTRA_MODES.size}",
                headerBrush = palette.progressBannerBrush,
                accentColor = palette.secondary,
                contentPadding = PaddingValues(14.dp),
                headerTrailing = {
                    ViceInfoIconButton(
                        title = stringResource(R.string.settings_extra_modes_title),
                        message = stringResource(R.string.settings_extra_modes_subtitle),
                        onDarkHeader = true
                    )
                }
            ) {

                extraModeItems.forEach { (extraRole, titleRes, descRes) ->
                    val enabled = extraRole in extraModes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(titleRes),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = stringResource(descRes),
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { on ->
                                extraModes = if (on) {
                                    extraModes + extraRole
                                } else {
                                    extraModes - extraRole
                                }
                                if (!on && role == extraRole) {
                                    role = progress.effectivePrimaryGender()
                                }
                            }
                        )
                    }
                }
            }

            ViceSectionHeader(
                text = stringResource(R.string.settings_role_section).uppercase(),
                accentColor = palette.secondary
            )

            RoleSelectionList(
                selectedRole = role,
                onSelectRole = { role = it },
                roles = visibleRoles
            )

            ViceSectionHeader(
                text = stringResource(R.string.settings_theme_section).uppercase(),
                accentColor = palette.secondary
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                themeOptions.forEach { (choice, labelRes) ->
                    val selected = theme == choice
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (selected) palette.cardTop else palette.cardBottom)
                            .border(
                                width = if (selected) 2.5.dp else 1.5.dp,
                                color = if (selected) palette.primary else palette.inkOutline,
                                shape = shape
                            )
                            .clickable { theme = choice }
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                color = palette.textPrimary,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal
                            )
                            if (selected) {
                                Text("✓", color = palette.goldAccent, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }

            VicePopButton(
                text = stringResource(R.string.settings_save_btn),
                leadingIcon = Icons.Default.Save,
                onClick = { onSaveSettings(name, role, theme, appLanguage, soundEnabled, extraModes) },
                modifier = Modifier.fillMaxWidth()
            )

            VicePopCard(
                headerTitle = stringResource(R.string.invite_friend_title),
                headerBrush = palette.progressBannerBrush,
                accentColor = palette.secondary,
                headerTrailing = {
                    ViceInfoIconButton(
                        title = stringResource(R.string.invite_friend_title),
                        message = stringResource(R.string.invite_friend_desc),
                        onDarkHeader = true
                    )
                }
            ) {
                VicePopOutlinedButton(
                    text = stringResource(R.string.btn_invite_friend),
                    leadingIcon = Icons.Default.Share,
                    onClick = onInviteFriend,
                    borderColor = palette.secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (AppConfig.isRealMoneyMonetizationEnabled()) {
                VicePopCard(
                    headerTitle = "🚀 " + stringResource(R.string.support_dev_title),
                    headerBadge = "5 €",
                    headerBrush = palette.coinBannerBrush,
                    accentColor = palette.goldAccent,
                    headerTrailing = {
                        ViceInfoIconButton(
                            title = stringResource(R.string.support_dev_title),
                            message = stringResource(R.string.support_dev_desc),
                            onDarkHeader = true
                        )
                    }
                ) {
                    VicePopButton(
                        text = stringResource(R.string.btn_support_dev_5eur),
                        leadingIcon = Icons.Default.Favorite,
                        onClick = onSupportDevelopment,
                        brush = palette.coinBannerBrush,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
